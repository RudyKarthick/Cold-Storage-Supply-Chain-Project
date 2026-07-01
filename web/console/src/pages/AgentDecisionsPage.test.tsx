import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { fetchAgentDecisions, fetchAgentStatus } from '../api/client';
import { renderWithQueryClient } from '../test/render';
import { AgentDecisionsPage } from './AgentDecisionsPage';

vi.mock('../api/client', () => ({
  approveAgentDecision: vi.fn(),
  fetchAgentDecisions: vi.fn(),
  fetchAgentStatus: vi.fn(),
  rejectAgentDecision: vi.fn()
}));

const mockedFetchAgentDecisions = vi.mocked(fetchAgentDecisions);
const mockedFetchAgentStatus = vi.mocked(fetchAgentStatus);

describe('AgentDecisionsPage', () => {
  afterEach(() => {
    vi.clearAllMocks();
  });

  it('renders the empty decision-center state', async () => {
    mockedFetchAgentStatus.mockResolvedValue({
      killSwitchEnabled: false,
      pendingApprovals: []
    });
    mockedFetchAgentDecisions.mockResolvedValue({
      items: [],
      page: 0,
      size: 25,
      totalItems: 0,
      totalPages: 0
    });

    renderWithQueryClient(<AgentDecisionsPage token="test-token" />);

    expect(await screen.findByText('No agent decisions have been recorded.')).toBeInTheDocument();
    expect(screen.getByText('No pending human approvals.')).toBeInTheDocument();
  });

  it('renders decision rows and expandable Why panel', async () => {
    mockedFetchAgentStatus.mockResolvedValue({
      killSwitchEnabled: false,
      pendingApprovals: []
    });
    mockedFetchAgentDecisions.mockResolvedValue({
      items: [
        {
          decisionId: 'decision-1',
          containerId: 'container-1',
          outcome: 'WATCH',
          source: 'RULE_ENGINE',
          confidence: 0.82,
          reason: 'Temperature excursion threshold crossed.',
          actionType: 'WARN_OPERATOR',
          humanApprovalRequired: true,
          proposedAction: {
            type: 'WARN_OPERATOR'
          },
          guardrails: {
            allowed: true
          },
          decidedAt: '2026-06-30T12:00:00Z'
        }
      ],
      page: 0,
      size: 25,
      totalItems: 1,
      totalPages: 1
    });
    const user = userEvent.setup();

    renderWithQueryClient(<AgentDecisionsPage token="test-token" />);

    expect(await screen.findByText('container-1')).toBeInTheDocument();
    expect(screen.getByText('WARN_OPERATOR')).toBeInTheDocument();
    expect(screen.getByText('RULE_ENGINE')).toBeInTheDocument();
    expect(screen.getByText('82%')).toBeInTheDocument();
    expect(screen.getByText('Required')).toBeInTheDocument();

    await user.click(screen.getByText('Why'));

    expect(screen.getAllByText(/Temperature excursion threshold crossed/).length).toBeGreaterThan(0);
    expect(screen.getByText(/humanApprovalRequired/)).toBeInTheDocument();
  });
});
