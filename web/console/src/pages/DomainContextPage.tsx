import { FormEvent, useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import {
  ApiError,
  fetchV3CustomerImpact,
  fetchV3IncidentTimeline,
  fetchV3ReplayLinkedIncidentContext,
  fetchV3ShipmentContext
} from '../api/client';
import type {
  V3CustomerImpactResponse,
  V3DomainMetadata,
  V3IncidentTimelineResponse,
  V3ReplayLinkedIncidentContextResponse,
  V3ShipmentContextResponse
} from '../api/types';

type LookupKind = 'shipment' | 'customer' | 'incident' | 'replay';
type DomainResult =
  | V3ShipmentContextResponse
  | V3CustomerImpactResponse
  | V3IncidentTimelineResponse
  | V3ReplayLinkedIncidentContextResponse;

function optional(value: string): string {
  return value.trim();
}

function errorMessage(error: unknown, label: string): string {
  if (error instanceof ApiError) {
    if (error.status === 404) {
      return `${label} was not found in the V3 fixture-backed domain context.`;
    }
    if (error.status === 503) {
      return 'Ontology V3 domain context is unavailable.';
    }
    return `${label} request failed with status ${error.status}.`;
  }
  return `${label} request failed.`;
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

function MetadataPanel({ metadata }: { metadata: V3DomainMetadata }) {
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

function DataTable({ rows }: { rows: Array<[string, unknown]> }) {
  return (
    <table className="mini-table">
      <tbody>
        {rows.map(([label, value]) => (
          <tr key={label}>
            <td>{label}</td>
            <td>{valueText(value)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

function JsonDetails({ value }: { value: unknown }) {
  return <pre>{JSON.stringify(value, null, 2)}</pre>;
}

function ResultCard({ title, result }: { title: string; result: DomainResult }) {
  const data = result.data;
  return (
    <section className="domain-result-card">
      <div className="analytics-panel-heading">
        <h3>{title}</h3>
        <span className="status-pill">fixture-backed</span>
      </div>
      <MetadataPanel metadata={result.metadata} />
      {'shipmentId' in data ? (
        <DataTable
          rows={[
            ['Shipment', data.shipmentId],
            ['Customer', field(data.customer, 'customerId')],
            ['Customer priority', field(data.customer, 'priority')],
            ['SLA policy', field(data.slaPolicy, 'slaPolicyId')],
            ['Lane', field(data.lane, 'laneId')],
            ['Carrier', field(data.carrier, 'carrierId')],
            ['Containers', data.containerIds?.join(', ')],
            ['Incidents', data.incidents?.length ?? 0],
            ['Replay runs', data.replayRuns?.length ?? 0]
          ]}
        />
      ) : null}
      {'customerId' in data ? (
        <DataTable
          rows={[
            ['Customer', data.customerId],
            ['Priority', field(data.customer, 'priority')],
            ['Default SLA', field(data.defaultSlaPolicy, 'slaPolicyId')],
            ['Shipments', data.impactSummary?.shipmentCount],
            ['Open incidents', data.impactSummary?.openIncidentCount],
            ['Critical incidents', data.impactSummary?.criticalIncidentCount]
          ]}
        />
      ) : null}
      {'incidentId' in data ? (
        <>
          <DataTable
            rows={[
              ['Incident', data.incidentId],
              ['Severity', field(data.incident, 'severity')],
              ['Shipment', field(data.shipment, 'shipmentId')],
              ['Timeline events', data.timeline?.length ?? 0],
              ['Replay runs', data.replayRuns?.length ?? 0]
            ]}
          />
          {data.timeline && data.timeline.length > 0 ? (
            <ol className="domain-timeline">
              {data.timeline.map((entry) => (
                <li key={`${entry.sequence}-${entry.entityId}`}>
                  <strong>{entry.type}</strong>
                  <span>{entry.entityId}</span>
                  {entry.timestamp ? <small>{entry.timestamp}</small> : null}
                  {entry.summary ? <p>{entry.summary}</p> : null}
                </li>
              ))}
            </ol>
          ) : null}
        </>
      ) : null}
      {'replayRunId' in data ? (
        <DataTable
          rows={[
            ['Replay run', data.replayRunId],
            ['Fixture only', data.fixtureOnly],
            ['Replay result', field(data.replayRun, 'result')],
            ['Incident', field(data.incident, 'incidentId')],
            ['Shipment', data.shipmentContext?.shipmentId]
          ]}
        />
      ) : null}
      <details>
        <summary>Raw context JSON</summary>
        <JsonDetails value={result} />
      </details>
    </section>
  );
}

function LookupForm({
  title,
  label,
  placeholder,
  value,
  onChange,
  onSubmit,
  loading
}: {
  title: string;
  label: string;
  placeholder: string;
  value: string;
  onChange: (value: string) => void;
  onSubmit: () => void;
  loading: boolean;
}) {
  function submit(event: FormEvent) {
    event.preventDefault();
    if (optional(value).length > 0 && !loading) {
      onSubmit();
    }
  }

  return (
    <form className="domain-lookup-form" onSubmit={submit}>
      <h3>{title}</h3>
      <label>
        {label}
        <input value={value} placeholder={placeholder} onChange={(event) => onChange(event.target.value)} />
      </label>
      <button className="primary-button" type="submit" disabled={optional(value).length === 0 || loading}>
        {loading ? 'Loading...' : 'Load'}
      </button>
    </form>
  );
}

export function DomainContextPage({ token }: { token: string }) {
  const [shipmentId, setShipmentId] = useState('shp-pharma-001');
  const [customerId, setCustomerId] = useState('cust-biscayne-pharma');
  const [incidentId, setIncidentId] = useState('inc-hurricane-pharma-001');
  const [replayRunId, setReplayRunId] = useState('replay-v3-hurricane-pharma-001');

  const shipment = useMutation({
    mutationFn: () => fetchV3ShipmentContext(optional(shipmentId), token)
  });
  const customer = useMutation({
    mutationFn: () => fetchV3CustomerImpact(optional(customerId), token)
  });
  const incident = useMutation({
    mutationFn: () => fetchV3IncidentTimeline(optional(incidentId), token)
  });
  const replay = useMutation({
    mutationFn: () => fetchV3ReplayLinkedIncidentContext(optional(replayRunId), token)
  });

  const resultCards: Array<{ kind: LookupKind; title: string; result: DomainResult | undefined }> = [
    { kind: 'shipment', title: 'Shipment context', result: shipment.data },
    { kind: 'customer', title: 'Customer impact', result: customer.data },
    { kind: 'incident', title: 'Incident timeline', result: incident.data },
    { kind: 'replay', title: 'Replay-linked incident context', result: replay.data }
  ];

  return (
    <main className="page-surface domain-page">
      <div className="page-header">
        <div>
          <span className="eyebrow">V3 / Fixture-backed</span>
          <h2>Domain Context</h2>
        </div>
      </div>

      <section className="state-panel warning">
        <strong>Fixture-backed reference data only.</strong>
        <p>
          This page shows how future decisions, analytics, and Copilot can use business-domain
          context. It is not production customer data and does not prove real Miami-Dade integrations.
        </p>
      </section>

      <div className="domain-lookup-grid">
        <LookupForm
          title="Shipment context"
          label="Shipment ID"
          placeholder="shp-pharma-001"
          value={shipmentId}
          onChange={setShipmentId}
          onSubmit={() => shipment.mutate()}
          loading={shipment.isPending}
        />
        <LookupForm
          title="Customer impact"
          label="Customer ID"
          placeholder="cust-biscayne-pharma"
          value={customerId}
          onChange={setCustomerId}
          onSubmit={() => customer.mutate()}
          loading={customer.isPending}
        />
        <LookupForm
          title="Incident timeline"
          label="Incident ID"
          placeholder="inc-hurricane-pharma-001"
          value={incidentId}
          onChange={setIncidentId}
          onSubmit={() => incident.mutate()}
          loading={incident.isPending}
        />
        <LookupForm
          title="Replay context"
          label="Replay run ID"
          placeholder="replay-v3-hurricane-pharma-001"
          value={replayRunId}
          onChange={setReplayRunId}
          onSubmit={() => replay.mutate()}
          loading={replay.isPending}
        />
      </div>

      {shipment.isError ? <div className="state-panel error">{errorMessage(shipment.error, 'Shipment context')}</div> : null}
      {customer.isError ? <div className="state-panel error">{errorMessage(customer.error, 'Customer impact')}</div> : null}
      {incident.isError ? <div className="state-panel error">{errorMessage(incident.error, 'Incident timeline')}</div> : null}
      {replay.isError ? <div className="state-panel error">{errorMessage(replay.error, 'Replay context')}</div> : null}

      {resultCards.every((entry) => !entry.result) &&
      !shipment.isPending &&
      !customer.isPending &&
      !incident.isPending &&
      !replay.isPending ? (
        <div className="state-panel">Enter a V3 fixture ID and load context.</div>
      ) : null}

      <div className="domain-result-grid">
        {resultCards.map((entry) =>
          entry.result ? <ResultCard key={entry.kind} title={entry.title} result={entry.result} /> : null
        )}
      </div>
    </main>
  );
}
