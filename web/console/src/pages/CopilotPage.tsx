import { useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { ApiError, askCopilot } from '../api/client';
import type { CopilotAnswer, CopilotAskRequest, CopilotCitation } from '../api/types';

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
    default:
      return status ? status.toLowerCase().replaceAll('_', ' ') : 'Unknown';
  }
}

function optional(value: string): string | undefined {
  const trimmed = value.trim();
  return trimmed.length > 0 ? trimmed : undefined;
}

export function CopilotPage({ token }: { token: string }) {
  const [query, setQuery] = useState('');
  const [containerId, setContainerId] = useState('');
  const [customerId, setCustomerId] = useState('');
  const [laneId, setLaneId] = useState('');
  const [facilityId, setFacilityId] = useState('');
  const [warehouseId, setWarehouseId] = useState('');
  const [slaPolicyId, setSlaPolicyId] = useState('');
  const mutation = useMutation({
    mutationFn: () => {
      const request: CopilotAskRequest = {
        query: query.trim(),
        topK: 5,
        containerId: optional(containerId),
        customerId: optional(customerId),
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
