import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import {
  ApiError,
  fetchV3CustomerImpact,
  fetchV3IncidentTimeline,
  fetchV3ReplayLinkedIncidentContext,
  fetchV3ShipmentContext
} from '../api/client';
import { renderWithQueryClient } from '../test/render';
import { DomainContextPage } from './DomainContextPage';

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
    fetchV3ShipmentContext: vi.fn(),
    fetchV3CustomerImpact: vi.fn(),
    fetchV3IncidentTimeline: vi.fn(),
    fetchV3ReplayLinkedIncidentContext: vi.fn()
  };
});

const metadata = {
  fixtureBacked: true,
  source: 'docs/fixtures/v3',
  productionData: false,
  warning: 'V3 domain context is fixture-backed reference data only.'
};

const mockedFetchV3ShipmentContext = vi.mocked(fetchV3ShipmentContext);
const mockedFetchV3CustomerImpact = vi.mocked(fetchV3CustomerImpact);
const mockedFetchV3IncidentTimeline = vi.mocked(fetchV3IncidentTimeline);
const mockedFetchV3ReplayLinkedIncidentContext = vi.mocked(fetchV3ReplayLinkedIncidentContext);

describe('DomainContextPage', () => {
  afterEach(() => {
    vi.clearAllMocks();
  });

  it('renders V3 lookup forms and fixture warning', () => {
    renderWithQueryClient(<DomainContextPage token="test-token" />);

    expect(screen.getByText('Domain Context')).toBeInTheDocument();
    expect(screen.getByText('Fixture-backed reference data only.')).toBeInTheDocument();
    expect(screen.getByLabelText('Shipment ID')).toBeInTheDocument();
    expect(screen.getByLabelText('Customer ID')).toBeInTheDocument();
    expect(screen.getByLabelText('Incident ID')).toBeInTheDocument();
    expect(screen.getByLabelText('Replay run ID')).toBeInTheDocument();
    expect(screen.getByText('Enter a V3 fixture ID and load context.')).toBeInTheDocument();
  });

  it('loads shipment context and displays fixture metadata', async () => {
    mockedFetchV3ShipmentContext.mockResolvedValue({
      metadata,
      data: {
        shipmentId: 'shp-pharma-001',
        customer: { customerId: 'cust-biscayne-pharma', priority: 'HIGH' },
        slaPolicy: { slaPolicyId: 'sla-pharma-express' },
        lane: { laneId: 'lane-mia-airport-warehouse' },
        carrier: { carrierId: 'carrier-atlantic-cold' },
        containerIds: ['container-pharma-001'],
        incidents: [],
        replayRuns: []
      }
    });
    const user = userEvent.setup();

    renderWithQueryClient(<DomainContextPage token="test-token" />);
    await user.click(screen.getAllByRole('button', { name: 'Load' })[0]);

    expect(await screen.findByText('shp-pharma-001')).toBeInTheDocument();
    expect(screen.getByText('cust-biscayne-pharma')).toBeInTheDocument();
    expect(screen.getByText('sla-pharma-express')).toBeInTheDocument();
    expect(screen.getByText('Fixture-backed')).toBeInTheDocument();
    expect(screen.getByText('Production data')).toBeInTheDocument();
    expect(screen.getAllByText('docs/fixtures/v3').length).toBeGreaterThan(0);
    expect(screen.getAllByText('V3 domain context is fixture-backed reference data only.').length).toBeGreaterThan(0);
  });

  it('loads customer impact', async () => {
    mockedFetchV3CustomerImpact.mockResolvedValue({
      metadata,
      data: {
        customerId: 'cust-biscayne-pharma',
        customer: { priority: 'HIGH' },
        defaultSlaPolicy: { slaPolicyId: 'sla-pharma-express' },
        impactSummary: {
          shipmentCount: 2,
          openIncidentCount: 1,
          criticalIncidentCount: 1
        }
      }
    });
    const user = userEvent.setup();

    renderWithQueryClient(<DomainContextPage token="test-token" />);
    await user.click(screen.getAllByRole('button', { name: 'Load' })[1]);

    expect(await screen.findByText('cust-biscayne-pharma')).toBeInTheDocument();
    expect(screen.getByText('sla-pharma-express')).toBeInTheDocument();
    expect(screen.getAllByText('1').length).toBeGreaterThan(0);
  });

  it('loads incident timeline', async () => {
    mockedFetchV3IncidentTimeline.mockResolvedValue({
      metadata,
      data: {
        incidentId: 'inc-hurricane-pharma-001',
        incident: { severity: 'CRITICAL' },
        shipment: { shipmentId: 'shp-pharma-001' },
        replayRuns: [{ replayRunId: 'replay-v3-hurricane-pharma-001' }],
        timeline: [
          {
            sequence: 1,
            type: 'ALERT',
            entityId: 'alert-001',
            timestamp: '2026-07-01T10:00:00Z',
            summary: 'Critical temperature excursion detected.'
          }
        ]
      }
    });
    const user = userEvent.setup();

    renderWithQueryClient(<DomainContextPage token="test-token" />);
    await user.click(screen.getAllByRole('button', { name: 'Load' })[2]);

    expect(await screen.findByText('inc-hurricane-pharma-001')).toBeInTheDocument();
    expect(screen.getByText('CRITICAL')).toBeInTheDocument();
    expect(screen.getByText('ALERT')).toBeInTheDocument();
    expect(screen.getByText('Critical temperature excursion detected.')).toBeInTheDocument();
  });

  it('loads replay-linked incident context', async () => {
    mockedFetchV3ReplayLinkedIncidentContext.mockResolvedValue({
      metadata,
      data: {
        replayRunId: 'replay-v3-hurricane-pharma-001',
        replayRun: { result: 'PASS' },
        incident: { incidentId: 'inc-hurricane-pharma-001' },
        shipmentContext: { shipmentId: 'shp-pharma-001' },
        fixtureOnly: true
      }
    });
    const user = userEvent.setup();

    renderWithQueryClient(<DomainContextPage token="test-token" />);
    await user.click(screen.getAllByRole('button', { name: 'Load' })[3]);

    expect(await screen.findByText('replay-v3-hurricane-pharma-001')).toBeInTheDocument();
    expect(screen.getByText('PASS')).toBeInTheDocument();
    expect(screen.getByText('inc-hurricane-pharma-001')).toBeInTheDocument();
  });

  it('shows a clean 404 state', async () => {
    mockedFetchV3ShipmentContext.mockRejectedValue(new ApiError('missing', 404));
    const user = userEvent.setup();

    renderWithQueryClient(<DomainContextPage token="test-token" />);
    await user.click(screen.getAllByRole('button', { name: 'Load' })[0]);

    expect(
      await screen.findByText('Shipment context was not found in the V3 fixture-backed domain context.')
    ).toBeInTheDocument();
  });

  it('shows ontology unavailable state', async () => {
    mockedFetchV3CustomerImpact.mockRejectedValue(new ApiError('unavailable', 503));
    const user = userEvent.setup();

    renderWithQueryClient(<DomainContextPage token="test-token" />);
    await user.click(screen.getAllByRole('button', { name: 'Load' })[1]);

    expect(await screen.findByText('Ontology V3 domain context is unavailable.')).toBeInTheDocument();
  });
});
