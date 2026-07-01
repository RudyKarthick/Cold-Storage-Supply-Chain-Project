import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { approveAgentDecision, fetchAgentDecisions, fetchAgentStatus, mockApiEnabled, rejectAgentDecision } from '../api/client';
import type { AgentApproval, AgentDecisionRecord } from '../api/types';
import { useState } from 'react';

const pollIntervalMs = Number(import.meta.env.VITE_AGENT_POLL_INTERVAL_MS ?? 5000);
const decisionPageSize = Number(import.meta.env.VITE_AGENT_DECISION_PAGE_SIZE ?? 25);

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

function formatDate(value: string | null): string {
  if (!value) {
    return 'No timestamp';
  }
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

function confidence(value: number | null): string {
  return typeof value === 'number' ? `${Math.round(value * 100)}%` : 'n/a';
}

function statusLabel(decision: AgentDecisionRecord): string {
  return decision.actionType || decision.outcome || 'Unknown';
}

function decisionExplanation(decision: AgentDecisionRecord): Record<string, unknown> {
  return {
    summary: decision.reason ?? 'No decision reason recorded',
    source: decision.source ?? 'n/a',
    outcome: decision.outcome,
    confidence: decision.confidence,
    humanApprovalRequired: decision.humanApprovalRequired,
    proposedAction: decision.proposedAction ?? null,
    guardrails: decision.guardrails ?? null
  };
}

export function AgentDecisionsPage({ token }: { token: string }) {
  const queryClient = useQueryClient();
  const [mockApprovalMessage, setMockApprovalMessage] = useState<string | null>(null);
  const statusQuery = useQuery({
    queryKey: ['agent', 'status'],
    queryFn: () => fetchAgentStatus(token),
    refetchInterval: pollIntervalMs
  });
  const decisionsQuery = useQuery({
    queryKey: ['agent', 'decisions', decisionPageSize],
    queryFn: () => fetchAgentDecisions(token, 0, decisionPageSize),
    refetchInterval: pollIntervalMs
  });

  const approveMutation = useMutation({
    mutationFn: (id: string) => approveAgentDecision(id, token),
    onSuccess: () => {
      if (mockApiEnabled) {
        setMockApprovalMessage('Mock approval approved and corrective action executed.');
      }
      queryClient.invalidateQueries({ queryKey: ['agent', 'status'] });
      queryClient.invalidateQueries({ queryKey: ['agent', 'decisions'] });
      queryClient.invalidateQueries({ queryKey: ['fleet'] });
      queryClient.invalidateQueries({ queryKey: ['alerts', 'open'] });
      queryClient.invalidateQueries({ queryKey: ['analytics', 'summary'] });
    }
  });

  const rejectMutation = useMutation({
    mutationFn: (id: string) => rejectAgentDecision(id, token),
    onSuccess: () => {
      if (mockApiEnabled) {
        setMockApprovalMessage('Mock approval rejected.');
      }
      queryClient.invalidateQueries({ queryKey: ['agent', 'status'] });
    }
  });

  const approvals = normalizeApprovals(statusQuery.data?.pendingApprovals ?? []);
  const decisions = decisionsQuery.data?.items ?? [];

  return (
    <main className="page-surface split-page">
      <section>
        <div className="page-header">
          <div>
            <span className="eyebrow">Agent</span>
            <h2>Decision Log</h2>
          </div>
        </div>
        {decisionsQuery.isLoading ? <div className="state-panel">Loading decision log...</div> : null}
        {decisionsQuery.isError ? <div className="state-panel error">Could not load /api/bff/agent/decisions.</div> : null}
        {!decisionsQuery.isLoading && !decisionsQuery.isError && decisions.length === 0 ? (
          <div className="state-panel">No agent decisions have been recorded.</div>
        ) : null}
        {decisions.length > 0 ? (
          <div className="decision-table-wrap">
            <table className="decision-table">
              <thead>
                <tr>
                  <th>Time</th>
                  <th>Container</th>
                  <th>Status</th>
                  <th>Source</th>
                  <th>Confidence</th>
                  <th>Reason</th>
                  <th>Outcome</th>
                  <th>HITL</th>
                  <th>Explanation</th>
                </tr>
              </thead>
              <tbody>
                {decisions.map((decision) => (
                  <tr key={decision.decisionId}>
                    <td>{formatDate(decision.decidedAt)}</td>
                    <td>{decision.containerId}</td>
                    <td>{statusLabel(decision)}</td>
                    <td>{decision.source ?? 'n/a'}</td>
                    <td>{confidence(decision.confidence)}</td>
                    <td>{decision.reason ?? 'n/a'}</td>
                    <td>{decision.outcome}</td>
                    <td>{decision.humanApprovalRequired ? 'Required' : 'No'}</td>
                    <td>
                      <details className="decision-explanation">
                        <summary>Why</summary>
                        <pre>{JSON.stringify(decisionExplanation(decision), null, 2)}</pre>
                      </details>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            <div className="table-footer">
              Showing {decisions.length} of {decisionsQuery.data?.totalItems ?? decisions.length}
            </div>
          </div>
        ) : null}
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
        {mockApprovalMessage ? <div className="state-panel success">{mockApprovalMessage}</div> : null}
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
