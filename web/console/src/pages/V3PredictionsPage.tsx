import { FormEvent, useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { ApiError, inferV3Prediction } from '../api/client';
import type { V3PredictionInferRequest, V3PredictionInferResponse, V3PredictionTargetResult } from '../api/types';

const samplePayload = `{
  "features": {
    "temperature_rolling_mean_c": 5.5,
    "temperature_deviation_from_setpoint_c": 3.5,
    "telemetry_missing_interval_count": 1,
    "shipment_sla_remaining_hours": 12
  },
  "time_horizon_hours": 24
}`;

function parsePayload(value: string): V3PredictionInferRequest {
  const parsed = JSON.parse(value) as unknown;
  if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
    throw new Error('Payload must be a JSON object.');
  }
  const payload = parsed as Partial<V3PredictionInferRequest>;
  if (!payload.features || typeof payload.features !== 'object' || Array.isArray(payload.features)) {
    throw new Error('Payload must include a features object.');
  }
  for (const [key, featureValue] of Object.entries(payload.features)) {
    if (typeof featureValue !== 'number' || Number.isNaN(featureValue)) {
      throw new Error(`Feature ${key} must be numeric.`);
    }
  }
  if (
    payload.time_horizon_hours !== undefined &&
    payload.time_horizon_hours !== null &&
    typeof payload.time_horizon_hours !== 'number'
  ) {
    throw new Error('time_horizon_hours must be numeric when provided.');
  }
  return {
    features: payload.features,
    time_horizon_hours: payload.time_horizon_hours ?? null
  };
}

function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    if (error.status === 400 || error.status === 422) {
      return 'Invalid prediction payload. Check that features is an object with numeric values.';
    }
    if (error.status === 503) {
      return 'RUL service V3 prediction inference is unavailable.';
    }
    return `Prediction request failed with status ${error.status}.`;
  }
  if (error instanceof Error) {
    return error.message;
  }
  return 'Prediction request failed.';
}

function MetadataPanel({ result }: { result: V3PredictionInferResponse }) {
  return (
    <section className="domain-metadata" aria-label="V3 prediction metadata">
      <div>
        <span>Fixture-backed</span>
        <strong>{String(result.fixtureBacked ?? result.metadata.fixtureBacked)}</strong>
      </div>
      <div>
        <span>Production data</span>
        <strong>{String(result.productionData ?? result.metadata.productionData)}</strong>
      </div>
      <div>
        <span>Training data</span>
        <strong>{String(result.metadata.trainingData ?? 'Unknown')}</strong>
      </div>
      <div>
        <span>Runtime serving</span>
        <strong>{String(result.runtimeServing)}</strong>
      </div>
      <p>{result.warning}</p>
    </section>
  );
}

function percent(value: number): string {
  return `${Math.round(value * 100)}%`;
}

function TargetCard({ name, target }: { name: string; target: V3PredictionTargetResult }) {
  return (
    <section className="analytics-panel prediction-target-card">
      <div className="analytics-panel-heading">
        <h3>{name.replaceAll('_', ' ')}</h3>
        <span className="status-pill">baseline/reference</span>
      </div>
      <div className="analytics-kpi-grid compact">
        <div className="analytics-kpi">
          <span>Score</span>
          <strong>{percent(target.predictionScore)}</strong>
        </div>
        <div className="analytics-kpi">
          <span>Confidence</span>
          <strong>{percent(target.confidence)}</strong>
        </div>
        <div className="analytics-kpi">
          <span>Horizon</span>
          <strong>{target.timeHorizonHours ?? 'Not available'}</strong>
        </div>
      </div>
      <h4>Explanation</h4>
      <p>{target.explanation.summary}</p>
      <p className="muted">{target.explanation.businessInterpretation}</p>
      <h4>Top signals</h4>
      {target.explanation.topSignals.length === 0 ? <p className="muted">No input evidence fields matched this target.</p> : null}
      {target.explanation.topSignals.length > 0 ? (
        <table className="mini-table">
          <tbody>
            {target.explanation.topSignals.map((signal) => (
              <tr key={signal.feature}>
                <td>{signal.feature}</td>
                <td>{signal.value}</td>
                <td>{signal.interpretation ?? 'Included as supporting evidence.'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : null}
      <h4>Confidence reason</h4>
      <p>{target.explanation.confidenceReason}</p>
      <h4>Limitations</h4>
      <ul className="plain-list">
        {target.explanation.limitations.map((limitation) => (
          <li key={limitation}>{limitation}</li>
        ))}
      </ul>
      <h4>Operator review</h4>
      <p>{target.explanation.recommendedOperatorReview}</p>
    </section>
  );
}

function ResultView({ result }: { result: V3PredictionInferResponse }) {
  const targets = Object.entries(result.predictionTargets ?? {});
  return (
    <section className="prediction-results">
      <MetadataPanel result={result} />
      {!result.active ? (
        <div className="state-panel warning">
          V3 prediction inference is inactive: {result.fallback?.reason ?? result.message ?? 'not available'}.
        </div>
      ) : null}
      {targets.length === 0 ? <div className="state-panel">No prediction targets returned.</div> : null}
      <div className="prediction-grid">
        {targets.map(([name, target]) => (
          <TargetCard key={name} name={name} target={target} />
        ))}
      </div>
    </section>
  );
}

export function V3PredictionsPage({ token }: { token: string }) {
  const [payload, setPayload] = useState(samplePayload);
  const [localError, setLocalError] = useState<string | null>(null);
  const mutation = useMutation({
    mutationFn: (request: V3PredictionInferRequest) => inferV3Prediction(request, token)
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
    <main className="page-surface predictions-page">
      <div className="page-header">
        <div>
          <span className="eyebrow">V3 / Synthetic baseline</span>
          <h2>V3 Predictions</h2>
        </div>
      </div>

      <section className="state-panel warning">
        <strong>Synthetic reference inference only.</strong>
        <p>
          This page demonstrates the V3 prediction contract and deterministic explanation metadata.
          It is not production ML, not SHAP attribution, and not wired into risk or agent decisions.
        </p>
      </section>

      <form className="prediction-form" onSubmit={submit}>
        <label>
          Feature payload
          <textarea value={payload} onChange={(event) => setPayload(event.target.value)} rows={12} />
        </label>
        <button className="primary-button" type="submit" disabled={mutation.isPending}>
          {mutation.isPending ? 'Running...' : 'Run prediction'}
        </button>
      </form>

      {localError ? <div className="state-panel error">{localError}</div> : null}
      {mutation.isError ? <div className="state-panel error">{errorMessage(mutation.error)}</div> : null}
      {mutation.data ? <ResultView result={mutation.data} /> : null}
      {!mutation.data && !mutation.isPending ? (
        <div className="state-panel">Submit the sample payload to view V3 synthetic prediction output.</div>
      ) : null}
    </main>
  );
}
