import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { fetchAgentStatus, mockApiEnabled, setKillSwitch } from '../api/client';
import { useState } from 'react';

const pollIntervalMs = Number(import.meta.env.VITE_AGENT_POLL_INTERVAL_MS ?? 5000);

export function KillSwitchPage({ token }: { token: string }) {
  const queryClient = useQueryClient();
  const [mockActionMessage, setMockActionMessage] = useState<string | null>(null);
  const statusQuery = useQuery({
    queryKey: ['agent', 'status'],
    queryFn: () => fetchAgentStatus(token),
    refetchInterval: pollIntervalMs
  });

  const mutation = useMutation({
    mutationFn: (enabled: boolean) => setKillSwitch({ enabled }, token),
    onSuccess: (_result, enabled) => {
      if (mockApiEnabled) {
        setMockActionMessage(enabled ? 'Mock kill switch enabled.' : 'Mock kill switch disabled.');
      }
      queryClient.invalidateQueries({ queryKey: ['agent', 'status'] });
    }
  });

  const enabled = statusQuery.data?.killSwitchEnabled ?? false;
  const target = !enabled;

  function confirmAndToggle() {
    const message = target
      ? 'Enable kill switch? This halts all autonomous agent actions across the fleet.'
      : 'Disable kill switch? This allows autonomous agent actions to resume.';
    if (window.confirm(message)) {
      mutation.mutate(target);
    }
  }

  return (
    <main className="page-surface">
      <div className="page-header">
        <div>
          <span className="eyebrow">Safety control</span>
          <h2>Kill-Switch</h2>
        </div>
      </div>

      {statusQuery.isLoading ? <div className="state-panel">Loading agent status...</div> : null}
      {statusQuery.isError ? <div className="state-panel error">Could not load /api/bff/agent/status.</div> : null}
      {mockActionMessage ? <div className="state-panel success">{mockActionMessage}</div> : null}

      {!statusQuery.isLoading && !statusQuery.isError ? (
        <section className={`kill-switch-panel ${enabled ? 'halted' : 'active'}`}>
          <span className="eyebrow">Current state</span>
          <h3>{enabled ? 'ENABLED - agent halted' : 'DISABLED - agent active'}</h3>
          <p>
            {enabled
              ? 'Autonomous agent actions are currently halted across the fleet.'
              : 'Autonomous agent actions may be proposed when guardrails allow them.'}
          </p>
          <button className={enabled ? 'primary-button' : 'danger-button'} disabled={mutation.isPending} onClick={confirmAndToggle}>
            {enabled ? 'Disable kill switch' : 'Enable kill switch'}
          </button>
        </section>
      ) : null}
    </main>
  );
}
