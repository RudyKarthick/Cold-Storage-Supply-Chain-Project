import { useQuery } from '@tanstack/react-query';
import {
  ApiError,
  fetchAnalyticsSummary,
  fetchV3CustomerImpact,
  fetchV3IncidentTimeline,
  fetchV3ReplayLinkedIncidentContext,
  fetchV3ShipmentContext
} from '../api/client';
import type {
  AdvisoryRecommendationAnalytics,
  AnalyticsSummary,
  OntologyAnalyticsEnrichment,
  V3CustomerImpactResponse,
  V3DomainContextLinkage,
  V3DomainMetadata,
  V3IncidentTimelineResponse,
  V3ReplayLinkedIncidentContextResponse,
  V3ShipmentContextResponse
} from '../api/types';

const pollIntervalMs = Number(import.meta.env.VITE_ANALYTICS_POLL_INTERVAL_MS ?? 10000);

function entries(values: Record<string, number> | undefined): Array<[string, number]> {
  return Object.entries(values ?? {}).sort(([left], [right]) => left.localeCompare(right));
}

function fallbackStatus(summary: AnalyticsSummary): string {
  const health = summary.rulModelHealth;
  if (!health || typeof health !== 'object') {
    return 'Unavailable';
  }
  const fallback = (health as { deterministic_fallback?: { active?: boolean } }).deterministic_fallback;
  if (!fallback) {
    return 'Unknown';
  }
  return fallback.active ? 'Active' : 'Standby';
}

function modelLoading(summary: AnalyticsSummary): string {
  const health = summary.rulModelHealth;
  if (!health || typeof health !== 'object') {
    return 'Unavailable';
  }
  return (health as { model_loading_enabled?: boolean }).model_loading_enabled ? 'Enabled' : 'Disabled';
}

function Kpi({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="analytics-kpi">
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  );
}

