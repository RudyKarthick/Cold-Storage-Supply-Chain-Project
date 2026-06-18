import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { approveAgentDecision, fetchAgentStatus, rejectAgentDecision } from '../api/client';
import type { AgentApproval } from '../api/types';

const pollIntervalMs = Number(import.meta.env.VITE_AGENT_POLL_INTERVAL_MS ?? 5000);

function text(value: unknown, fallback = 'Unknown'): string {
  return typeof value === 'string' && value.trim().length > 0 ? value : fallback;
}

function decisionId(approval: AgentApproval): string | null {
  return text(approval.decisionId, '') || text(approval.id, '') || null;
}

function actionLabel(approval: AgentApproval): string {
  return text(approval.proposedAction, '') || text(approval.actionType, '') || 'Pending action';
}

function approvalTimestamp(approval: AgentApproval): string {
  return text(approval.createdAt, '') || text(approval.requestedAt, '') || 'No timestamp';
}

function normalizeApprovals(raw: AgentApproval[]): AgentApproval[] {
  return raw.flatMap((entry) => (Array.isArray(entry) ? (entry as AgentApproval[]) : [entry]));
}

export function AgentDecisionsPage({ token }: { token: string }) {
  const queryClient = useQueryClient();
  const statusQuery = useQuery({
    queryKey: ['agent', 'status'],
    queryFn: () => fetchAgentStatus(token),
    refetchInterval: pollIntervalMs
  });

  const approveMutation = useMutation({
    mutationFn: (id: string) => approveAgentDecision(id, token),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['agent', 'status'] })
  });

  const rejectMutation = useMutation({
    mutationFn: (id: string) => rejectAgentDecision(id, token),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['agent', 'status'] })
  });

  const approvals = normalizeApprovals(statusQuery.data?.pendingApprovals ?? []);

  return (
    <main className="page-surface split-page">
      <section>
        <div className="page-header">
          <div>
            <span className="eyebrow">Agent</span>
            <h2>Decision Log</h2>
          </div>
        </div>
        <div className="state-panel">
          No BFF endpoint currently exposes the agent decision log as a fleet-wide list.
          Decision lineage is available inside individual container details when upstream audit data exists.
        </div>
      </section>

      <section>
        <div className="page-header">
          <div>
            <span className="eyebrow">Human in the loop</span>
            <h2>Pending Approvals</h2>
          </div>
          <span className="count-chip">{approvals.length} pending</span>
        </div>

        {statusQuery.isLoading ? <div className="state-panel">Loading pending approvals...</div> : null}
        {statusQuery.isError ? <div className="state-panel error">Could not load /api/bff/agent/status.</div> : null}
        {!statusQuery.isLoading && !statusQuery.isError && approvals.length === 0 ? (
          <div className="state-panel">No pending human approvals.</div>
        ) : null}

        <div className="record-list">
          {approvals.map((approval, index) => {
            const id = decisionId(approval);
            return (
              <article className="record-row" key={id ?? `approval-${index}`}>
                <div>
                  <strong>{text(approval.containerId, 'Unknown container')}</strong>
                  <span className="status-pill">{actionLabel(approval)}</span>
                </div>
                <dl className="record-fields">
                  <div>
                    <dt>Reason</dt>
                    <dd>{text(approval.reason, text(approval.reasoningSummary, 'Approval required'))}</dd>
                  </div>
                  <div>
                    <dt>Requested</dt>
                    <dd>{approvalTimestamp(approval)}</dd>
                  </div>
                </dl>
                <div className="row-actions">
                  <button
                    className="secondary-button"
                    disabled={!id || approveMutation.isPending || rejectMutation.isPending}
                    onClick={() => id && approveMutation.mutate(id)}
                  >
                    Approve
                  </button>
                  <button
                    className="secondary-button danger"
                    disabled={!id || approveMutation.isPending || rejectMutation.isPending}
                    onClick={() => id && rejectMutation.mutate(id)}
                  >
                    Reject
                  </button>
                </div>
              </article>
            );
          })}
        </div>
      </section>
    </main>
  );
}
