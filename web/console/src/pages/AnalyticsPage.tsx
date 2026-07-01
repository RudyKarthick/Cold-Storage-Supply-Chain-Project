import { useQuery } from '@tanstack/react-query';
import { fetchAnalyticsSummary } from '../api/client';
import type { AnalyticsSummary, OntologyAnalyticsEnrichment } from '../api/types';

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

          <p className="analytics-note">Decision aggregation scope: {summary.decisionAggregationScope}</p>
        </>
      ) : null}
    </main>
  );
}
