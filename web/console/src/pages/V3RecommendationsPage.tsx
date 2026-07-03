import { FormEvent, useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { ApiError, fetchV3Recommendations } from '../api/client';
import type { V3RecommendationRequest, V3RecommendationResponse, V3RecommendationResult } from '../api/types';

const samplePayload = `{
  "contextId": "ctx-v3-demo",
  "containerId": "container-v3-pharma-001",
  "predictionSummary": {
    "evidenceAvailable": true,
    "maxPredictionScore": 0.82,
    "confidence": 0.76,
    "summary": "Synthetic baseline predicts elevated temperature excursion and SLA breach risk."
  },
  "domainContextSummary": {
    "contextAvailable": true,
    "customerPriority": "HIGH",
    "slaAtRisk": true,
    "highValueShipment": true,
    "summary": "High-priority pharmaceutical shipment with SLA exposure."
  },
  "riskStateSummary": {
    "severity": "CRITICAL",
    "summary": "Critical cold-chain risk."
  },
  "shipmentContextSummary": {
    "shipmentId": "shp-pharma-001",
    "customerId": "cust-biscayne-pharma",
    "slaPolicyId": "sla-pharma-critical"
  },
  "commoditySensitivity": "HIGH",
  "operationalConstraints": {
    "refrigerationCapacityAvailable": true,
    "operatorCapacityAvailable": true,
    "laneDisruption": false,
    "missingEvidenceCount": 0
  },
  "guardrailStatus": "ALLOWED",
  "hitlRequired": true
}`;

function parsePayload(value: string): V3RecommendationRequest {
  const parsed = JSON.parse(value) as unknown;
  if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
    throw new Error('Payload must be a JSON object.');
  }
  return parsed as V3RecommendationRequest;
}

function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    if (error.status === 400 || error.status === 422) {
      return 'Invalid recommendation payload. Check enum values and advisory-only option fields.';
    }
    if (error.status === 503) {
      return 'Agent service V3 advisory recommendations are unavailable.';
    }
    return `Recommendation request failed with status ${error.status}.`;
  }
  if (error instanceof Error) {
    return error.message;
  }
  return 'Recommendation request failed.';
}

function percent(value: number): string {
  return `${Math.round(value * 100)}%`;
}

function RecommendationCard({ recommendation }: { recommendation: V3RecommendationResult }) {
  return (
    <section className="analytics-panel recommendation-card">
      <div className="analytics-panel-heading">
        <div>
          <h3>
            #{recommendation.ranking.rank} {recommendation.actionLabel}
          </h3>
          <p className="muted">{recommendation.actionType}</p>
        </div>
        <span className={recommendation.guardrailStatus === 'BLOCKED' ? 'status-pill danger' : 'status-pill'}>
          {recommendation.guardrailStatus}
        </span>
      </div>
      <div className="analytics-kpi-grid compact">
        <div className="analytics-kpi">
          <span>Score</span>
          <strong>{recommendation.ranking.score}</strong>
        </div>
        <div className="analytics-kpi">
          <span>Confidence</span>
          <strong>{percent(recommendation.ranking.confidence)}</strong>
        </div>
        <div className="analytics-kpi">
          <span>HITL</span>
          <strong>{recommendation.requiresHumanApproval ? 'Required' : 'Not required'}</strong>
        </div>
        <div className="analytics-kpi">
          <span>Executable</span>
          <strong>{String(recommendation.executable)}</strong>
        </div>
      </div>
      <dl className="detail-list">
        <div>
          <dt>Expected benefit</dt>
          <dd>{recommendation.expectedBenefit}</dd>
        </div>
        <div>
          <dt>Risk rationale</dt>
          <dd>{recommendation.riskReductionRationale}</dd>
        </div>
        <div>
          <dt>Cost / impact</dt>
          <dd>
            {recommendation.costImpactEstimate?.operationalCost ?? recommendation.operationalCostCategory} /{' '}
            {recommendation.costImpactEstimate?.businessImpact ?? 'Unknown'}
          </dd>
        </div>
      </dl>
      <h4>Policy factors</h4>
      {recommendation.policyFactors.length === 0 ? <p className="muted">No policy factors returned.</p> : null}
      {recommendation.policyFactors.length > 0 ? (
        <ul className="plain-list">
          {recommendation.policyFactors.map((factor) => (
            <li key={factor}>{factor}</li>
          ))}
        </ul>
      ) : null}
      <h4>Why</h4>
      <p>{recommendation.explanation}</p>
      {recommendation.limitations.length > 0 ? (
        <>
          <h4>Limitations</h4>
          <ul className="plain-list">
            {recommendation.limitations.map((limitation) => (
              <li key={limitation}>{limitation}</li>
            ))}
          </ul>
        </>
      ) : null}
    </section>
  );
}

function ResultView({ result }: { result: V3RecommendationResponse }) {
  return (
    <section className="prediction-results">
      <section className="domain-metadata" aria-label="V3 recommendation metadata">
        <div>
          <span>Advisory only</span>
          <strong>{String(result.advisoryOnly)}</strong>
        </div>
        <div>
          <span>Executable</span>
          <strong>{String(result.executable)}</strong>
        </div>
        <div>
          <span>Actions executed</span>
          <strong>{String(result.metadata.actionsExecuted)}</strong>
        </div>
        <div>
          <span>LLM used</span>
          <strong>{String(result.metadata.llmUsed)}</strong>
        </div>
        <p>{result.warning}</p>
      </section>
      {result.recommendations.length === 0 ? <div className="state-panel">No advisory recommendations returned.</div> : null}
      <div className="prediction-grid">
        {result.recommendations.map((recommendation) => (
          <RecommendationCard key={recommendation.optionId} recommendation={recommendation} />
        ))}
      </div>
    </section>
  );
}

export function V3RecommendationsPage({ token }: { token: string }) {
  const [payload, setPayload] = useState(samplePayload);
  const [localError, setLocalError] = useState<string | null>(null);
  const mutation = useMutation({
    mutationFn: (request: V3RecommendationRequest) => fetchV3Recommendations(request, token)
  });

  function submit(event: FormEvent) {
    event.preventDefault();
    setLocalError(null);
    try {
      mutation.mutate(parsePayload(payload));
    } catch (error) {
      setLocalError(errorMessage(error));
    }
  }

  return (
    <main className="page-surface recommendations-page">
      <div className="page-header">
        <div>
          <span className="eyebrow">V3 / Advisory decision intelligence</span>
          <h2>V3 Recommendations</h2>
        </div>
      </div>

      <section className="state-panel warning">
        <strong>Advisory recommendation preview only.</strong>
        <p>
          This page demonstrates deterministic policy-aware ranking. It does not execute actions, mutate decisions,
          call LLMs, or affect live agent behavior.
        </p>
      </section>

      <form className="prediction-form" onSubmit={submit}>
        <label>
          Decision context payload
          <textarea value={payload} onChange={(event) => setPayload(event.target.value)} rows={18} />
        </label>
        <button className="primary-button" type="submit" disabled={mutation.isPending}>
          {mutation.isPending ? 'Running...' : 'Run recommendation'}
        </button>
      </form>

      {localError ? <div className="state-panel error">{localError}</div> : null}
      {mutation.isError ? <div className="state-panel error">{errorMessage(mutation.error)}</div> : null}
      {mutation.data ? <ResultView result={mutation.data} /> : null}
      {!mutation.data && !mutation.isPending ? (
        <div className="state-panel">Submit the sample payload to view advisory V3 recommendation rankings.</div>
      ) : null}
    </main>
  );
}
