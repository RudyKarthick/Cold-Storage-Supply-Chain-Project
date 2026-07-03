import { useState } from 'react';
import { useMutation, useQuery } from '@tanstack/react-query';
import {
  ApiError,
  askCopilot,
  fetchV3CustomerImpact,
  fetchV3IncidentTimeline,
  fetchV3ReplayLinkedIncidentContext,
  fetchV3ShipmentContext
} from '../api/client';
import type {
  CopilotAnswer,
  CopilotAskRequest,
  CopilotCitation,
  CopilotOperationalBriefSection,
  V3CustomerImpactResponse,
  V3DomainMetadata,
  V3IncidentTimelineResponse,
  V3ReplayLinkedIncidentContextResponse,
  V3ShipmentContextResponse
} from '../api/types';

function citationList(answer: CopilotAnswer): CopilotCitation[] {
  return answer.citedChunks ?? answer.citations ?? answer.sources ?? [];
}

function insufficientContext(answer: CopilotAnswer): string | null {
  const value = answer.insufficientContext ?? answer.insufficient_context;
  if (value === true) {
    return 'Insufficient context returned by knowledge-service.';
  }
  if (typeof value === 'string' && value.trim().length > 0) {
    return value;
  }
  return null;
}

function isUngrounded(answer: CopilotAnswer, citations: CopilotCitation[], insufficient: string | null): boolean {
  return Boolean(answer.answer && citations.length === 0 && !insufficient);
}

function errorText(error: unknown): string {
  if (error instanceof ApiError) {
    return `Knowledge service request failed with status ${error.status}.`;
  }
  return 'Knowledge service request failed.';
}

function CitationRow({ citation, index }: { citation: CopilotCitation; index: number }) {
  const label = citation.citation ?? citation.sourceId ?? citation.chunkId ?? `Source ${index + 1}`;
  return (
    <li>
      <strong>{label}</strong>
      {typeof citation.score === 'number' ? <span>Score {citation.score.toFixed(3)}</span> : null}
      {citation.text ? <p>{citation.text}</p> : null}
    </li>
  );
}

function statusLabel(status: string | undefined): string {
  switch (status) {
    case 'NOT_PROVIDED':
      return 'No context provided';
    case 'NOT_SUPPORTED_YET':
      return 'Not supported yet';
    case 'AVAILABLE':
      return 'Included';
    case 'PARTIAL':
      return 'Partially included';
    case 'UNAVAILABLE':
      return 'Unavailable';
    case 'NOT_REQUESTED':
      return 'Not requested';
    case 'NOT_RESOLVED':
      return 'Not resolved';
    case 'LIMITED':
      return 'Partial';
    case 'READY':
      return 'Available';
    case 'NOT_READY':
      return 'Not resolved';
    default:
      return status ? status.toLowerCase().replaceAll('_', ' ') : 'Unknown';
  }
}

function formatPercent(value: number | undefined): string {
  if (typeof value !== 'number' || Number.isNaN(value)) {
    return 'Not available';
  }
  return `${Math.round(value * 100)}%`;
}

function listOrFallback(items: string[] | undefined, fallback: string): string {
  return items && items.length > 0 ? items.join(', ') : fallback;
}

function optional(value: string): string | undefined {
  const trimmed = value.trim();
  return trimmed.length > 0 ? trimmed : undefined;
}

interface V3CopilotContextIds {
  shipmentId?: string;
  customerId?: string;
  incidentId?: string;
  replayRunId?: string;
}

type V3CopilotContextResult =
  | V3ShipmentContextResponse
  | V3CustomerImpactResponse
  | V3IncidentTimelineResponse
  | V3ReplayLinkedIncidentContextResponse;

interface V3CopilotContextQuery {
  data?: V3CopilotContextResult;
  isLoading: boolean;
  isError: boolean;
  error: unknown;
}

function hasV3Context(ids: V3CopilotContextIds | null): boolean {
  return Boolean(ids?.shipmentId || ids?.customerId || ids?.incidentId || ids?.replayRunId);
}

