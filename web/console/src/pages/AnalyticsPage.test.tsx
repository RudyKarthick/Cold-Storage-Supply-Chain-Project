import { screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import {
  ApiError,
  fetchAnalyticsSummary,
  fetchV3CustomerImpact,
  fetchV3IncidentTimeline,
  fetchV3ReplayLinkedIncidentContext,
  fetchV3ShipmentContext
} from '../api/client';
import { renderWithQueryClient } from '../test/render';
import { AnalyticsPage } from './AnalyticsPage';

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
    fetchAnalyticsSummary: vi.fn(),
    fetchV3CustomerImpact: vi.fn(),
    fetchV3IncidentTimeline: vi.fn(),
    fetchV3ReplayLinkedIncidentContext: vi.fn(),
    fetchV3ShipmentContext: vi.fn()
  };
});

const mockedFetchAnalyticsSummary = vi.mocked(fetchAnalyticsSummary);
const mockedFetchV3CustomerImpact = vi.mocked(fetchV3CustomerImpact);
const mockedFetchV3IncidentTimeline = vi.mocked(fetchV3IncidentTimeline);
const mockedFetchV3ReplayLinkedIncidentContext = vi.mocked(fetchV3ReplayLinkedIncidentContext);
const mockedFetchV3ShipmentContext = vi.mocked(fetchV3ShipmentContext);

const metadata = {
  fixtureBacked: true,
  source: 'docs/fixtures/v3',
  productionData: false,
  warning: 'V3 domain context is fixture-backed reference data only.'
};

