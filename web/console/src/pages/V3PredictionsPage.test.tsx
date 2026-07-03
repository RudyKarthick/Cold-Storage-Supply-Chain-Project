import { fireEvent, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError, inferV3Prediction } from '../api/client';
import { renderWithQueryClient } from '../test/render';
import { V3PredictionsPage } from './V3PredictionsPage';

vi.mock('../api/client', () => {
  class MockApiError extends Error {
    readonly status: number;

    constructor(message: string, status: number) {
      super(message);
      this.status = status;
    }
  }

  return {
    ApiError: MockApiError,
    inferV3Prediction: vi.fn()
  };
});

const mockedInferV3Prediction = vi.mocked(inferV3Prediction);

const predictionResponse = {
  active: true,
  enabled: true,
  fixtureBacked: true,
  productionData: false,
  runtimeServing: true,
  warning: 'Baseline synthetic reference inference only. Not production ML and not wired into decisions.',
  metadata: {
    fixtureBacked: true,
    productionData: false,
    trainingData: 'synthetic',
    runtimeServing: true
  },
  fallback: {
    active: false,
    reason: null
  },
  predictionTargets: {
    temperature_excursion_probability: {
      predictionScore: 0.5,
      confidence: 0.6,
      timeHorizonHours: 24,
      recommendedAction: 'review_with_operator',
      explanation: {
        summary:
          'temperature_excursion_probability is 0.500 over 24 hours using a deterministic synthetic baseline observed-rate rule.',
        topSignals: [
          {
            feature: 'temperature_rolling_mean_c',
            value: 5.5,
            interpretation: 'Thermal feature included as evidence for temperature or spoilage review.'
          }
        ],
        confidenceReason:
          'Confidence 0.600 is derived from baseline certainty around score 0.500 and synthetic support of 3/6 positive labels.',
        businessInterpretation:
          'Operators should review whether thermal conditions are trending toward commodity limits within the requested horizon.',
        limitations: ['Synthetic baseline reference only; not production ML and not SHAP/model attribution.'],
        recommendedOperatorReview:
          'Review the prediction with current telemetry, domain context, alerts, and operator judgment.',
        evidenceFieldsUsed: {
          temperature_rolling_mean_c: 5.5
        }
      }
    }
  }
};

describe('V3PredictionsPage', () => {
  afterEach(() => {
    vi.clearAllMocks();
  });

  it('renders the editable payload form and warning', () => {
    renderWithQueryClient(<V3PredictionsPage token="test-token" />);

    expect(screen.getByText('V3 Predictions')).toBeInTheDocument();
    expect(screen.getByText('Synthetic reference inference only.')).toBeInTheDocument();
    expect(screen.getByLabelText('Feature payload')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Run prediction' })).toBeInTheDocument();
  });

  it('renders prediction scores, metadata, and explanations', async () => {
    mockedInferV3Prediction.mockResolvedValue(predictionResponse);
    const user = userEvent.setup();

    renderWithQueryClient(<V3PredictionsPage token="test-token" />);
    await user.click(screen.getByRole('button', { name: 'Run prediction' }));

    expect(await screen.findByText('temperature excursion probability')).toBeInTheDocument();
    expect(screen.getByText('50%')).toBeInTheDocument();
    expect(screen.getByText('60%')).toBeInTheDocument();
    expect(screen.getByText('Baseline synthetic reference inference only. Not production ML and not wired into decisions.')).toBeInTheDocument();
    expect(screen.getByText('temperature_rolling_mean_c')).toBeInTheDocument();
    expect(screen.getByText('Synthetic baseline reference only; not production ML and not SHAP/model attribution.')).toBeInTheDocument();
    expect(screen.getByText('synthetic')).toBeInTheDocument();
  });

  it('shows a local invalid JSON payload error', async () => {
    const user = userEvent.setup();

    renderWithQueryClient(<V3PredictionsPage token="test-token" />);
    fireEvent.change(screen.getByLabelText('Feature payload'), { target: { value: '{bad' } });
    await user.click(screen.getByRole('button', { name: 'Run prediction' }));

    expect(await screen.findByText(/Expected property name|Unexpected token|JSON/)).toBeInTheDocument();
    expect(mockedInferV3Prediction).not.toHaveBeenCalled();
  });

  it('shows invalid payload errors returned by the API', async () => {
    mockedInferV3Prediction.mockRejectedValue(new ApiError('invalid', 400));
    const user = userEvent.setup();

    renderWithQueryClient(<V3PredictionsPage token="test-token" />);
    await user.click(screen.getByRole('button', { name: 'Run prediction' }));

    expect(
      await screen.findByText('Invalid prediction payload. Check that features is an object with numeric values.')
    ).toBeInTheDocument();
  });
});
