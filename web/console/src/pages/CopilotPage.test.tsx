import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { askCopilot } from '../api/client';
import { renderWithQueryClient } from '../test/render';
import { CopilotPage } from './CopilotPage';

vi.mock('../api/client', () => ({
  ApiError: class ApiError extends Error {
    status = 503;
  },
  askCopilot: vi.fn()
}));

const mockedAskCopilot = vi.mocked(askCopilot);

describe('CopilotPage', () => {
  afterEach(() => {
    vi.clearAllMocks();
  });

  it('renders question input, optional context fields, and context status', async () => {
    mockedAskCopilot.mockResolvedValue({
      answer: 'Use the decision center to inspect recent guardrail outcomes.',
      citations: [
        {
          sourceId: 'ops-runbook',
          text: 'Decision center runbook excerpt.',
          score: 0.91
        }
      ],
      contextEnrichment: {
        status: 'PARTIAL',
        metadataStatus: 'AVAILABLE',
        requestedLookups: 2,
        availableLookups: 1,
        metadata: {},
        limitation: 'Some optional context was unavailable.'
      }
    });
    const user = userEvent.setup();

    renderWithQueryClient(<CopilotPage token="test-token" />);

    expect(screen.getByLabelText('Question')).toBeInTheDocument();
    expect(screen.getByText('Container ID')).toBeInTheDocument();
    expect(screen.getByText('Customer ID')).toBeInTheDocument();
    expect(screen.getByText('Lane ID')).toBeInTheDocument();
    expect(screen.getByText('Facility ID')).toBeInTheDocument();
    expect(screen.getByText('Warehouse ID')).toBeInTheDocument();
    expect(screen.getByText('SLA Policy ID')).toBeInTheDocument();

    await user.type(screen.getByLabelText('Question'), 'Why is this shipment risky?');
    await user.type(screen.getByLabelText('Container ID'), 'container-1');
    await user.type(screen.getByLabelText('Customer ID'), 'customer-1');
    await user.click(screen.getByRole('button', { name: 'Ask' }));

    expect(await screen.findByText('Partially included')).toBeInTheDocument();
    expect(screen.getByText('Some optional context was unavailable.')).toBeInTheDocument();
    expect(screen.getByText('1 / 2')).toBeInTheDocument();
    expect(screen.getByText('Use the decision center to inspect recent guardrail outcomes.')).toBeInTheDocument();
    expect(screen.getByText('ops-runbook')).toBeInTheDocument();
    expect(mockedAskCopilot).toHaveBeenCalledWith(
      expect.objectContaining({
        query: 'Why is this shipment risky?',
        containerId: 'container-1',
        customerId: 'customer-1',
        topK: 5
      }),
      'test-token'
    );
  });

  it('shows unavailable context status returned by the BFF', async () => {
    mockedAskCopilot.mockResolvedValue({
      insufficientContext: true,
      contextEnrichment: {
        status: 'UNAVAILABLE',
        metadataStatus: 'UNAVAILABLE',
        requestedLookups: 1,
        availableLookups: 0,
        metadata: {},
        limitation: 'Ontology service unavailable.'
      }
    });
    const user = userEvent.setup();

    renderWithQueryClient(<CopilotPage token="test-token" />);

    await user.type(screen.getByLabelText('Question'), 'What context is known?');
    await user.click(screen.getByRole('button', { name: 'Ask' }));

    expect(await screen.findAllByText('Unavailable')).toHaveLength(2);
    expect(screen.getByText('Insufficient context returned by knowledge-service.')).toBeInTheDocument();
    expect(screen.getByText('Ontology service unavailable.')).toBeInTheDocument();
  });

  it('labels answers without sources as ungrounded', async () => {
    mockedAskCopilot.mockResolvedValue({
      answer: 'This answer was returned without repository citations.',
      citations: []
    });
    const user = userEvent.setup();

    renderWithQueryClient(<CopilotPage token="test-token" />);

    await user.type(screen.getByLabelText('Question'), 'Why is this container critical?');
    await user.click(screen.getByRole('button', { name: 'Ask' }));

    expect(await screen.findByText('Ungrounded')).toBeInTheDocument();
    expect(
      screen.getByText(/No sources returned by knowledge-service. Treat this answer as unverified/)
    ).toBeInTheDocument();
    expect(screen.getByText('No sources returned.')).toBeInTheDocument();
  });
});
