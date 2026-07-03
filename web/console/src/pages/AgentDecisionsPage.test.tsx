import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import {
  ApiError,
  fetchAgentDecisions,
  fetchAgentStatus,
  fetchV3CustomerImpact,
  fetchV3IncidentTimeline,
  fetchV3ReplayLinkedIncidentContext,
  fetchV3ShipmentContext
} from '../api/client';
import { renderWithQueryClient } from '../test/render';
import { AgentDecisionsPage } from './AgentDecisionsPage';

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
    approveAgentDecision: vi.fn(),
    fetchAgentDecisions: vi.fn(),
    fetchAgentStatus: vi.fn(),
    fetchV3CustomerImpact: vi.fn(),
    fetchV3IncidentTimeline: vi.fn(),
    fetchV3ReplayLinkedIncidentContext: vi.fn(),
    fetchV3ShipmentContext: vi.fn(),
    mockApiEnabled: false,
    rejectAgentDecision: vi.fn()
  };
});

const mockedFetchAgentDecisions = vi.mocked(fetchAgentDecisions);
const mockedFetchAgentStatus = vi.mocked(fetchAgentStatus);
const mockedFetchV3ShipmentContext = vi.mocked(fetchV3ShipmentContext);
const mockedFetchV3CustomerImpact = vi.mocked(fetchV3CustomerImpact);
const mockedFetchV3IncidentTimeline = vi.mocked(fetchV3IncidentTimeline);
const mockedFetchV3ReplayLinkedIncidentContext = vi.mocked(fetchV3ReplayLinkedIncidentContext);

const metadata = {
  fixtureBacked: true,
  source: 'docs/fixtures/v3',
  productionData: false,
  warning: 'V3 domain context is fixture-backed reference data only.'
};

