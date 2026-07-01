import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { acknowledgeAlert, fetchOpenAlerts, mockApiEnabled, snoozeAlert } from '../api/client';
import { useState } from 'react';

const pollIntervalMs = Number(import.meta.env.VITE_ALERTS_POLL_INTERVAL_MS ?? 5000);

export function AlertsPage({ token }: { token: string }) {
  const queryClient = useQueryClient();
  const [mockActionMessage, setMockActionMessage] = useState<string | null>(null);
  const alertsQuery = useQuery({
    queryKey: ['alerts', 'open'],
    queryFn: () => fetchOpenAlerts(token),
    refetchInterval: pollIntervalMs
  });

  const acknowledgeMutation = useMutation({
    mutationFn: (alertId: string) => acknowledgeAlert(alertId, token),
    onSuccess: () => {
      if (mockApiEnabled) {
        setMockActionMessage('Mock alert acknowledged.');
      }
      queryClient.invalidateQueries({ queryKey: ['alerts', 'open'] });
    }
  });

  const snoozeMutation = useMutation({
    mutationFn: (alertId: string) => snoozeAlert(alertId, { reason: 'Operator snoozed from console' }, token),
    onSuccess: () => {
      if (mockApiEnabled) {
        setMockActionMessage('Mock alert snoozed.');
      }
      queryClient.invalidateQueries({ queryKey: ['alerts', 'open'] });
    }
  });

  const alerts = alertsQuery.data ?? [];

  return (
    <main className="page-surface">
      <div className="page-header">
        <div>
          <span className="eyebrow">Operations</span>
          <h2>Alerts</h2>
        </div>
        <span className="count-chip">{alerts.length} open</span>
      </div>

      {alertsQuery.isLoading ? <div className="state-panel">Loading alerts...</div> : null}
      {alertsQuery.isError ? <div className="state-panel error">Could not load /api/bff/alerts/open.</div> : null}
      {mockActionMessage ? <div className="state-panel success">{mockActionMessage}</div> : null}
      {!alertsQuery.isLoading && !alertsQuery.isError && alerts.length === 0 ? (
        <div className="state-panel">No active alerts.</div>
      ) : null}

      <div className="record-list">
        {alerts.map((alert) => (
          <article className="record-row" key={alert.alertId}>
            <div>
              <strong>{alert.containerId}</strong>
              <span className={`risk-pill ${alert.severity.toLowerCase()}`}>{alert.severity}</span>
            </div>
            <dl className="record-fields">
              <div>
                <dt>Alert</dt>
                <dd>{alert.reason}</dd>
              </div>
              <div>
                <dt>Status</dt>
                <dd>{alert.lifecycle}</dd>
              </div>
              <div>
                <dt>Created</dt>
                <dd>{alert.createdAt}</dd>
              </div>
              <div>
                <dt>Source</dt>
                <dd>{alert.sourceEventId}</dd>
              </div>
            </dl>
            <div className="row-actions">
              <button
                className="secondary-button"
                disabled={acknowledgeMutation.isPending || snoozeMutation.isPending}
                onClick={() => acknowledgeMutation.mutate(alert.alertId)}
              >
                Acknowledge
              </button>
              <button
                className="secondary-button"
                disabled={acknowledgeMutation.isPending || snoozeMutation.isPending}
                onClick={() => snoozeMutation.mutate(alert.alertId)}
              >
                Snooze
              </button>
            </div>
          </article>
        ))}
      </div>
    </main>
  );
}
