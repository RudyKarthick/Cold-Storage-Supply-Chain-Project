import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  ApiError,
  approveAgentDecision,
  fetchAgentDecisions,
  fetchAgentStatus,
  fetchV3CustomerImpact,
  fetchV3IncidentTimeline,
  fetchV3ReplayLinkedIncidentContext,
  fetchV3ShipmentContext,
  mockApiEnabled,
  rejectAgentDecision
} from '../api/client';
import type {
  AgentApproval,
  AgentDecisionRecord,
  V3CustomerImpactResponse,
  V3DomainMetadata,
  V3IncidentTimelineResponse,
  V3RecommendationResponse,
  V3RecommendationResult,
  V3ReplayLinkedIncidentContextResponse,
  V3ShipmentContextResponse
} from '../api/types';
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

interface DecisionDomainLinkage {
  shipmentId?: string;
  customerId?: string;
  incidentId?: string;
  replayRunId?: string;
}

type DomainContextResult =
  | V3ShipmentContextResponse
  | V3CustomerImpactResponse
  | V3IncidentTimelineResponse
  | V3ReplayLinkedIncidentContextResponse;

interface DomainContextQuery {
  data?: DomainContextResult;
  isLoading: boolean;
  isError: boolean;
  error: unknown;
}

function optionalField(value: unknown): string | undefined {
  return typeof value === 'string' && value.trim().length > 0 ? value.trim() : undefined;
}

function decisionDomainLinkage(decision: AgentDecisionRecord): DecisionDomainLinkage {
  return {
    shipmentId: optionalField(decision.shipmentId),
    customerId: optionalField(decision.customerId),
    incidentId: optionalField(decision.incidentId),
    replayRunId: optionalField(decision.replayRunId)
  };
}

function hasDomainLinkage(linkage: DecisionDomainLinkage): boolean {
  return Boolean(linkage.shipmentId || linkage.customerId || linkage.incidentId || linkage.replayRunId);
}

function domainErrorMessage(error: unknown, label: string): string {
  if (error instanceof ApiError) {
    if (error.status === 404) {
      return `${label} domain context was not found in the V3 fixture-backed data.`;
    }
    if (error.status === 503) {
      return 'V3 domain context is unavailable.';
    }
    return `${label} domain context request failed with status ${error.status}.`;
  }
  return `${label} domain context request failed.`;
}

function valueText(value: unknown): string {
  if (value === null || value === undefined || value === '') {
    return 'Not available';
  }
  if (typeof value === 'string' || typeof value === 'number' || typeof value === 'boolean') {
    return String(value);
  }
  return JSON.stringify(value);
}

function field(source: Record<string, unknown> | undefined, key: string): string {
  return valueText(source?.[key]);
}

function DomainMetadata({ metadata }: { metadata: V3DomainMetadata }) {
  return (
    <section className="domain-metadata" aria-label="V3 fixture metadata">
      <div>
        <span>Fixture-backed</span>
        <strong>{String(metadata.fixtureBacked)}</strong>
      </div>
      <div>
        <span>Production data</span>
        <strong>{String(metadata.productionData)}</strong>
      </div>
      <div>
        <span>Source</span>
        <strong>{metadata.source}</strong>
      </div>
      <p>{metadata.warning}</p>
    </section>
  );
}

function ContextSummary({ result }: { result: DomainContextResult }) {
  const data = result.data;
  return (
    <div className="decision-business-context-summary">
      {'shipmentId' in data ? (
        <>
          <span>Shipment {data.shipmentId}</span>
          <span>Customer {field(data.customer, 'customerId')}</span>
          <span>SLA {field(data.slaPolicy, 'slaPolicyId')}</span>
        </>
      ) : null}
      {'customerId' in data ? (
        <>
          <span>Customer {data.customerId}</span>
          <span>Priority {field(data.customer, 'priority')}</span>
          <span>Open incidents {valueText(data.impactSummary?.openIncidentCount)}</span>
        </>
      ) : null}
      {'incidentId' in data ? (
        <>
          <span>Incident {data.incidentId}</span>
          <span>Severity {field(data.incident, 'severity')}</span>
          <span>Timeline events {valueText(data.timeline?.length ?? 0)}</span>
        </>
      ) : null}
      {'replayRunId' in data ? (
        <>
          <span>Replay {data.replayRunId}</span>
          <span>Result {field(data.replayRun, 'result')}</span>
          <span>Fixture only {valueText(data.fixtureOnly)}</span>
        </>
      ) : null}
    </div>
  );
}