function domainErrorText(error: unknown, label: string): string {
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

function ContextSummary({ result }: { result: V3CopilotContextResult }) {
  const data = result.data;
  return (
    <table className="mini-table">
      <tbody>
        {'shipmentId' in data ? (
          <>
            <tr>
              <td>Shipment</td>
              <td>{data.shipmentId}</td>
            </tr>
            <tr>
              <td>Customer</td>
              <td>{field(data.customer, 'customerId')}</td>
            </tr>
            <tr>
              <td>SLA</td>
              <td>{field(data.slaPolicy, 'slaPolicyId')}</td>
            </tr>
          </>
        ) : null}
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

function DomainContextCard({
  title,
  id,
  query
}: {
  title: string;
  id: string | undefined;
  query: V3CopilotContextQuery;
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
      {query.isError ? <p className="inline-error">{domainErrorText(query.error, title)}</p> : null}
      {query.data ? (
        <>
          <DomainMetadata metadata={query.data.metadata} />
          <ContextSummary result={query.data} />
        </>
      ) : null}
    </section>
  );
}

function RetrievedDomainContext({ ids, token }: { ids: V3CopilotContextIds | null; token: string }) {
  const shipment = useQuery({
    queryKey: ['copilot', 'v3-domain', 'shipment', ids?.shipmentId],
    queryFn: () => fetchV3ShipmentContext(ids?.shipmentId ?? '', token),
    enabled: Boolean(ids?.shipmentId)
  });
  const customer = useQuery({
    queryKey: ['copilot', 'v3-domain', 'customer', ids?.customerId],
    queryFn: () => fetchV3CustomerImpact(ids?.customerId ?? '', token),
    enabled: Boolean(ids?.customerId)
  });
  const incident = useQuery({
    queryKey: ['copilot', 'v3-domain', 'incident', ids?.incidentId],
    queryFn: () => fetchV3IncidentTimeline(ids?.incidentId ?? '', token),
    enabled: Boolean(ids?.incidentId)
  });
  const replay = useQuery({
    queryKey: ['copilot', 'v3-domain', 'replay', ids?.replayRunId],
    queryFn: () => fetchV3ReplayLinkedIncidentContext(ids?.replayRunId ?? '', token),
    enabled: Boolean(ids?.replayRunId)
  });

  if (!ids) {
    return null;
  }

  return (
    <section className="copilot-response">
      <div className="analytics-panel-heading">
        <h3>Retrieved Domain Context</h3>
        <span className="status-pill">{hasV3Context(ids) ? 'fixture-backed' : 'not provided'}</span>
      </div>
      <p className="muted">
        V3 domain context is displayed alongside the answer only. It is fixture-backed reference data and
        does not make an uncited Copilot answer grounded.
      </p>
      {!hasV3Context(ids) ? <div className="state-panel">No V3 domain IDs were provided.</div> : null}
      {hasV3Context(ids) ? (
        <div className="copilot-domain-grid">
          <DomainContextCard title="Shipment context" id={ids.shipmentId} query={shipment} />
          <DomainContextCard title="Customer impact" id={ids.customerId} query={customer} />
          <DomainContextCard title="Incident timeline" id={ids.incidentId} query={incident} />
          <DomainContextCard title="Replay-linked incident context" id={ids.replayRunId} query={replay} />
        </div>
      ) : null}
    </section>
  );
}

function OperationalContextPanel({ answer }: { answer: CopilotAnswer }) {
  const sections = answer.contextBundleSummary;
  const sectionEntries = [
    ['Knowledge', sections?.knowledge],
    ['Prediction', sections?.prediction],
    ['Decision', sections?.decision],
    ['Domain', sections?.domain],
    ['Digital Twin', sections?.digitalTwin],
    ['Replay', sections?.replay]
  ] as const;

  return (
    <section className="copilot-response operational-context-panel">
      <div className="analytics-panel-heading">
        <h3>Operational Context</h3>
        <span className="status-pill">{answer.groundingReadiness ?? 'Unknown readiness'}</span>
      </div>
      <p className="muted">
        Context is assembled by the BFF for operator visibility. It does not change the Copilot answer
        and does not make an uncited answer grounded.
      </p>
      <div className="analytics-kpi-grid compact">
        <div className="metric-card">
          <span>Detected intent</span>
          <strong>{answer.detectedIntent ?? 'Unknown'}</strong>
        </div>
        <div className="metric-card">
          <span>Coverage score</span>
          <strong>{formatPercent(answer.coverageScore)}</strong>
        </div>
        <div className="metric-card">
          <span>Grounding readiness</span>
          <strong>{answer.groundingReadiness ?? 'Unknown'}</strong>
        </div>
        <div className="metric-card">
          <span>Fixture-backed</span>
          <strong>{String(answer.fixtureMetadata?.fixtureBacked ?? false)}</strong>
        </div>
      </div>
      <table className="mini-table">
        <tbody>
          <tr>
            <td>Missing context</td>
            <td>{listOrFallback(answer.missingContext, 'None reported')}</td>
          </tr>
          <tr>
            <td>Context warnings</td>
            <td>{listOrFallback(answer.contextWarnings, 'None reported')}</td>
          </tr>
          <tr>
            <td>Production data</td>
            <td>{String(answer.fixtureMetadata?.productionData ?? false)}</td>
          </tr>
          <tr>
            <td>Sources</td>
            <td>{listOrFallback(answer.fixtureMetadata?.sources, 'No operational context source')}</td>
          </tr>
        </tbody>
      </table>
      {answer.fixtureMetadata?.warning ? (
        <div className="state-panel warning">{answer.fixtureMetadata.warning}</div>
      ) : null}
      {sections ? (
        <div className="context-section-grid">
          {sectionEntries.map(([label, section]) => (
            <div className="context-section-card" key={label}>
              <span>{label}</span>
              <strong>{statusLabel(section?.status)}</strong>
              <small>
                fixtureBacked={String(section?.fixtureBacked ?? false)} · productionData=
                {String(section?.productionData ?? false)}
              </small>
            </div>
          ))}
        </div>
      ) : null}
    </section>
  );
}

function BriefSection({
  title,
  section
}: {
  title: string;
  section: CopilotOperationalBriefSection | undefined;
}) {
  if (!section) {
    return null;
  }
  return (
    <div className="context-section-card brief-section-card">
      <div className="analytics-panel-heading">
        <h4>{section.title ?? title}</h4>
        <span className="status-pill">{statusLabel(section.status)}</span>
      </div>
      <p>{section.summary}</p>
      {section.evidence && section.evidence.length > 0 ? (
        <div className="evidence-chip-row">
          {section.evidence.map((item) => (
            <span className="status-pill" key={`${title}-${item}`}>
              {item}
            </span>
          ))}
        </div>
      ) : (
        <p className="muted">No evidence references for this section.</p>
      )}
    </div>
  );
}

function OperationalBriefPanel({ answer }: { answer: CopilotAnswer }) {
  const brief = answer.operationalBrief;
  if (!brief) {
    return null;
  }

  return (
    <section className="copilot-response operational-brief-panel">
      <div className="analytics-panel-heading">
        <h3>Operational Brief</h3>
        <span className="status-pill">
          {answer.operationalBriefAvailable ? 'Available' : 'Partial'}
        </span>
      </div>
      <p className="muted">
        Deterministic, rule-based operational context summary. It is not an LLM answer and does not
        change grounded/ungrounded answer status.
      </p>
      {answer.operationalBriefWarnings && answer.operationalBriefWarnings.length > 0 ? (
        <div className="state-panel warning">{answer.operationalBriefWarnings.join(' ')}</div>
      ) : null}
      <div className="context-section-grid">
        <BriefSection title="Situation Summary" section={brief.situationSummary} />
        <BriefSection title="Risk / Prediction Summary" section={brief.riskPredictionSummary} />
        <BriefSection title="Decision / Advisory Summary" section={brief.decisionAdvisorySummary} />
        <BriefSection title="Digital Twin Summary" section={brief.digitalTwinSummary} />
        <BriefSection title="Replay / Incident Summary" section={brief.replayIncidentSummary} />
      </div>
      <table className="mini-table">
        <tbody>
          <tr>
            <td>Missing context</td>
            <td>{listOrFallback(brief.missingContext, 'None reported')}</td>
          </tr>
          <tr>
            <td>Limitations</td>
            <td>{listOrFallback(answer.operationalBriefLimitations ?? brief.limitations, 'None reported')}</td>
          </tr>
          <tr>
            <td>Operator review notes</td>
            <td>{listOrFallback(brief.operatorReviewNotes, 'None reported')}</td>
          </tr>
        </tbody>
      </table>
      {answer.operationalBriefEvidence && answer.operationalBriefEvidence.length > 0 ? (
        <div className="evidence-card-list" aria-label="Operational brief evidence">
          {answer.operationalBriefEvidence.map((item) => (
            <span className="status-pill" key={`${item.section}-${item.label}-${item.value}`}>
              {item.section}: {item.label}={item.value}
            </span>
          ))}
        </div>
      ) : (
        <p className="muted">No operational brief evidence references were returned.</p>
      )}
      {answer.fixtureMetadata?.warning ? (
        <div className="state-panel warning">{answer.fixtureMetadata.warning}</div>
      ) : null}
    </section>
  );
}

export function CopilotPage({ token }: { token: string }) {
  const [query, setQuery] = useState('');
  const [containerId, setContainerId] = useState('');
  const [customerId, setCustomerId] = useState('');
  const [laneId, setLaneId] = useState('');
  const [facilityId, setFacilityId] = useState('');
  const [warehouseId, setWarehouseId] = useState('');
  const [slaPolicyId, setSlaPolicyId] = useState('');
  const [shipmentId, setShipmentId] = useState('');
  const [incidentId, setIncidentId] = useState('');
  const [replayRunId, setReplayRunId] = useState('');
  const [submittedDomainIds, setSubmittedDomainIds] = useState<V3CopilotContextIds | null>(null);
  const mutation = useMutation({
    mutationFn: () => {
      const request: CopilotAskRequest = {
        query: query.trim(),
        topK: 5,
        containerId: optional(containerId),
        customerId: optional(customerId),
        shipmentId: optional(shipmentId),
        incidentId: optional(incidentId),
        replayRunId: optional(replayRunId),
        laneId: optional(laneId),
        facilityId: optional(facilityId),
        warehouseId: optional(warehouseId),
        slaPolicyId: optional(slaPolicyId)
      };
      return askCopilot(request, token);
    }
  });
  const answer = mutation.data;
  const citations = answer ? citationList(answer) : [];
  const insufficient = answer ? insufficientContext(answer) : null;
  const ungrounded = answer ? isUngrounded(answer, citations, insufficient) : false;
  const canAsk = query.trim().length > 0 && !mutation.isPending;

  return (
    <main className="page-surface copilot-page">
      <div className="page-header">
        <div>
          <span className="eyebrow">Knowledge</span>
          <h2>Copilot</h2>
        </div>
      </div>

      <form
        className="copilot-form"
        onSubmit={(event) => {
          event.preventDefault();
          if (canAsk) {
            setSubmittedDomainIds({
              shipmentId: optional(shipmentId),
              customerId: optional(customerId),
              incidentId: optional(incidentId),
              replayRunId: optional(replayRunId)
            });
            mutation.mutate();
          }
        }}
      >
        <label htmlFor="copilot-query">Question</label>
        <textarea
          id="copilot-query"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          rows={4}
        />
        <div className="copilot-context-grid">
          <label>
            Container ID
            <input value={containerId} onChange={(event) => setContainerId(event.target.value)} />
          </label>
          <label>
            Customer ID
            <input value={customerId} onChange={(event) => setCustomerId(event.target.value)} />
          </label>
          <label>
            Lane ID
            <input value={laneId} onChange={(event) => setLaneId(event.target.value)} />
          </label>
          <label>
            Facility ID
            <input value={facilityId} onChange={(event) => setFacilityId(event.target.value)} />
          </label>
          <label>
            Warehouse ID
            <input value={warehouseId} onChange={(event) => setWarehouseId(event.target.value)} />
          </label>
          <label>
            SLA Policy ID
            <input value={slaPolicyId} onChange={(event) => setSlaPolicyId(event.target.value)} />
          </label>
          <label>
            Shipment ID
            <input value={shipmentId} onChange={(event) => setShipmentId(event.target.value)} />
          </label>
          <label>
            Incident ID
            <input value={incidentId} onChange={(event) => setIncidentId(event.target.value)} />
          </label>
          <label>
            Replay Run ID
            <input value={replayRunId} onChange={(event) => setReplayRunId(event.target.value)} />
          </label>
        </div>
        <button className="primary-button" type="submit" disabled={!canAsk}>
          {mutation.isPending ? 'Asking...' : 'Ask'}
        </button>
      </form>

      {mutation.isError ? <div className="state-panel error">{errorText(mutation.error)}</div> : null}

      {answer ? (
        <section className="copilot-answer">
          {insufficient ? <div className="state-panel">{insufficient}</div> : null}
          {ungrounded ? (
            <div className="state-panel warning">
              No sources returned by knowledge-service. Treat this answer as unverified and do not
              present it as grounded RAG evidence.
            </div>
          ) : null}
          {answer.contextEnrichment ? (
            <div className="copilot-response">
              <div className="analytics-panel-heading">
                <h3>Context</h3>
                <span className="status-pill">{statusLabel(answer.contextEnrichment.status)}</span>
              </div>
              <p className="muted">{answer.contextEnrichment.limitation}</p>
              <table className="mini-table">
                <tbody>
                  <tr>
                    <td>Metadata status</td>
                    <td>{statusLabel(answer.contextEnrichment.metadataStatus)}</td>
                  </tr>
                  <tr>
                    <td>Lookups available</td>
                    <td>
                      {answer.contextEnrichment.availableLookups} / {answer.contextEnrichment.requestedLookups}
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          ) : null}
          <OperationalContextPanel answer={answer} />
          <OperationalBriefPanel answer={answer} />
          <RetrievedDomainContext ids={submittedDomainIds} token={token} />
          {answer.answer ? (
            <div className="copilot-response">
              <div className="analytics-panel-heading">
                <h3>Answer</h3>
                <span className="status-pill">
                  {insufficient ? 'Insufficient context' : ungrounded ? 'Ungrounded' : 'Grounded'}
                </span>
              </div>
              <p>{answer.answer}</p>
            </div>
          ) : null}
          <div className="copilot-response">
            <h3>Sources</h3>
            {citations.length > 0 ? (
              <ol className="citation-list">
                {citations.map((citation, index) => (
                  <CitationRow
                    key={`${citation.chunkId ?? citation.sourceId ?? citation.citation ?? index}`}
                    citation={citation}
                    index={index}
                  />
                ))}
              </ol>
            ) : (
              <p className="muted">No sources returned.</p>
            )}
          </div>
        </section>
      ) : null}
    </main>
  );
}
