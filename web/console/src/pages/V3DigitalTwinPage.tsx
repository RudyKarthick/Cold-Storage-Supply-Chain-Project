import { FormEvent, useState } from 'react';
import type { ReactNode } from 'react';
import { useMutation } from '@tanstack/react-query';
import {
  ApiError,
  fetchV3DigitalTwinLane,
  fetchV3DigitalTwinReplaySnapshot,
  fetchV3DigitalTwinShipment,
  fetchV3DigitalTwinShipmentTimeline
} from '../api/client';
import type {
  V3DigitalTwinLaneResponse,
  V3DigitalTwinMetadata,
  V3DigitalTwinReplaySnapshotResponse,
  V3DigitalTwinShipmentResponse,
  V3DigitalTwinTimelineResponse
} from '../api/types';

type TwinResult =
  | V3DigitalTwinShipmentResponse
  | V3DigitalTwinTimelineResponse
  | V3DigitalTwinLaneResponse
  | V3DigitalTwinReplaySnapshotResponse;

function optional(value: string): string {
  return value.trim();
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

function asRows(value: unknown): Array<Record<string, unknown>> {
  return Array.isArray(value) ? (value.filter((entry) => entry && typeof entry === 'object') as Array<Record<string, unknown>>) : [];
}

function errorMessage(error: unknown, label: string): string {
  if (error instanceof ApiError) {
    if (error.status === 404) {
      return `${label} was not found in the V3 fixture-backed Digital Twin context.`;
    }
    if (error.status === 503) {
      return 'Ontology V3 Digital Twin context is unavailable.';
    }
    return `${label} request failed with status ${error.status}.`;
  }
  return `${label} request failed.`;
}

function MetadataPanel({ metadata }: { metadata: V3DigitalTwinMetadata }) {
  return (
    <section className="domain-metadata" aria-label="V3 Digital Twin fixture metadata">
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

function LookupForm({
  title,
  label,
  value,
  placeholder,
  onChange,
  onSubmit,
  loading
}: {
  title: string;
  label: string;
  value: string;
  placeholder: string;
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

function SummaryCard({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="domain-result-card">
      <div className="analytics-panel-heading">
        <h3>{title}</h3>
        <span className="status-pill">fixture-backed</span>
      </div>
      {children}
    </section>
  );
}

function VisualTimeline({ events }: { events: Array<Record<string, unknown>> }) {
  if (events.length === 0) {
    return <div className="state-panel">No timeline events returned.</div>;
  }
  return (
    <ol className="domain-timeline twin-timeline" aria-label="Digital Twin visual timeline">
      {events.map((event, index) => {
        const type = field(event, 'eventType');
        const marker =
          type.includes('ADVISORY') || field(event, 'entityType') === 'RECOMMENDATION'
            ? 'Advisory'
            : type.includes('SIMULATED') || type.includes('PREDICT')
              ? 'Predicted'
              : type.includes('REPLAY')
                ? 'Replay'
                : 'Actual';
        return (
          <li key={`${field(event, 'eventId')}-${index}`} className={`timeline-marker ${marker.toLowerCase()}`}>
            <strong>{marker}: {type}</strong>
            <span>{field(event, 'entityId')}</span>
            <small>{field(event, 'timestamp')}</small>
            <p>{field(event, 'summary')}</p>
          </li>
        );
      })}
    </ol>
  );
}

function ShipmentResult({ result }: { result: V3DigitalTwinShipmentResponse }) {
  const data = result.data;
  const shipment = data.shipmentTwins?.[0];
  const container = data.containerTwins?.[0];
  const lane = data.laneTwins?.[0];
  const facility = data.facilityTwins?.[0];
  const prediction = data.predictedStates?.[0];
  const recommendation = data.advisoryRecommendations?.[0];
  return (
    <section className="domain-result-card">
      <div className="analytics-panel-heading">
        <h3>Shipment twin summary</h3>
        <span className="status-pill">read-only</span>
      </div>
      <MetadataPanel metadata={result.metadata} />
      <div className="domain-result-grid">
        <SummaryCard title="Shipment twin">
          <DataTable
            rows={[
              ['Shipment', data.shipmentId],
              ['Twin', field(shipment, 'twinId')],
              ['Type', field(shipment, 'twinType')],
              ['Status', field(shipment, 'currentStatus')],
              ['Risk', field(shipment, 'currentRiskState')],
              ['SLA exposure', field(shipment, 'slaExposure')]
            ]}
          />
        </SummaryCard>
        <SummaryCard title="Container state">
          <DataTable
            rows={[
              ['Container', field(container, 'containerId')],
              ['Risk', field(container, 'riskState')],
              ['Temperature', field(container?.temperatureState as Record<string, unknown> | undefined, 'currentC')],
              ['Temp trend', field(container?.temperatureState as Record<string, unknown> | undefined, 'trend')],
              ['Humidity', field(container?.humidityState as Record<string, unknown> | undefined, 'currentPercent')],
              ['Telemetry gaps', field(container?.telemetryContinuity as Record<string, unknown> | undefined, 'missingIntervalCount')]
            ]}
          />
        </SummaryCard>
        <SummaryCard title="Facility and lane context">
          <DataTable
            rows={[
              ['Lane', field(lane, 'laneId')],
              ['Route scenario', field(lane, 'routeScenario')],
              ['Disruption', field(lane, 'disruptionStatus')],
              ['Facility', field(facility, 'facilityId')],
              ['Cold storage', field(facility, 'coldStorageCapability')],
              ['Operating status', field(facility, 'operatingStatus')]
            ]}
          />
        </SummaryCard>
        <SummaryCard title="Predicted state">
          <DataTable
            rows={[
              ['Prediction', field(prediction, 'predictionType')],
              ['Score', field(prediction, 'predictionScore')],
              ['Confidence', field(prediction, 'confidence')],
              ['Training data', field(prediction, 'trainingData')],
              ['Production data', field(prediction, 'productionData')],
              ['Summary', field(prediction, 'explanationSummary')]
            ]}
          />
        </SummaryCard>
        <SummaryCard title="Advisory recommendation overlay">
          <DataTable
            rows={[
              ['Recommendation', field(recommendation, 'recommendationId')],
              ['Action', field(recommendation, 'actionType')],
              ['Rank', field(recommendation, 'rank')],
              ['Advisory only', field(recommendation, 'advisoryOnly')],
              ['Executable', field(recommendation, 'executable')],
              ['Explanation', field(recommendation, 'explanation')]
            ]}
          />
        </SummaryCard>
      </div>
      <SummaryCard title="Visual timeline">
        <VisualTimeline events={asRows(data.timeline)} />
      </SummaryCard>
      <details>
        <summary>Raw shipment twin JSON</summary>
        <pre>{JSON.stringify(result, null, 2)}</pre>
      </details>
    </section>
  );
}

function TimelineResult({ result }: { result: V3DigitalTwinTimelineResponse }) {
  return (
    <SummaryCard title="Timeline events">
      <MetadataPanel metadata={result.metadata} />
      <DataTable
        rows={[
          ['Shipment', result.data.shipmentId],
          ['Event count', result.data.eventCount],
          ['History mutated', result.data.historyMutated],
          ['Fixture only', result.data.fixtureOnly]
        ]}
      />
      <VisualTimeline events={asRows(result.data.timeline)} />
    </SummaryCard>
  );
}

function LaneResult({ result }: { result: V3DigitalTwinLaneResponse }) {
  const lane = result.data.laneTwins?.[0];
  return (
    <SummaryCard title="Lane context">
      <MetadataPanel metadata={result.metadata} />
      <DataTable
        rows={[
          ['Lane', result.data.laneId],
          ['Scenario', field(lane, 'routeScenario')],
          ['Disruption', field(lane, 'disruptionStatus')],
          ['Planned transit', field(lane, 'plannedTransitTimeMinutes')],
          ['Route segments', result.data.routeSegments?.length ?? 0],
          ['Shipment twins', result.data.shipmentTwins?.length ?? 0]
        ]}
      />
      <table className="mini-table">
        <tbody>
          {result.data.routeSegments?.map((segment) => (
            <tr key={field(segment, 'segmentId')}>
              <td>{field(segment, 'segmentId')}</td>
              <td>{field(segment, 'disruption')}</td>
              <td>{field(segment, 'riskContribution')}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </SummaryCard>
  );
}

function ReplayResult({ result }: { result: V3DigitalTwinReplaySnapshotResponse }) {
  return (
    <SummaryCard title="Replay snapshot context">
      <MetadataPanel metadata={result.metadata} />
      <DataTable
        rows={[
          ['Replay snapshot', result.data.replaySnapshotId],
          ['Shipment', result.data.shipmentId],
          ['Replay status', field(result.data.replaySnapshot, 'replayStatus')],
          ['Historical decision', field(result.data.replaySnapshot, 'historicalDecision')],
          ['Current advisory', field(result.data.replaySnapshot, 'currentAdvisoryRecommendation')],
          ['History mutated', result.data.historyMutated],
          ['Payload schema changed', result.data.payloadSchemaChanged],
          ['Advisory only', result.data.advisoryOnly]
        ]}
      />
      <p className="muted">{field(result.data.replaySnapshot, 'comparisonSummary')}</p>
      <VisualTimeline events={asRows(result.data.timeline)} />
    </SummaryCard>
  );
}

export function V3DigitalTwinPage({ token }: { token: string }) {
  const [shipmentId, setShipmentId] = useState('shp-pharma-001');
  const [laneId, setLaneId] = useState('lane-mia-air-doral-pharma');
  const [replaySnapshotId, setReplaySnapshotId] = useState('twin-replay-snapshot-pharma-001');

  const shipment = useMutation({ mutationFn: () => fetchV3DigitalTwinShipment(optional(shipmentId), token) });
  const timeline = useMutation({ mutationFn: () => fetchV3DigitalTwinShipmentTimeline(optional(shipmentId), token) });
  const lane = useMutation({ mutationFn: () => fetchV3DigitalTwinLane(optional(laneId), token) });
  const replay = useMutation({ mutationFn: () => fetchV3DigitalTwinReplaySnapshot(optional(replaySnapshotId), token) });

  const hasResult = Boolean(shipment.data || timeline.data || lane.data || replay.data);

  return (
    <main className="page-surface domain-page digital-twin-page">
      <div className="page-header">
        <div>
          <span className="eyebrow">V3 / Fixture-backed</span>
          <h2>V3 Digital Twin</h2>
        </div>
      </div>

      <section className="state-panel warning">
        <strong>Fixture-backed reference Digital Twin only.</strong>
        <p>
          This page visualizes fictional current-state, replay, and future-state Digital Twin context.
          It is read-only, not production data, and does not execute or mutate operational behavior.
        </p>
      </section>

      <div className="domain-lookup-grid">
        <LookupForm
          title="Shipment twin"
          label="Shipment ID"
          value={shipmentId}
          placeholder="shp-pharma-001"
          onChange={setShipmentId}
          onSubmit={() => shipment.mutate()}
          loading={shipment.isPending}
        />
        <LookupForm
          title="Shipment timeline"
          label="Timeline shipment ID"
          value={shipmentId}
          placeholder="shp-pharma-001"
          onChange={setShipmentId}
          onSubmit={() => timeline.mutate()}
          loading={timeline.isPending}
        />
        <LookupForm
          title="Lane context"
          label="Lane ID"
          value={laneId}
          placeholder="lane-mia-air-doral-pharma"
          onChange={setLaneId}
          onSubmit={() => lane.mutate()}
          loading={lane.isPending}
        />
        <LookupForm
          title="Replay snapshot"
          label="Replay snapshot ID"
          value={replaySnapshotId}
          placeholder="twin-replay-snapshot-pharma-001"
          onChange={setReplaySnapshotId}
          onSubmit={() => replay.mutate()}
          loading={replay.isPending}
        />
      </div>

      {shipment.isError ? <div className="state-panel error">{errorMessage(shipment.error, 'Shipment twin')}</div> : null}
      {timeline.isError ? <div className="state-panel error">{errorMessage(timeline.error, 'Shipment timeline')}</div> : null}
      {lane.isError ? <div className="state-panel error">{errorMessage(lane.error, 'Lane context')}</div> : null}
      {replay.isError ? <div className="state-panel error">{errorMessage(replay.error, 'Replay snapshot')}</div> : null}

      {!hasResult && !shipment.isPending && !timeline.isPending && !lane.isPending && !replay.isPending ? (
        <div className="state-panel">Enter a V3 Digital Twin fixture ID and load context.</div>
      ) : null}

      <div className="domain-result-grid">
        {shipment.data ? <ShipmentResult result={shipment.data} /> : null}
        {timeline.data ? <TimelineResult result={timeline.data} /> : null}
        {lane.data ? <LaneResult result={lane.data} /> : null}
        {replay.data ? <ReplayResult result={replay.data} /> : null}
      </div>
    </main>
  );
}