function Breakdown({ title, values }: { title: string; values: Record<string, number> }) {
  const rows = entries(values);
  return (
    <section className="analytics-panel">
      <h3>{title}</h3>
      {rows.length === 0 ? <p className="muted">No values available.</p> : null}
      {rows.length > 0 ? (
        <table className="mini-table">
          <tbody>
            {rows.map(([key, value]) => (
              <tr key={key}>
                <td>{key}</td>
                <td>{value}</td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : null}
    </section>
  );
}

function enrichmentStatus(enrichment: OntologyAnalyticsEnrichment | undefined): string {
  if (!enrichment) {
    return 'not available yet';
  }
  switch (enrichment.status) {
    case 'AVAILABLE_DATA':
      return 'available data';
    case 'PARTIAL_AVAILABLE_DATA':
      return 'available data';
    case 'NOT_AVAILABLE':
      return 'not available yet';
    case 'REQUIRES_DECISION_TO_ONTOLOGY_LINKAGE':
      return 'requires future decision-to-ontology linkage';
    default:
      return enrichment.status.toLowerCase().replaceAll('_', ' ');
  }
}

function EnrichedBreakdown({
  title,
  values,
  enrichment
}: {
  title: string;
  values: Record<string, number>;
  enrichment: OntologyAnalyticsEnrichment | undefined;
}) {
  const rows = entries(values);
  const status = enrichmentStatus(enrichment);
  return (
    <section className="analytics-panel">
      <div className="analytics-panel-heading">
        <h3>{title}</h3>
        <span className="status-pill">{status}</span>
      </div>
      {rows.length === 0 ? <p className="muted">{enrichment?.limitation ?? 'Not available yet.'}</p> : null}
      {rows.length > 0 ? (
        <table className="mini-table">
          <tbody>
            {rows.map(([key, value]) => (
              <tr key={key}>
                <td>{key}</td>
                <td>{value}</td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : null}
    </section>
  );
}

type V3AnalyticsContextResult =
  | V3ShipmentContextResponse
  | V3CustomerImpactResponse
  | V3IncidentTimelineResponse
  | V3ReplayLinkedIncidentContextResponse;

interface V3AnalyticsContextQuery {
  data?: V3AnalyticsContextResult;
  isLoading: boolean;
  isError: boolean;
  error: unknown;
}

function optionalField(value: unknown): string | undefined {
  return typeof value === 'string' && value.trim().length > 0 ? value.trim() : undefined;
}

function hasV3Linkage(linkage: V3DomainContextLinkage | null | undefined): boolean {
  return Boolean(
    optionalField(linkage?.shipmentId) ||
      optionalField(linkage?.customerId) ||
      optionalField(linkage?.incidentId) ||
      optionalField(linkage?.replayRunId)
  );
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

function contextErrorMessage(error: unknown, label: string): string {
  if (error instanceof ApiError) {
    if (error.status === 404) {
      return `${label} was not found in the V3 fixture-backed domain context.`;
    }
    if (error.status === 503) {
      return 'V3 domain context is unavailable.';
    }
    return `${label} request failed with status ${error.status}.`;
  }
  return `${label} request failed.`;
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

function V3ContextSummary({ result }: { result: V3AnalyticsContextResult }) {
  const data = result.data;
  return (
    <table className="mini-table">
      <tbody>
        {'customerId' in data ? (
          <>
            <tr>
              <td>Customer</td>
              <td>{data.customerId}</td>
            </tr>
            <tr>
              <td>Priority</td>
              <td>{field(data.customer, 'priority')}</td>
            </tr>
            <tr>
              <td>Open incidents</td>
              <td>{valueText(data.impactSummary?.openIncidentCount)}</td>
            </tr>
          </>
        ) : null}
        {'shipmentId' in data ? (
          <>
            <tr>
              <td>Shipment</td>
              <td>{data.shipmentId}</td>
            </tr>
            <tr>
              <td>SLA</td>
              <td>{field(data.slaPolicy, 'slaPolicyId')}</td>
            </tr>
            <tr>
              <td>Lane</td>
              <td>{field(data.lane, 'laneId')}</td>
            </tr>
          </>
        ) : null}
        {'incidentId' in data ? (
          <>
            <tr>
              <td>Incident</td>
              <td>{data.incidentId}</td>
            </tr>
            <tr>
              <td>Severity</td>
              <td>{field(data.incident, 'severity')}</td>
            </tr>
            <tr>
              <td>Timeline events</td>
              <td>{valueText(data.timeline?.length ?? 0)}</td>
            </tr>
          </>
        ) : null}
        {'replayRunId' in data ? (
          <>
            <tr>
              <td>Replay run</td>
              <td>{data.replayRunId}</td>
            </tr>
            <tr>
              <td>Replay result</td>
              <td>{field(data.replayRun, 'result')}</td>
            </tr>
            <tr>
              <td>Fixture only</td>
              <td>{valueText(data.fixtureOnly)}</td>
            </tr>
          </>
        ) : null}
      </tbody>
    </table>
  );
}

function V3AnalyticsContextCard({
  title,
  id,
  query
}: {
  title: string;
  id: string | undefined;
  query: V3AnalyticsContextQuery;
}) {
  if (!id) {
    return null;
  }

  return (
    <section className="analytics-panel">
      <div className="analytics-panel-heading">
        <h3>{title}</h3>
        <span className="status-pill">fixture-backed</span>
      </div>
      <p className="muted">{id}</p>
      {query.isLoading ? <p className="muted">Loading V3 domain context...</p> : null}
      {query.isError ? <p className="inline-error">{contextErrorMessage(query.error, title)}</p> : null}
      {query.data ? (
        <>
          <DomainMetadata metadata={query.data.metadata} />
          <V3ContextSummary result={query.data} />
        </>
      ) : null}
    </section>
  );
}

function V3AnalyticsDomainEnrichment({ summary, token }: { summary: AnalyticsSummary; token: string }) {
  const linkage = summary.v3DomainContextLinkage;
  const shipmentId = optionalField(linkage?.shipmentId);
  const customerId = optionalField(linkage?.customerId);
  const incidentId = optionalField(linkage?.incidentId);
  const replayRunId = optionalField(linkage?.replayRunId);
  const linked = hasV3Linkage(linkage);

  const customer = useQuery({
    queryKey: ['analytics', 'v3-domain', 'customer', customerId],
    queryFn: () => fetchV3CustomerImpact(customerId ?? '', token),
    enabled: Boolean(customerId)
  });
  const shipment = useQuery({
    queryKey: ['analytics', 'v3-domain', 'shipment', shipmentId],
    queryFn: () => fetchV3ShipmentContext(shipmentId ?? '', token),
    enabled: Boolean(shipmentId)
  });
  const incident = useQuery({
    queryKey: ['analytics', 'v3-domain', 'incident', incidentId],
    queryFn: () => fetchV3IncidentTimeline(incidentId ?? '', token),
    enabled: Boolean(incidentId)
  });
  const replay = useQuery({
    queryKey: ['analytics', 'v3-domain', 'replay', replayRunId],
    queryFn: () => fetchV3ReplayLinkedIncidentContext(replayRunId ?? '', token),
    enabled: Boolean(replayRunId)
  });

  return (
    <section className="analytics-v3-domain">
      <div className="page-header">
        <div>
          <span className="eyebrow">V3 / Fixture-backed</span>
          <h2>Domain Analytics Context</h2>
        </div>
      </div>
      <div className="state-panel warning">
        V3 domain analytics are fixture-backed reference context only. They are not production customer data.
      </div>
      {!linked ? <div className="state-panel">No V3 domain linkage available for analytics yet.</div> : null}
      {linked ? (
        <div className="analytics-grid">
          <V3AnalyticsContextCard title="Customer impact summary" id={customerId} query={customer} />
          <V3AnalyticsContextCard title="Shipment/SLA context" id={shipmentId} query={shipment} />
          <V3AnalyticsContextCard title="Incident timeline summary" id={incidentId} query={incident} />
          <V3AnalyticsContextCard title="Replay-linked incident summary" id={replayRunId} query={replay} />
        </div>
      ) : null}
    </section>
  );
}

function AdvisoryAnalytics({ metrics }: { metrics: AdvisoryRecommendationAnalytics | null | undefined }) {
  return (
    <section className="analytics-v3-domain">
      <div className="page-header">
        <div>
          <span className="eyebrow">V3 / Advisory Only</span>
          <h2>Decision Intelligence Analytics</h2>
        </div>
      </div>
      <div className="state-panel warning">
        Advisory analytics are read-only recommendation visibility. They do not represent executed actions.
      </div>
      {!metrics ? <div className="state-panel">No advisory recommendation metrics are available yet.</div> : null}
      {metrics ? (
        <>
          <section className="analytics-kpi-grid compact">
            <Kpi label="Recommendation frequency" value={metrics.recommendationFrequency} />
            <Kpi label="HITL frequency" value={metrics.hitlFrequency} />
            <Kpi label="Guardrail blocks" value={metrics.guardrailBlocks} />
            <Kpi label="Advisory only" value={String(metrics.advisoryOnly)} />
          </section>
          <div className="analytics-grid">
            <Breakdown title="Recommendation categories" values={metrics.recommendationCategories} />
            <Breakdown title="Policy usage" values={metrics.policyUsage} />
            <Breakdown title="Advisory confidence distribution" values={metrics.confidenceDistribution} />
          </div>
          <p className="analytics-note">{metrics.warning}</p>
        </>
      ) : null}
    </section>
  );
}

export function AnalyticsPage({ token }: { token: string }) {
  const query = useQuery({
    queryKey: ['analytics', 'summary'],
    queryFn: () => fetchAnalyticsSummary(token),
    refetchInterval: pollIntervalMs
  });
  const summary = query.data;

  return (
    <main className="page-surface analytics-page">
      <div className="page-header">
        <div>
          <span className="eyebrow">Operations</span>
          <h2>Analytics</h2>
        </div>
      </div>

      {query.isLoading ? <div className="state-panel">Loading analytics...</div> : null}
      {query.isError ? <div className="state-panel error">Could not load /api/bff/analytics/summary.</div> : null}

      {summary ? (
        <>
          <section className="analytics-kpi-grid">
            <Kpi label="Total decisions" value={summary.totalDecisions} />
            <Kpi label="Human approval required" value={summary.humanApprovalRequiredCount} />
            <Kpi label="RUL model loading" value={modelLoading(summary)} />
            <Kpi label="Deterministic fallback" value={fallbackStatus(summary)} />
          </section>

          <div className="analytics-grid">
            <Breakdown title="Decisions by outcome" values={summary.decisionsByOutcome} />
            <Breakdown title="Decisions by source" values={summary.decisionsBySource} />
            <section className="analytics-panel">
              <h3>RUL model health</h3>
              {summary.rulModelHealth ? (
                <pre>{JSON.stringify(summary.rulModelHealth, null, 2)}</pre>
              ) : (
                <p className="muted">RUL model health is unavailable.</p>
              )}
            </section>
          </div>

          <div className="analytics-grid">
            <EnrichedBreakdown
              title="Decisions by customer priority"
              values={summary.ontologyEnrichment?.decisionsByCustomerPriority ?? {}}
              enrichment={summary.ontologyEnrichment}
            />
            <EnrichedBreakdown
              title="Decisions by SLA policy"
              values={summary.ontologyEnrichment?.decisionsBySlaPolicy ?? {}}
              enrichment={summary.ontologyEnrichment}
            />
            <EnrichedBreakdown
              title="Decisions by transport lane"
              values={summary.ontologyEnrichment?.decisionsByTransportLane ?? {}}
              enrichment={summary.ontologyEnrichment}
            />
            <EnrichedBreakdown
              title="Decisions by facility"
              values={summary.ontologyEnrichment?.decisionsByFacility ?? {}}
              enrichment={summary.ontologyEnrichment}
            />
            <EnrichedBreakdown
              title="Decisions by warehouse"
              values={summary.ontologyEnrichment?.decisionsByWarehouse ?? {}}
              enrichment={summary.ontologyEnrichment}
            />
          </div>

          <V3AnalyticsDomainEnrichment summary={summary} token={token} />

          <AdvisoryAnalytics metrics={summary.advisoryMetrics} />

          <p className="analytics-note">Decision aggregation scope: {summary.decisionAggregationScope}</p>
        </>
      ) : null}
    </main>
  );
}
