import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import {
  ApiError,
  askCopilot,
  fetchV3CustomerImpact,
  fetchV3IncidentTimeline,
  fetchV3ReplayLinkedIncidentContext,
  fetchV3ShipmentContext
} from '../api/client';
import { renderWithQueryClient } from '../test/render';
import { CopilotPage } from './CopilotPage';

vi.mock('../api/client', () => {
  class MockApiError extends Error {
    constructor(
      message: string,
      public readonly status: number
    ) {
      super(message);
    }
  }
  return {
    ApiError: MockApiError,
    askCopilot: vi.fn(),
    fetchV3CustomerImpact: vi.fn(),
    fetchV3IncidentTimeline: vi.fn(),
    fetchV3ReplayLinkedIncidentContext: vi.fn(),
    fetchV3ShipmentContext: vi.fn()
  };
});

const mockedAskCopilot = vi.mocked(askCopilot);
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

const operationalContext = {
  detectedIntent: 'SHIPMENT_INQUIRY',
  coverageScore: 0.67,
  missingContext: ['prediction'],
  groundingReadiness: 'READY',
  fixtureMetadata: {
    fixtureBacked: true,
    productionData: false,
    sources: ['docs/fixtures/v3'],
    warning: 'Operational context may include fixture-backed reference data only; it is not production customer data.'
  },
  contextWarnings: ['V3 domain context is fixture-backed reference data only.'],
  contextBundleSummary: {
    knowledge: {
      status: 'AVAILABLE',
      fixtureBacked: false,
      productionData: false,
      missingContext: [],
      warnings: []
    },
    domain: {
      status: 'AVAILABLE',
      fixtureBacked: true,
      productionData: false,
      missingContext: [],
      warnings: ['V3 domain context is fixture-backed reference data only.']
    },
    prediction: {
      status: 'UNAVAILABLE',
      fixtureBacked: false,
      productionData: false,
      missingContext: ['prediction'],
      warnings: ['prediction context service was unavailable.']
    },
    decision: {
      status: 'NOT_REQUESTED',
      fixtureBacked: false,
      productionData: false,
      missingContext: ['decision'],
      warnings: []
    },
    digitalTwin: {
      status: 'NOT_REQUESTED',
      fixtureBacked: false,
      productionData: false,
      missingContext: ['digitalTwin'],
      warnings: []
    },
    replay: {
      status: 'NOT_REQUESTED',
      fixtureBacked: false,
      productionData: false,
      missingContext: ['replay'],
      warnings: []
    }
  },
  operationalBriefAvailable: true,
  operationalBrief: {
    situationSummary: {
      title: 'Situation Summary',
      status: 'AVAILABLE',
      summary:
        'Detected SHIPMENT_INQUIRY with available read-only operational context. This brief is deterministic and separate from the Copilot answer.',
      evidence: ['shipmentId:shp-pharma-001', 'customerId:cust-biscayne-pharma']
    },
    riskPredictionSummary: {
      title: 'Risk / Prediction Summary',
      status: 'UNAVAILABLE',
      summary: 'No prediction context was available to the brief composer.',
      evidence: []
    },
    decisionAdvisorySummary: {
      title: 'Decision / Advisory Summary',
      status: 'NOT_REQUESTED',
      summary: 'No advisory decision context was available to the brief composer.',
      evidence: ['recommendationId:twin-rec-pharma-facility-handoff']
    },
    digitalTwinSummary: {
      title: 'Digital Twin Summary',
      status: 'NOT_REQUESTED',
      summary: 'No Digital Twin context was available to the brief composer.',
      evidence: ['replaySnapshotId:twin-replay-snapshot-pharma-001']
    },
    replayIncidentSummary: {
      title: 'Replay / Incident Summary',
      status: 'AVAILABLE',
      summary: 'Domain context may include incident references for operator review.',
      evidence: ['incidentId:inc-hurricane-pharma-001', 'replayRunId:replay-v3-hurricane-pharma-001']
    },
    missingContext: ['prediction'],
    operatorReviewNotes: [
      'Knowledge-service citations still determine whether the Copilot answer is grounded.',
      'Fixture-backed context is reference data only and must not be presented as production customer data.'
    ],
    limitations: [
      'Deterministic template-based operational brief only; no LLM generation or prompt orchestration is used.',
      'The brief does not change the knowledge-service answer and does not make uncited answers grounded.'
    ]
  },
  operationalBriefWarnings: [
    'Operational brief may include fixture-backed reference data only; it is not production customer data.'
  ],
  operationalBriefEvidence: [
    { section: 'domain', label: 'shipmentId', value: 'shp-pharma-001' },
    { section: 'domain', label: 'customerId', value: 'cust-biscayne-pharma' },
    { section: 'replay', label: 'replayRunId', value: 'replay-v3-hurricane-pharma-001' }
  ],
  operationalBriefLimitations: [
    'Deterministic template-based operational brief only; no LLM generation or prompt orchestration is used.',
    'The brief does not change the knowledge-service answer and does not make uncited answers grounded.'
  ]
};