describe('AgentDecisionsPage', () => {
  afterEach(() => {
    vi.clearAllMocks();
  });

  it('renders the empty decision-center state', async () => {
    mockedFetchAgentStatus.mockResolvedValue({
      killSwitchEnabled: false,
      pendingApprovals: []
    });
    mockedFetchAgentDecisions.mockResolvedValue({
      items: [],
      page: 0,
      size: 25,
      totalItems: 0,
      totalPages: 0
    });

    renderWithQueryClient(<AgentDecisionsPage token="test-token" />);

    expect(await screen.findByText('No agent decisions have been recorded.')).toBeInTheDocument();
    expect(screen.getByText('No pending human approvals.')).toBeInTheDocument();
  });

  it('renders decision rows and expandable Why panel', async () => {
    mockedFetchAgentStatus.mockResolvedValue({
      killSwitchEnabled: false,
      pendingApprovals: []
    });
    mockedFetchAgentDecisions.mockResolvedValue({
      items: [
        {
          decisionId: 'decision-1',
          containerId: 'container-1',
          outcome: 'WATCH',
          source: 'RULE_ENGINE',
          confidence: 0.82,
          reason: 'Temperature excursion threshold crossed.',
          actionType: 'WARN_OPERATOR',
          humanApprovalRequired: true,
          proposedAction: {
            type: 'WARN_OPERATOR'
          },
          guardrails: {
            allowed: true
          },
          decidedAt: '2026-06-30T12:00:00Z'
        }
      ],
      page: 0,
      size: 25,
      totalItems: 1,
      totalPages: 1
    });
    const user = userEvent.setup();

    renderWithQueryClient(<AgentDecisionsPage token="test-token" />);

    expect(await screen.findByText('container-1')).toBeInTheDocument();
    expect(screen.getByText('WARN_OPERATOR')).toBeInTheDocument();
    expect(screen.getByText('RULE_ENGINE')).toBeInTheDocument();
    expect(screen.getByText('82%')).toBeInTheDocument();
    expect(screen.getByText('Required')).toBeInTheDocument();

    await user.click(screen.getByText('Why'));

    expect(screen.getAllByText(/Temperature excursion threshold crossed/).length).toBeGreaterThan(0);
    expect(screen.getByText(/humanApprovalRequired/)).toBeInTheDocument();
    expect(screen.getByText('No domain linkage available for this decision yet.')).toBeInTheDocument();
    expect(mockedFetchV3ShipmentContext).not.toHaveBeenCalled();
  });

  it('renders fixture-backed business context when explicit decision linkage is present', async () => {
    mockedFetchAgentStatus.mockResolvedValue({
      killSwitchEnabled: false,
      pendingApprovals: []
    });
    mockedFetchAgentDecisions.mockResolvedValue({
      items: [
        {
          decisionId: 'decision-linked',
          containerId: 'container-v3-pharma-001',
          shipmentId: 'shp-pharma-001',
          customerId: 'cust-biscayne-pharma',
          incidentId: 'inc-hurricane-pharma-001',
          replayRunId: 'replay-v3-hurricane-pharma-001',
          outcome: 'PROPOSED',
          source: 'RULE_ENGINE',
          confidence: 0.91,
          reason: 'Critical shipment requires operator review.',
          actionType: 'WARN_OPERATOR',
          humanApprovalRequired: true,
          decidedAt: '2026-07-01T12:00:00Z'
        }
      ],
      page: 0,
      size: 25,
      totalItems: 1,
      totalPages: 1
    });
    mockedFetchV3ShipmentContext.mockResolvedValue({
      metadata,
      data: {
        shipmentId: 'shp-pharma-001',
        customer: { customerId: 'cust-biscayne-pharma' },
        slaPolicy: { slaPolicyId: 'sla-pharma-critical' }
      }
    });
    mockedFetchV3CustomerImpact.mockResolvedValue({
      metadata,
      data: {
        customerId: 'cust-biscayne-pharma',
        customer: { priority: 'HIGH' },
        impactSummary: { openIncidentCount: 1 }
      }
    });
    mockedFetchV3IncidentTimeline.mockResolvedValue({
      metadata,
      data: {
        incidentId: 'inc-hurricane-pharma-001',
        incident: { severity: 'CRITICAL' },
        timeline: [{ sequence: 1, type: 'INCIDENT_OPENED', entityId: 'inc-hurricane-pharma-001' }]
      }
    });
    mockedFetchV3ReplayLinkedIncidentContext.mockResolvedValue({
      metadata,
      data: {
        replayRunId: 'replay-v3-hurricane-pharma-001',
        replayRun: { result: 'DRY_RUN_ACCEPTED' },
        fixtureOnly: true
      }
    });
    const user = userEvent.setup();

    renderWithQueryClient(<AgentDecisionsPage token="test-token" />);

    expect(await screen.findByText('container-v3-pharma-001')).toBeInTheDocument();
    await user.click(screen.getByText('Why'));

    expect(await screen.findByText('Business Context')).toBeInTheDocument();
    expect(screen.getByText('Shipment shp-pharma-001')).toBeInTheDocument();
    expect(screen.getAllByText('Customer cust-biscayne-pharma').length).toBeGreaterThan(0);
    expect(screen.getByText('Incident inc-hurricane-pharma-001')).toBeInTheDocument();
    expect(screen.getByText('Replay replay-v3-hurricane-pharma-001')).toBeInTheDocument();
    expect(screen.getAllByText('Fixture-backed').length).toBeGreaterThan(0);
    expect(screen.getAllByText('false').length).toBeGreaterThan(0);
    expect(screen.getAllByText('docs/fixtures/v3').length).toBeGreaterThan(0);
    expect(screen.getAllByText('V3 domain context is fixture-backed reference data only.').length).toBeGreaterThan(0);
  });

  it('shows 404 state for missing linked fixture context', async () => {
    mockedFetchAgentStatus.mockResolvedValue({
      killSwitchEnabled: false,
      pendingApprovals: []
    });
    mockedFetchAgentDecisions.mockResolvedValue({
      items: [
        {
          decisionId: 'decision-missing-link',
          containerId: 'container-1',
          shipmentId: 'shp-missing',
          outcome: 'WATCH',
          source: 'RULE_ENGINE',
          confidence: 0.5,
          reason: 'Linked fixture missing.',
          actionType: 'WATCH',
          humanApprovalRequired: false,
          decidedAt: '2026-07-01T12:00:00Z'
        }
      ],
      page: 0,
      size: 25,
      totalItems: 1,
      totalPages: 1
    });
    mockedFetchV3ShipmentContext.mockRejectedValue(new ApiError('missing', 404));
    const user = userEvent.setup();

    renderWithQueryClient(<AgentDecisionsPage token="test-token" />);

    await screen.findByText('container-1');
    await user.click(screen.getByText('Why'));

    expect(
      await screen.findByText('Shipment context domain context was not found in the V3 fixture-backed data.')
    ).toBeInTheDocument();
  });

  it('shows unavailable state for linked fixture context service failure', async () => {
    mockedFetchAgentStatus.mockResolvedValue({
      killSwitchEnabled: false,
      pendingApprovals: []
    });
    mockedFetchAgentDecisions.mockResolvedValue({
      items: [
        {
          decisionId: 'decision-unavailable-link',
          containerId: 'container-1',
          customerId: 'cust-biscayne-pharma',
          outcome: 'WATCH',
          source: 'RULE_ENGINE',
          confidence: 0.5,
          reason: 'Linked fixture unavailable.',
          actionType: 'WATCH',
          humanApprovalRequired: false,
          decidedAt: '2026-07-01T12:00:00Z'
        }
      ],
      page: 0,
      size: 25,
      totalItems: 1,
      totalPages: 1
    });
    mockedFetchV3CustomerImpact.mockRejectedValue(new ApiError('unavailable', 503));
    const user = userEvent.setup();

    renderWithQueryClient(<AgentDecisionsPage token="test-token" />);

    await screen.findByText('container-1');
    await user.click(screen.getByText('Why'));

    expect(await screen.findByText('V3 domain context is unavailable.')).toBeInTheDocument();
  });

  it('renders current decision versus advisory recommendation comparison', async () => {
    mockedFetchAgentStatus.mockResolvedValue({
      killSwitchEnabled: false,
      pendingApprovals: []
    });
    mockedFetchAgentDecisions.mockResolvedValue({
      items: [
        {
          decisionId: 'decision-advisory',
          containerId: 'container-1',
          outcome: 'SUPPRESS',
          source: 'RULE_ENGINE',
          confidence: 0.72,
          reason: 'Rules found no eligible safety action.',
          actionType: 'SUPPRESS',
          humanApprovalRequired: false,
          decidedAt: '2026-07-01T12:00:00Z',
          advisoryRecommendation: {
            advisoryOnly: true,
            executable: false,
            warning: 'V3 recommendations are advisory only and do not trigger live actions.',
            metadata: {
              auditSeparationPreserved: true,
              actionsExecuted: false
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
                explanation: 'Advisory ranking only; no action will be executed.',
                ranking: {
                  score: 94,
                  rank: 1,
                  confidence: 0.82,
                  rankingFactors: ['critical risk state'],
                  limitations: []
                },
                policyFactors: ['business policy sla-urgency'],
                limitations: []
              }
            ]
          }
        }
      ],
      page: 0,
      size: 25,
      totalItems: 1,
      totalPages: 1
    });
    const user = userEvent.setup();

    renderWithQueryClient(<AgentDecisionsPage token="test-token" />);

    await screen.findByText('container-1');
    await user.click(screen.getByText('Why'));

    expect(screen.getByText('Current Decision')).toBeInTheDocument();
    expect(screen.getAllByText('Advisory Recommendation').length).toBeGreaterThan(0);
    expect(screen.getByText('Notify operator')).toBeInTheDocument();
    expect(screen.getByText('Different recommendation')).toBeInTheDocument();
    expect(screen.getByText('business policy sla-urgency')).toBeInTheDocument();
    expect(screen.getByText('Advisory Only')).toBeInTheDocument();
  });
});
