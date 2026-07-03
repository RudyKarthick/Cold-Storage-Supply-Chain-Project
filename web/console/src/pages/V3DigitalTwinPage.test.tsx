import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import {
  ApiError,
  fetchV3DigitalTwinLane,
  fetchV3DigitalTwinReplaySnapshot,
  fetchV3DigitalTwinShipment,
  fetchV3DigitalTwinShipmentTimeline
} from '../api/client';
import { renderWithQueryClient } from '../test/render';
import { V3DigitalTwinPage } from './V3DigitalTwinPage';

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
    fetchV3DigitalTwinShipment: vi.fn(),
    fetchV3DigitalTwinShipmentTimeline: vi.fn(),
    fetchV3DigitalTwinLane: vi.fn(),
    fetchV3DigitalTwinReplaySnapshot: vi.fn()
  };
});

const metadata = {
  fixtureBacked: true,
  source: 'docs/fixtures/v3/digital-twin',
  productionData: false,
  warning: 'V3 digital twin context is fixture-backed reference data only.'
};

const timeline = [
  {
    eventId: 'twin-event-pharma-001',
    sequence: 1,
    timestamp: '2026-07-15T13:18:00Z',
    eventType: 'TELEMETRY_OBSERVED',
    entityType: 'CONTAINER',
    entityId: 'container-v3-pharma-001',
    summary: 'Temperature rose above the allowed pharma range.'
  },
  {
    eventId: 'twin-event-pharma-004',
    sequence: 4,
    timestamp: '2026-07-15T13:24:00Z',
    eventType: 'ADVISORY_RECOMMENDATION',
    entityType: 'RECOMMENDATION',
    entityId: 'twin-rec-pharma-facility-handoff',
    summary: 'Advisory recommendation suggests facility cold-storage handoff.'
  }
];

const mockedFetchShipment = vi.mocked(fetchV3DigitalTwinShipment);
const mockedFetchTimeline = vi.mocked(fetchV3DigitalTwinShipmentTimeline);
const mockedFetchLane = vi.mocked(fetchV3DigitalTwinLane);
const mockedFetchReplay = vi.mocked(fetchV3DigitalTwinReplaySnapshot);