function BusinessContextPanel({ decision, token }: { decision: AgentDecisionRecord; token: string }) {
  const linkage = decisionDomainLinkage(decision);
  const linked = hasDomainLinkage(linkage);

  const shipment = useQuery({
    queryKey: ['v3-domain', 'shipment', linkage.shipmentId],
    queryFn: () => fetchV3ShipmentContext(linkage.shipmentId ?? '', token),
    enabled: Boolean(linkage.shipmentId)
  });
  const customer = useQuery({
    queryKey: ['v3-domain', 'customer', linkage.customerId],
    queryFn: () => fetchV3CustomerImpact(linkage.customerId ?? '', token),
    enabled: Boolean(linkage.customerId)
  });
  const incident = useQuery({
    queryKey: ['v3-domain', 'incident', linkage.incidentId],
    queryFn: () => fetchV3IncidentTimeline(linkage.incidentId ?? '', token),
    enabled: Boolean(linkage.incidentId)
  });
  const replay = useQuery({
    queryKey: ['v3-domain', 'replay', linkage.replayRunId],
    queryFn: () => fetchV3ReplayLinkedIncidentContext(linkage.replayRunId ?? '', token),
    enabled: Boolean(linkage.replayRunId)
  });

  const sections: Array<{
    label: string;
    id: string | undefined;
    query: DomainContextQuery;
  }> = [
    { label: 'Shipment context', id: linkage.shipmentId, query: shipment },
    { label: 'Customer impact', id: linkage.customerId, query: customer },
    { label: 'Incident timeline', id: linkage.incidentId, query: incident },
    { label: 'Replay-linked incident context', id: linkage.replayRunId, query: replay }
  ];

  return (
    <section className="decision-business-context">
      <h4>Business Context</h4>
      {!linked ? <p>No domain linkage available for this decision yet.</p> : null}
      {linked ? (
        <>
          <p className="muted-text">Fixture-backed reference data only. This is not production customer data.</p>
          {sections.map((section) =>
            section.id ? (
              <article className="decision-business-context-card" key={section.label}>
                <strong>{section.label}</strong>
                <span className="muted-text">{section.id}</span>
                {section.query.isLoading ? <p>Loading business context...</p> : null}
                {section.query.isError ? (
                  <p className="inline-error">{domainErrorMessage(section.query.error, section.label)}</p>
                ) : null}
                {section.query.data ? (
                  <>
                    <DomainMetadata metadata={section.query.data.metadata} />
                    <ContextSummary result={section.query.data} />
                  </>
                ) : null}
              </article>
            ) : null
          )}
        </>
      ) : null}
    </section>
  );
}

function recommendedTopOption(recommendation: V3RecommendationResponse): V3RecommendationResult | undefined {
  return [...recommendation.recommendations].sort((left, right) => left.ranking.rank - right.ranking.rank)[0];
}

function DecisionComparisonPanel({ decision }: { decision: AgentDecisionRecord }) {
  const advisory = decision.advisoryRecommendation;
  if (!advisory) {
    return (
      <section className="decision-advisory-comparison">
        <h4>Advisory Recommendation</h4>
        <p>No advisory recommendation comparison is available for this decision yet.</p>
      </section>
    );
  }
  const top = recommendedTopOption(advisory);
  const current = statusLabel(decision);
  const recommended = top?.actionType ?? 'No recommendation';
  const differs = current !== recommended;

  return (
    <section className="decision-advisory-comparison">
      <div className="analytics-panel-heading">
        <h4>Advisory Recommendation</h4>
        <span className="status-pill">Advisory Only</span>
      </div>
      <div className="state-panel warning">{advisory.warning}</div>
      <div className="decision-comparison-grid">
        <div>
          <span>Current Decision</span>
          <strong>{current}</strong>
          <p>{decision.reason ?? 'No current decision reason recorded.'}</p>
        </div>
        <div>
          <span>Advisory Recommendation</span>
          <strong>{top?.actionLabel ?? 'No advisory option'}</strong>
          <p>{top?.explanation ?? 'No advisory explanation returned.'}</p>
        </div>
        <div>
          <span>Comparison</span>
          <strong>{differs ? 'Different recommendation' : 'Aligned recommendation'}</strong>
          <p>
            {differs
              ? `Current decision is ${current}; advisory top option is ${recommended}. This is informational only.`
              : 'The current decision and top advisory option are aligned. This still does not execute anything.'}
          </p>
        </div>
      </div>
      {top ? (
        <>
          <dl className="record-fields compact">
            <div>
              <dt>Confidence</dt>
              <dd>{confidence(top.ranking.confidence)}</dd>
            </div>
            <div>
              <dt>HITL</dt>
              <dd>{top.requiresHumanApproval ? 'Required' : 'Not required'}</dd>
            </div>
            <div>
              <dt>Guardrail</dt>
              <dd>{top.guardrailStatus}</dd>
            </div>
            <div>
              <dt>Executable</dt>
              <dd>{String(top.executable)}</dd>
            </div>
          </dl>
          {top.policyFactors.length > 0 ? (
            <ul className="compact-list">
              {top.policyFactors.map((factor) => (
                <li key={factor}>{factor}</li>
              ))}
            </ul>
          ) : (
            <p className="muted-text">No policy factors returned.</p>
          )}
        </>
      ) : null}
    </section>
  );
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
                        <DecisionComparisonPanel decision={decision} />
                        <BusinessContextPanel decision={decision} token={token} />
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
