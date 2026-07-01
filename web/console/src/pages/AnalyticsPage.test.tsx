import { screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { fetchAnalyticsSummary } from '../api/client';
import { renderWithQueryClient } from '../test/render';
import { AnalyticsPage } from './AnalyticsPage';

vi.mock('../api/client', () => ({
  fetchAnalyticsSummary: vi.fn()
}));

const mockedFetchAnalyticsSummary = vi.mocked(fetchAnalyticsSummary);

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
      decisionAggregationScope: 'current decision ledger page'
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
    expect(screen.getByText('HIGH')).toBeInTheDocument();
    expect(screen.getAllByText('available data').length).toBeGreaterThan(0);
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
  });
});