describe('CopilotPage', () => {
  afterEach(() => {
    vi.clearAllMocks();
  });

  it('renders question input, optional context fields, and context status', async () => {
    mockedAskCopilot.mockResolvedValue({
      answer: 'Use the decision center to inspect recent guardrail outcomes.',
      citations: [
        {
          sourceId: 'ops-runbook',
          text: 'Decision center runbook excerpt.',
          score: 0.91
        }
      ],
      contextEnrichment: {
        status: 'PARTIAL',
        metadataStatus: 'AVAILABLE',
        requestedLookups: 2,
        availableLookups: 1,
        metadata: {},
        limitation: 'Some optional context was unavailable.'
      },
      ...operationalContext
    });
    mockedFetchV3CustomerImpact.mockResolvedValue({
      metadata,
      data: {
        customerId: 'customer-1',
        customer: { priority: 'HIGH' },
        impactSummary: { openIncidentCount: 0 }
      }
    });
    const user = userEvent.setup();

    renderWithQueryClient(<CopilotPage token="test-token" />);

    expect(screen.getByLabelText('Question')).toBeInTheDocument();
    expect(screen.getByText('Container ID')).toBeInTheDocument();
    expect(screen.getByText('Customer ID')).toBeInTheDocument();
    expect(screen.getByText('Lane ID')).toBeInTheDocument();
    expect(screen.getByText('Facility ID')).toBeInTheDocument();
    expect(screen.getByText('Warehouse ID')).toBeInTheDocument();
    expect(screen.getByText('SLA Policy ID')).toBeInTheDocument();
    expect(screen.getByText('Shipment ID')).toBeInTheDocument();
    expect(screen.getByText('Incident ID')).toBeInTheDocument();
    expect(screen.getByText('Replay Run ID')).toBeInTheDocument();

    await user.type(screen.getByLabelText('Question'), 'Why is this shipment risky?');
    await user.type(screen.getByLabelText('Container ID'), 'container-1');
    await user.type(screen.getByLabelText('Customer ID'), 'customer-1');
    await user.click(screen.getByRole('button', { name: 'Ask' }));

    expect(await screen.findByText('Partially included')).toBeInTheDocument();
    expect(screen.getByText('Operational Context')).toBeInTheDocument();
    expect(screen.getByText('Operational Brief')).toBeInTheDocument();
    expect(screen.getByText('Situation Summary')).toBeInTheDocument();
    expect(screen.getByText('Risk / Prediction Summary')).toBeInTheDocument();
    expect(screen.getByText('Decision / Advisory Summary')).toBeInTheDocument();
    expect(screen.getByText('Digital Twin Summary')).toBeInTheDocument();
    expect(screen.getByText('Replay / Incident Summary')).toBeInTheDocument();
    expect(screen.getByText(/deterministic and separate from the Copilot answer/)).toBeInTheDocument();
    expect(screen.getAllByText(/shipmentId=shp-pharma-001|shipmentId:shp-pharma-001/).length).toBeGreaterThan(0);
    expect(screen.getByText(/Knowledge-service citations still determine/)).toBeInTheDocument();
    expect(screen.getByText(/Deterministic template-based operational brief only/)).toBeInTheDocument();
    expect(screen.getByText('SHIPMENT_INQUIRY')).toBeInTheDocument();
    expect(screen.getByText('67%')).toBeInTheDocument();
    expect(screen.getAllByText('READY').length).toBeGreaterThan(0);
    expect(screen.getAllByText('prediction').length).toBeGreaterThan(0);
    expect(screen.getAllByText(/fixture-backed reference data only/).length).toBeGreaterThan(0);
    expect(screen.getByText('Some optional context was unavailable.')).toBeInTheDocument();
    expect(screen.getByText('1 / 2')).toBeInTheDocument();
    expect(screen.getByText('Use the decision center to inspect recent guardrail outcomes.')).toBeInTheDocument();
    expect(screen.getByText('ops-runbook')).toBeInTheDocument();
    expect(mockedAskCopilot).toHaveBeenCalledWith(
      expect.objectContaining({
        query: 'Why is this shipment risky?',
        containerId: 'container-1',
        customerId: 'customer-1',
        topK: 5
      }),
      'test-token'
    );
  });

  it('shows unavailable context status returned by the BFF', async () => {
    mockedAskCopilot.mockResolvedValue({
      insufficientContext: true,
      contextEnrichment: {
        status: 'UNAVAILABLE',
        metadataStatus: 'UNAVAILABLE',
        requestedLookups: 1,
        availableLookups: 0,
        metadata: {},
        limitation: 'Ontology service unavailable.'
      },
      ...operationalContext,
      groundingReadiness: 'LIMITED',
      missingContext: ['domain']
    });
    const user = userEvent.setup();

    renderWithQueryClient(<CopilotPage token="test-token" />);

    await user.type(screen.getByLabelText('Question'), 'What context is known?');
    await user.click(screen.getByRole('button', { name: 'Ask' }));

    expect((await screen.findAllByText('Unavailable')).length).toBeGreaterThanOrEqual(2);
    expect(screen.getByText('domain')).toBeInTheDocument();
    expect(screen.getByText('Insufficient context returned by knowledge-service.')).toBeInTheDocument();
    expect(screen.getByText('Ontology service unavailable.')).toBeInTheDocument();
  });

  it('labels answers without sources as ungrounded', async () => {
    mockedAskCopilot.mockResolvedValue({
      answer: 'This answer was returned without repository citations.',
      citations: [],
      ...operationalContext
    });
    const user = userEvent.setup();

    renderWithQueryClient(<CopilotPage token="test-token" />);

    await user.type(screen.getByLabelText('Question'), 'Why is this container critical?');
    await user.click(screen.getByRole('button', { name: 'Ask' }));

    expect(await screen.findByText('Ungrounded')).toBeInTheDocument();
    expect(screen.getByText('Operational Context')).toBeInTheDocument();
    expect(screen.getByText('Operational Brief')).toBeInTheDocument();
    expect(
      screen.getByText(/No sources returned by knowledge-service. Treat this answer as unverified/)
    ).toBeInTheDocument();
    expect(screen.getByText('No sources returned.')).toBeInTheDocument();
  });

  it('renders low-coverage mock context honestly when no operational IDs resolve', async () => {
    mockedAskCopilot.mockResolvedValue({
      answer: 'Mock answer without resolved operational context.',
      citations: [],
      contextEnrichment: {
        status: 'NOT_PROVIDED',
        metadataStatus: 'NOT_PROVIDED',
        requestedLookups: 0,
        availableLookups: 0,
        metadata: {},
        limitation: 'Mock API mode did not resolve usable operational context for this request.'
      },
      detectedIntent: 'GENERAL_KNOWLEDGE',
      coverageScore: 0.15,
      missingContext: ['Missing shipmentId', 'Missing customerId', 'Missing incidentId', 'Missing replayRunId'],
      groundingReadiness: 'NOT_READY',
      fixtureMetadata: {
        fixtureBacked: false,
        productionData: false,
        sources: [],
        warning: 'No valid fixture-backed operational context was resolved for this mock request.'
      },
      contextWarnings: ['Mock operational context was not requested or did not resolve to known fixture IDs.'],
      contextBundleSummary: {
        domain: {
          status: 'NOT_REQUESTED',
          fixtureBacked: false,
          productionData: false,
          missingContext: ['Missing shipmentId'],
          warnings: ['No valid mock domain context was resolved.']
        }
      },
      operationalBriefAvailable: false,
      operationalBrief: {
        situationSummary: {
          title: 'Situation Summary',
          status: 'NOT_REQUESTED',
          summary: 'No operational IDs were requested, so only a generic mock answer is available.',
          evidence: []
        },
        missingContext: ['Missing shipmentId', 'Missing customerId', 'Missing incidentId', 'Missing replayRunId'],
        limitations: ['Operational brief is limited because required mock context was not resolved.']
      },
      operationalBriefEvidence: [],
      operationalBriefLimitations: ['Operational brief is limited because required mock context was not resolved.']
    });
    const user = userEvent.setup();

    renderWithQueryClient(<CopilotPage token="test-token" />);

    await user.type(screen.getByLabelText('Question'), 'What should I inspect?');
    await user.click(screen.getByRole('button', { name: 'Ask' }));

    expect(await screen.findByText('Ungrounded')).toBeInTheDocument();
    expect(screen.getByText('15%')).toBeInTheDocument();
    expect(screen.getAllByText('Not requested').length).toBeGreaterThan(0);
    expect(screen.getAllByText(/Missing shipmentId/).length).toBeGreaterThan(0);
    expect(screen.getAllByText(/No valid fixture-backed operational context was resolved/).length).toBeGreaterThan(0);
    expect(screen.getByText('No operational brief evidence references were returned.')).toBeInTheDocument();
  });

  it('retrieves fixture-backed V3 domain context when IDs are provided', async () => {
    mockedAskCopilot.mockResolvedValue({
      answer: 'Use the cold-chain response playbook.',
      citations: [
        {
          sourceId: 'ops-runbook',
          text: 'Cold-chain response playbook excerpt.',
          score: 0.9
        }
      ],
      ...operationalContext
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

    renderWithQueryClient(<CopilotPage token="test-token" />);

    await user.type(screen.getByLabelText('Question'), 'Why is this shipment critical?');
    await user.type(screen.getByLabelText('Shipment ID'), 'shp-pharma-001');
    await user.type(screen.getByLabelText('Customer ID'), 'cust-biscayne-pharma');
    await user.type(screen.getByLabelText('Incident ID'), 'inc-hurricane-pharma-001');
    await user.type(screen.getByLabelText('Replay Run ID'), 'replay-v3-hurricane-pharma-001');
    await user.click(screen.getByRole('button', { name: 'Ask' }));

    expect(await screen.findByText('Retrieved Domain Context')).toBeInTheDocument();
    expect(screen.getByText('Shipment context')).toBeInTheDocument();
    expect(screen.getByText('Customer impact')).toBeInTheDocument();
    expect(screen.getByText('Incident timeline')).toBeInTheDocument();
    expect(screen.getByText('Replay-linked incident context')).toBeInTheDocument();
    expect(screen.getAllByText('shp-pharma-001').length).toBeGreaterThan(0);
    expect(screen.getByText('HIGH')).toBeInTheDocument();
    expect(screen.getByText('CRITICAL')).toBeInTheDocument();
    expect(screen.getByText('DRY_RUN_ACCEPTED')).toBeInTheDocument();
    expect(screen.getAllByText('Fixture-backed').length).toBeGreaterThan(0);
    expect(screen.getAllByText('false').length).toBeGreaterThan(0);
    expect(screen.getAllByText('docs/fixtures/v3').length).toBeGreaterThan(0);
    expect(screen.getAllByText('V3 domain context is fixture-backed reference data only.').length).toBeGreaterThan(0);
  });

  it('keeps an answer ungrounded when retrieved V3 domain context has no sources', async () => {
    mockedAskCopilot.mockResolvedValue({
      answer: 'This answer has retrieved domain context but no citations.',
      citations: [],
      ...operationalContext
    });
    mockedFetchV3ShipmentContext.mockResolvedValue({
      metadata,
      data: {
        shipmentId: 'shp-pharma-001',
        customer: { customerId: 'cust-biscayne-pharma' },
        slaPolicy: { slaPolicyId: 'sla-pharma-critical' }
      }
    });
    const user = userEvent.setup();

    renderWithQueryClient(<CopilotPage token="test-token" />);

    await user.type(screen.getByLabelText('Question'), 'Why is this shipment critical?');
    await user.type(screen.getByLabelText('Shipment ID'), 'shp-pharma-001');
    await user.click(screen.getByRole('button', { name: 'Ask' }));

    expect(await screen.findByText('Retrieved Domain Context')).toBeInTheDocument();
    expect(screen.getByText('Ungrounded')).toBeInTheDocument();
    expect(
      screen.getByText(/No sources returned by knowledge-service. Treat this answer as unverified/)
    ).toBeInTheDocument();
    expect(screen.getAllByText('shp-pharma-001').length).toBeGreaterThan(0);
  });

  it('shows a clean 404 state for missing V3 domain context', async () => {
    mockedAskCopilot.mockResolvedValue({
      answer: 'Use the cited playbook.',
      citations: [{ sourceId: 'ops-runbook', text: 'Runbook excerpt.' }],
      ...operationalContext
    });
    mockedFetchV3ShipmentContext.mockRejectedValue(new ApiError('missing', 404));
    const user = userEvent.setup();

    renderWithQueryClient(<CopilotPage token="test-token" />);

    await user.type(screen.getByLabelText('Question'), 'What is the shipment context?');
    await user.type(screen.getByLabelText('Shipment ID'), 'missing-shipment');
    await user.click(screen.getByRole('button', { name: 'Ask' }));

    expect(
      await screen.findByText('Shipment context was not found in the V3 fixture-backed domain context.')
    ).toBeInTheDocument();
  });

  it('shows a clean unavailable state for V3 domain context', async () => {
    mockedAskCopilot.mockResolvedValue({
      answer: 'Use the cited playbook.',
      citations: [{ sourceId: 'ops-runbook', text: 'Runbook excerpt.' }],
      ...operationalContext
    });
    mockedFetchV3CustomerImpact.mockRejectedValue(new ApiError('unavailable', 503));
    const user = userEvent.setup();

    renderWithQueryClient(<CopilotPage token="test-token" />);

    await user.type(screen.getByLabelText('Question'), 'What is the customer impact?');
    await user.type(screen.getByLabelText('Customer ID'), 'cust-biscayne-pharma');
    await user.click(screen.getByRole('button', { name: 'Ask' }));

    expect(await screen.findByText('V3 domain context is unavailable.')).toBeInTheDocument();
  });
});
