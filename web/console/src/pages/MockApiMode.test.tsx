import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { renderWithQueryClient } from '../test/render';

describe('mock API mode page rendering', () => {
  afterEach(() => {
    vi.clearAllMocks();
    vi.resetModules();
    vi.unstubAllEnvs();
    vi.unstubAllGlobals();
  });

  it('renders representative alert data without calling backend services', async () => {
    vi.stubEnv('VITE_API_MODE', 'mock');
    const fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
    const { AlertsPage } = await import('./AlertsPage');

    renderWithQueryClient(<AlertsPage token="mock-token" />);

    expect(await screen.findByText('Mock temperature excursion requires operator review.')).toBeInTheDocument();
    expect(screen.getByText('Mock temperature excursion requires operator review.')).toBeInTheDocument();
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('acknowledges a mock alert and visibly removes it from open alerts', async () => {
    vi.stubEnv('VITE_API_MODE', 'mock');
    const fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
    const { AlertsPage } = await import('./AlertsPage');
    const user = userEvent.setup();

    renderWithQueryClient(<AlertsPage token="mock-token" />);

    expect(await screen.findByText('Mock temperature excursion requires operator review.')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Acknowledge' }));

    expect(await screen.findByText('Mock alert acknowledged.')).toBeInTheDocument();
    await waitFor(() => {
      expect(screen.queryByText('mock-container-critical')).not.toBeInTheDocument();
    });
    expect(screen.getByText('No active alerts.')).toBeInTheDocument();
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('snoozes a mock alert and visibly updates status', async () => {
    vi.stubEnv('VITE_API_MODE', 'mock');
    const fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
    const { AlertsPage } = await import('./AlertsPage');
    const user = userEvent.setup();

    renderWithQueryClient(<AlertsPage token="mock-token" />);

    expect(await screen.findByText('Mock temperature excursion requires operator review.')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Snooze' }));

    expect(await screen.findByText('Mock alert snoozed.')).toBeInTheDocument();
    expect(await screen.findByText('SNOOZED')).toBeInTheDocument();
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('approves a mock pending agent approval and visibly removes it', async () => {
    vi.stubEnv('VITE_API_MODE', 'mock');
    const fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
    const { AgentDecisionsPage } = await import('./AgentDecisionsPage');
    const user = userEvent.setup();

    renderWithQueryClient(<AgentDecisionsPage token="mock-token" />);

    expect(await screen.findByText('Mock guardrail requires human approval.')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Approve' }));

    expect(await screen.findByText('Mock approval approved and corrective action executed.')).toBeInTheDocument();
    expect(await screen.findByText('No pending human approvals.')).toBeInTheDocument();
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('rejects a mock pending agent approval and visibly removes it', async () => {
    vi.stubEnv('VITE_API_MODE', 'mock');
    const fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
    const { AgentDecisionsPage } = await import('./AgentDecisionsPage');
    const user = userEvent.setup();

    renderWithQueryClient(<AgentDecisionsPage token="mock-token" />);

    expect(await screen.findByText('Mock guardrail requires human approval.')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Reject' }));

    expect(await screen.findByText('Mock approval rejected.')).toBeInTheDocument();
    expect(await screen.findByText('No pending human approvals.')).toBeInTheDocument();
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('toggles the mock kill switch visibly', async () => {
    vi.stubEnv('VITE_API_MODE', 'mock');
    const fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    const { KillSwitchPage } = await import('./KillSwitchPage');
    const user = userEvent.setup();

    renderWithQueryClient(<KillSwitchPage token="mock-token" />);

    expect(await screen.findByText('DISABLED - agent active')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Enable kill switch' }));

    expect(await screen.findByText('Mock kill switch enabled.')).toBeInTheDocument();
    expect(await screen.findByText('ENABLED - agent halted')).toBeInTheDocument();
    expect(fetchMock).not.toHaveBeenCalled();
  });
});