describe('AnalyticsPage', () => {
  afterEach(() => {
    vi.clearAllMocks();
  });

  it('renders decision summary cards and available ontology enrichment status', async () => {
    mockedFetchAnalyticsSummary.mockResolvedValue({
      totalDecisions: 12,
      humanApprovalRequiredCount: 3,
      decisionsByOutcome: {
        APPROVED: 8,
        REJECTED: 4
      },
      decisionsBySource: {
        RULE_ENGINE: 9,
        HUMAN: 3
      },
      rulModelHealth: {
        model_loading_enabled: false,
        deterministic_fallback: {
          active: true
        }
      },
      ontologyEnrichment: {
        status: 'AVAILABLE_DATA',
        limitation: 'Linked decision metadata was available.',
        decisionsByCustomerPriority: {
          HIGH: 5
        },
        decisionsBySlaPolicy: {
          EXPRESS: 4
        },
        decisionsByTransportLane: {},
        decisionsByFacility: {},
        decisionsByWarehouse: {}
      },
      decisionAggregationScope: 'current decision ledger page',
      v3DomainContextLinkage: null,
      advisoryMetrics: {
        advisoryOnly: true,
        recommendationFrequency: 4,
        recommendationCategories: { NOTIFY_OPERATOR: 2, MONITOR_ONLY: 2 },
        policyUsage: { 'business policy sla-urgency': 3 },
        hitlFrequency: 2,
        guardrailBlocks: 1,
        confidenceDistribution: { HIGH: 2, MEDIUM: 2, LOW: 0 },
        warning: 'Advisory recommendation analytics are reference metrics only.'
      }
    });

    renderWithQueryClient(<AnalyticsPage token="test-token" />);

    expect(await screen.findByText('Total decisions')).toBeInTheDocument();
    expect(screen.getByText('12')).toBeInTheDocument();
    expect(screen.getByText('Human approval required')).toBeInTheDocument();
    expect(screen.getAllByText('3').length).toBeGreaterThan(0);
    expect(screen.getByText('RUL model loading')).toBeInTheDocument();
    expect(screen.getByText('Disabled')).toBeInTheDocument();
    expect(screen.getByText('Deterministic fallback')).toBeInTheDocument();
    expect(screen.getByText('Active')).toBeInTheDocument();
    expect(screen.getByText('Decisions by customer priority')).toBeInTheDocument();
    expect(screen.getAllByText('HIGH').length).toBeGreaterThan(0);
    expect(screen.getAllByText('available data').length).toBeGreaterThan(0);
    expect(screen.getByText('No V3 domain linkage available for analytics yet.')).toBeInTheDocument();
    expect(screen.getByText('Decision Intelligence Analytics')).toBeInTheDocument();
    expect(screen.getByText('Recommendation frequency')).toBeInTheDocument();
    expect(screen.getByText('Guardrail blocks')).toBeInTheDocument();
    expect(screen.getByText('NOTIFY_OPERATOR')).toBeInTheDocument();
    expect(screen.getByText('business policy sla-urgency')).toBeInTheDocument();
    expect(screen.getByText('Advisory recommendation analytics are reference metrics only.')).toBeInTheDocument();
  });

  it('renders future-linkage status when ontology analytics cannot be derived yet', async () => {
    mockedFetchAnalyticsSummary.mockResolvedValue({
      totalDecisions: 0,
      humanApprovalRequiredCount: 0,
      decisionsByOutcome: {},
      decisionsBySource: {},
      rulModelHealth: null,
      ontologyEnrichment: {
        status: 'REQUIRES_DECISION_TO_ONTOLOGY_LINKAGE',
        limitation: 'Decision records do not include ontology linkage fields yet.',
        decisionsByCustomerPriority: {},
        decisionsBySlaPolicy: {},
        decisionsByTransportLane: {},
        decisionsByFacility: {},
        decisionsByWarehouse: {}
      },
      decisionAggregationScope: 'current decision ledger page'
    });

    renderWithQueryClient(<AnalyticsPage token="test-token" />);

    expect(await screen.findAllByText('requires future decision-to-ontology linkage')).toHaveLength(5);
    expect(screen.getAllByText('Decision records do not include ontology linkage fields yet.').length).toBeGreaterThan(0);
    expect(screen.getByText('No V3 domain linkage available for analytics yet.')).toBeInTheDocument();
    expect(screen.getByText('No advisory recommendation metrics are available yet.')).toBeInTheDocument();
    expect(mockedFetchV3CustomerImpact).not.toHaveBeenCalled();
  });

  it('renders V3 fixture-backed domain analytics when linkage exists', async () => {
    mockedFetchAnalyticsSummary.mockResolvedValue({
      totalDecisions: 2,
      humanApprovalRequiredCount: 1,
      decisionsByOutcome: { PROPOSED: 1, WATCH: 1 },
      decisionsBySource: { RULE_ENGINE: 2 },
      rulModelHealth: null,
      ontologyEnrichment: {
        status: 'PARTIAL_AVAILABLE_DATA',
        limitation: 'Mock linkage available.',
        decisionsByCustomerPriority: {},
        decisionsBySlaPolicy: {},
        decisionsByTransportLane: {},
        decisionsByFacility: {},
        decisionsByWarehouse: {}
      },
      decisionAggregationScope: 'mock dataset',
      v3DomainContextLinkage: {
        shipmentId: 'shp-pharma-001',
        customerId: 'cust-biscayne-pharma',
        incidentId: 'inc-hurricane-pharma-001',
        replayRunId: 'replay-v3-hurricane-pharma-001'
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
    mockedFetchV3ShipmentContext.mockResolvedValue({
      metadata,
      data: {
        shipmentId: 'shp-pharma-001',
        slaPolicy: { slaPolicyId: 'sla-pharma-critical' },
        lane: { laneId: 'lane-mia-air-doral-pharma' }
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

    renderWithQueryClient(<AnalyticsPage token="test-token" />);

    expect(await screen.findByText('Domain Analytics Context')).toBeInTheDocument();
    expect(screen.getByText('Customer impact summary')).toBeInTheDocument();
    expect(await screen.findByText('cust-biscayne-pharma')).toBeInTheDocument();
    expect(screen.getByText('sla-pharma-critical')).toBeInTheDocument();
    expect(screen.getAllByText('inc-hurricane-pharma-001').length).toBeGreaterThan(0);
    expect(screen.getByText('DRY_RUN_ACCEPTED')).toBeInTheDocument();
    expect(screen.getAllByText('Fixture-backed').length).toBeGreaterThan(0);
    expect(screen.getAllByText('false').length).toBeGreaterThan(0);
    expect(screen.getAllByText('docs/fixtures/v3').length).toBeGreaterThan(0);
    expect(screen.getAllByText('V3 domain context is fixture-backed reference data only.').length).toBeGreaterThan(0);
  });

  it('renders 404 state for missing V3 analytics context', async () => {
    mockedFetchAnalyticsSummary.mockResolvedValue({
      totalDecisions: 1,
      humanApprovalRequiredCount: 0,
      decisionsByOutcome: {},
      decisionsBySource: {},
      rulModelHealth: null,
      ontologyEnrichment: {
        status: 'PARTIAL_AVAILABLE_DATA',
        limitation: 'Mock linkage available.',
        decisionsByCustomerPriority: {},
        decisionsBySlaPolicy: {},
        decisionsByTransportLane: {},
        decisionsByFacility: {},
        decisionsByWarehouse: {}
      },
      decisionAggregationScope: 'mock dataset',
      v3DomainContextLinkage: {
        shipmentId: 'shp-missing'
      }
    });
    mockedFetchV3ShipmentContext.mockRejectedValue(new ApiError('missing', 404));

    renderWithQueryClient(<AnalyticsPage token="test-token" />);

    expect(await screen.findByText('Shipment/SLA context was not found in the V3 fixture-backed domain context.')).toBeInTheDocument();
  });

  it('renders unavailable state for V3 analytics context', async () => {
    mockedFetchAnalyticsSummary.mockResolvedValue({
      totalDecisions: 1,
      humanApprovalRequiredCount: 0,
      decisionsByOutcome: {},
      decisionsBySource: {},
      rulModelHealth: null,
      ontologyEnrichment: {
        status: 'PARTIAL_AVAILABLE_DATA',
        limitation: 'Mock linkage available.',
        decisionsByCustomerPriority: {},
        decisionsBySlaPolicy: {},
        decisionsByTransportLane: {},
        decisionsByFacility: {},
        decisionsByWarehouse: {}
      },
      decisionAggregationScope: 'mock dataset',
      v3DomainContextLinkage: {
        customerId: 'cust-biscayne-pharma'
      }
    });
    mockedFetchV3CustomerImpact.mockRejectedValue(new ApiError('unavailable', 503));

    renderWithQueryClient(<AnalyticsPage token="test-token" />);

    expect(await screen.findByText('V3 domain context is unavailable.')).toBeInTheDocument();
  });
});
