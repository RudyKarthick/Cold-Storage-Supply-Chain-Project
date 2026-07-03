import { fireEvent, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError, fetchV3Recommendations } from '../api/client';
import { renderWithQueryClient } from '../test/render';
import { V3RecommendationsPage } from './V3RecommendationsPage';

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
    fetchV3Recommendations: vi.fn()
  };
});

const mockedFetchV3Recommendations = vi.mocked(fetchV3Recommendations);

const recommendationResponse = {
  advisoryOnly: true,
  executable: false,
  warning: 'V3 recommendations are advisory only and do not trigger live actions.',
  contextId: 'ctx',
  containerId: 'container-1',
  hitlRequired: true,
  guardrailStatus: 'ALLOWED',
  metadata: {
    actionsExecuted: false,
    decisionMutation: false,
    llmUsed: false
  },
  recommendations: [
    {
      optionId: 'notify-operator',
      actionType: 'NOTIFY_OPERATOR',
      actionLabel: 'Notify operator',
      expectedBenefit: 'Improve operator visibility.',
      riskReductionRationale: 'Operator review can reduce unresolved risk.',
      operationalCostCategory: 'LOW',
      feasibilityStatus: 'FEASIBLE',
      guardrailStatus: 'ALLOWED',
      requiresHumanApproval: true,
      advisoryOnly: true,
      executable: false,
      explanation: 'Advisory ranking only; no action will be executed. Business policies influenced this advisory rank.',
      ranking: {
        score: 96,
        rank: 1,
        confidence: 0.82,
        rankingFactors: ['business policy sla-urgency'],
        limitations: []
      },
      policyFactors: ['business policy sla-urgency'],
      limitations: [],
      costImpactEstimate: {
        operationalCost: 'LOW',
        businessImpact: 'HIGH',
        factors: ['high business impact']
      }
    },
    {
      optionId: 'blocked-option',
      actionType: 'REROUTE_REQUEST',
      actionLabel: 'Request reroute',
      expectedBenefit: 'Reduce route exposure.',
      riskReductionRationale: 'Reroute may avoid disruption.',
      operationalCostCategory: 'HIGH',
      feasibilityStatus: 'BLOCKED',
      guardrailStatus: 'BLOCKED',
      requiresHumanApproval: true,
      advisoryOnly: true,
      executable: false,
      explanation: 'Blocked or downgraded actions remain advisory and non-executable.',
      ranking: {
        score: 20,
        rank: 2,
        confidence: 0.3,
        rankingFactors: [],
        limitations: ['guardrail blocks option']
      },
      policyFactors: ['business policy guardrail-blocking'],
      limitations: ['guardrail blocks option'],
      costImpactEstimate: {
        operationalCost: 'HIGH',
        businessImpact: 'HIGH',
        factors: []
      }
    }
  ]
};

describe('V3RecommendationsPage', () => {
  afterEach(() => {
    vi.clearAllMocks();
  });

  it('renders the editable context form and advisory warning', () => {
    renderWithQueryClient(<V3RecommendationsPage token="test-token" />);

    expect(screen.getByText('V3 Recommendations')).toBeInTheDocument();
    expect(screen.getByText('Advisory recommendation preview only.')).toBeInTheDocument();
    expect(screen.getByLabelText('Decision context payload')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Run recommendation' })).toBeInTheDocument();
  });

  it('displays recommendations, advisory warning, HITL, and guardrail status', async () => {
    mockedFetchV3Recommendations.mockResolvedValue(recommendationResponse);
    const user = userEvent.setup();

    renderWithQueryClient(<V3RecommendationsPage token="test-token" />);
    await user.click(screen.getByRole('button', { name: 'Run recommendation' }));

    expect(await screen.findByText('#1 Notify operator')).toBeInTheDocument();
    expect(screen.getByText('V3 recommendations are advisory only and do not trigger live actions.')).toBeInTheDocument();
    expect(screen.getAllByText('Required')[0]).toBeInTheDocument();
    expect(screen.getAllByText('BLOCKED')[0]).toBeInTheDocument();
    expect(screen.getByText('business policy sla-urgency')).toBeInTheDocument();
    expect(screen.getByText('LOW / HIGH')).toBeInTheDocument();
    expect(screen.getAllByText('false')[0]).toBeInTheDocument();
  });

  it('shows local JSON errors', async () => {
    const user = userEvent.setup();
    renderWithQueryClient(<V3RecommendationsPage token="test-token" />);

    fireEvent.change(screen.getByLabelText('Decision context payload'), { target: { value: '{bad' } });
    await user.click(screen.getByRole('button', { name: 'Run recommendation' }));

    expect(await screen.findByText(/Expected property name|Unexpected token|JSON/)).toBeInTheDocument();
    expect(mockedFetchV3Recommendations).not.toHaveBeenCalled();
  });

  it('shows API error state', async () => {
    mockedFetchV3Recommendations.mockRejectedValue(new ApiError('unavailable', 503));
    const user = userEvent.setup();

    renderWithQueryClient(<V3RecommendationsPage token="test-token" />);
    await user.click(screen.getByRole('button', { name: 'Run recommendation' }));

    expect(await screen.findByText('Agent service V3 advisory recommendations are unavailable.')).toBeInTheDocument();
  });
});