describe('V3DigitalTwinPage', () => {
  afterEach(() => {
    vi.clearAllMocks();
  });

  it('renders lookup inputs and fixture warning', () => {
    renderWithQueryClient(<V3DigitalTwinPage token="test-token" />);

    expect(screen.getByText('V3 Digital Twin')).toBeInTheDocument();
    expect(screen.getByText('Fixture-backed reference Digital Twin only.')).toBeInTheDocument();
    expect(screen.getByLabelText('Shipment ID')).toBeInTheDocument();
    expect(screen.getByLabelText('Timeline shipment ID')).toBeInTheDocument();
    expect(screen.getByLabelText('Lane ID')).toBeInTheDocument();
    expect(screen.getByLabelText('Replay snapshot ID')).toBeInTheDocument();
    expect(screen.getByText('Enter a V3 Digital Twin fixture ID and load context.')).toBeInTheDocument();
  });

  it('loads shipment twin summary and displays metadata warning', async () => {
    mockedFetchShipment.mockResolvedValue({
      metadata,
      data: {
        shipmentId: 'shp-pharma-001',
        shipmentTwins: [{ twinId: 'twin-current-shp-pharma-001', twinType: 'CURRENT_STATE', currentRiskState: 'CRITICAL' }],
        containerTwins: [
          {
            containerId: 'container-v3-pharma-001',
            riskState: 'CRITICAL',
            temperatureState: { currentC: 9.4, trend: 'RISING' },
            humidityState: { currentPercent: 91 },
            telemetryContinuity: { missingIntervalCount: 0 }
          }
        ],
        laneTwins: [{ laneId: 'lane-mia-air-doral-pharma', routeScenario: 'HURRICANE_DISRUPTION' }],
        facilityTwins: [{ facilityId: 'fac-mia-air-cargo', coldStorageCapability: 'AVAILABLE' }],
        predictedStates: [
          {
            predictionType: 'temperature_excursion_probability',
            predictionScore: 0.86,
            confidence: 0.74,
            productionData: false,
            trainingData: 'synthetic',
            explanationSummary: 'Severe weather delay increases excursion probability.'
          }
        ],
        advisoryRecommendations: [
          {
            recommendationId: 'twin-rec-pharma-facility-handoff',
            actionType: 'FACILITY_COLD_STORAGE_HANDOFF',
            rank: 1,
            advisoryOnly: true,
            executable: false,
            explanation: 'Advisory-only recommendation.'
          }
        ],
        timeline,
        replaySnapshots: [{ replaySnapshotId: 'twin-replay-snapshot-pharma-001' }],
        fixtureOnly: true
      }
    });
    const user = userEvent.setup();

    renderWithQueryClient(<V3DigitalTwinPage token="test-token" />);
    await user.click(screen.getAllByRole('button', { name: 'Load' })[0]);

    expect(await screen.findByText('twin-current-shp-pharma-001')).toBeInTheDocument();
    expect(screen.getAllByText('container-v3-pharma-001').length).toBeGreaterThan(0);
    expect(screen.getByText('temperature_excursion_probability')).toBeInTheDocument();
    expect(screen.getByText('FACILITY_COLD_STORAGE_HANDOFF')).toBeInTheDocument();
    expect(screen.getAllByText('docs/fixtures/v3/digital-twin').length).toBeGreaterThan(0);
    expect(screen.getAllByText('V3 digital twin context is fixture-backed reference data only.').length).toBeGreaterThan(0);
  });

  it('loads lane context', async () => {
    mockedFetchLane.mockResolvedValue({
      metadata,
      data: {
        laneId: 'lane-mia-air-doral-pharma',
        laneTwins: [{ routeScenario: 'HURRICANE_DISRUPTION', disruptionStatus: 'SEVERE_WEATHER', plannedTransitTimeMinutes: 35 }],
        routeSegments: [
          { segmentId: 'seg-mia-doral-001', disruption: 'SEVERE_WEATHER', riskContribution: 'MEDIUM' },
          { segmentId: 'seg-mia-doral-002', disruption: 'WIND_AND_RAIN', riskContribution: 'HIGH' }
        ],
        shipmentTwins: [{ shipmentId: 'shp-pharma-001' }],
        fixtureOnly: true
      }
    });
    const user = userEvent.setup();

    renderWithQueryClient(<V3DigitalTwinPage token="test-token" />);
    await user.click(screen.getAllByRole('button', { name: 'Load' })[2]);

    expect(await screen.findByText('lane-mia-air-doral-pharma')).toBeInTheDocument();
    expect(screen.getByText('HURRICANE_DISRUPTION')).toBeInTheDocument();
    expect(screen.getByText('seg-mia-doral-001')).toBeInTheDocument();
    expect(screen.getByText('WIND_AND_RAIN')).toBeInTheDocument();
  });

  it('loads timeline events', async () => {
    mockedFetchTimeline.mockResolvedValue({
      metadata,
      data: {
        shipmentId: 'shp-pharma-001',
        timeline,
        eventCount: 2,
        historyMutated: false,
        fixtureOnly: true
      }
    });
    const user = userEvent.setup();

    renderWithQueryClient(<V3DigitalTwinPage token="test-token" />);
    await user.click(screen.getAllByRole('button', { name: 'Load' })[1]);

    expect(await screen.findByText('Actual: TELEMETRY_OBSERVED')).toBeInTheDocument();
    expect(screen.getByText('Advisory: ADVISORY_RECOMMENDATION')).toBeInTheDocument();
    expect(screen.getByText('Temperature rose above the allowed pharma range.')).toBeInTheDocument();
  });

  it('loads replay snapshot context', async () => {
    mockedFetchReplay.mockResolvedValue({
      metadata,
      data: {
        replaySnapshotId: 'twin-replay-snapshot-pharma-001',
        shipmentId: 'shp-pharma-001',
        replaySnapshot: {
          replayStatus: 'DRY_RUN_ACCEPTED',
          historicalDecision: 'WARN_OPERATOR',
          currentAdvisoryRecommendation: 'FACILITY_COLD_STORAGE_HANDOFF',
          comparisonSummary: 'Historical decision warned the operator.'
        },
        timeline,
        historyMutated: false,
        payloadSchemaChanged: false,
        advisoryOnly: true,
        fixtureOnly: true
      }
    });
    const user = userEvent.setup();

    renderWithQueryClient(<V3DigitalTwinPage token="test-token" />);
    await user.click(screen.getAllByRole('button', { name: 'Load' })[3]);

    expect(await screen.findByText('twin-replay-snapshot-pharma-001')).toBeInTheDocument();
    expect(screen.getByText('DRY_RUN_ACCEPTED')).toBeInTheDocument();
    expect(screen.getByText('WARN_OPERATOR')).toBeInTheDocument();
    expect(screen.getByText('Historical decision warned the operator.')).toBeInTheDocument();
  });

  it('shows clean 404 state', async () => {
    mockedFetchShipment.mockRejectedValue(new ApiError('missing', 404));
    const user = userEvent.setup();

    renderWithQueryClient(<V3DigitalTwinPage token="test-token" />);
    await user.click(screen.getAllByRole('button', { name: 'Load' })[0]);

    expect(await screen.findByText('Shipment twin was not found in the V3 fixture-backed Digital Twin context.')).toBeInTheDocument();
  });

  it('shows unavailable state', async () => {
    mockedFetchLane.mockRejectedValue(new ApiError('unavailable', 503));
    const user = userEvent.setup();

    renderWithQueryClient(<V3DigitalTwinPage token="test-token" />);
    await user.click(screen.getAllByRole('button', { name: 'Load' })[2]);

    expect(await screen.findByText('Ontology V3 Digital Twin context is unavailable.')).toBeInTheDocument();
  });
});
