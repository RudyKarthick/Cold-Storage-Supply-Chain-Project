import type {
  AgentDecisionPage,
  AgentStatusView,
  AnalyticsSummary,
  AlertView,
  ContainerDetailView,
  CopilotAnswer,
  CopilotAskRequest,
  FleetView,
  V3DigitalTwinLaneResponse,
  V3DigitalTwinReplaySnapshotResponse,
  V3DigitalTwinShipmentResponse,
  V3DigitalTwinTimelineResponse,
  V3PredictionInferResponse,
  V3RecommendationResponse,
  V3CustomerImpactResponse,
  V3IncidentTimelineResponse,
  V3ReplayLinkedIncidentContextResponse,
  V3ShipmentContextResponse
} from './types';

export const mockFleet: FleetView = {
  containers: [
    {
      containerId: 'mock-container-critical',
      riskLevel: 'CRITICAL',
      telemetryLost: false,
      latestAlertType: 'LOW_BATTERY',
      updatedAt: '2026-06-30T12:05:00Z',
      latitude: 25.7617,
      longitude: -80.1918
    },
    {
      containerId: 'mock-container-warning',
      riskLevel: 'WARNING',
      telemetryLost: false,
      latestAlertType: null,
      updatedAt: '2026-06-30T12:03:00Z',
      latitude: 29.7604,
      longitude: -95.3698
    },
    {
      containerId: 'mock-container-safe',
      riskLevel: 'SAFE',
      telemetryLost: false,
      latestAlertType: null,
      updatedAt: '2026-06-30T12:01:00Z',
      latitude: 34.0522,
      longitude: -118.2437
    }
  ]
};

export const mockAlerts: AlertView[] = [
  {
    alertId: 'mock-alert-1',
    sourceEventId: 'mock-event-1',
    containerId: 'mock-container-critical',
    severity: 'CRITICAL',
    lifecycle: 'OPEN',
    reason: 'Mock temperature excursion requires operator review.',
    createdAt: '2026-06-30T12:06:00Z'
  }
];

export let mockKillSwitchEnabled = false;
const mockPendingApprovals = [
  {
    decisionId: 'mock-decision-approval-1',
    containerId: 'mock-container-critical',
    proposedAction: 'WARN_OPERATOR',
    reason: 'Mock guardrail requires human approval.',
    requestedAt: '2026-06-30T12:07:00Z'
  }
];

interface MockRecoveryState {
  containerId: string;
  startedTick: number;
  approvalDecisionId: string;
}

let mockRecoveryState: MockRecoveryState | null = null;
let mockResolvedAlertCount = 0;

export function mockAgentStatus(): AgentStatusView {
  return {
    killSwitchEnabled: mockKillSwitchEnabled,
    pendingApprovals: mockPendingApprovals.map((approval) => ({ ...approval }))
  };
}

export const mockAgentDecisions: AgentDecisionPage = {
  items: [
    {
      decisionId: 'mock-decision-1',
      containerId: 'mock-container-critical',
      shipmentId: 'shp-pharma-001',
      customerId: 'cust-biscayne-pharma',
      incidentId: 'inc-hurricane-pharma-001',
      replayRunId: 'replay-v3-hurricane-pharma-001',
      outcome: 'PROPOSED',
      source: 'DETERMINISTIC_RULES',
      confidence: 0.82,
      reason: 'Mock temperature excursion crossed the warning threshold.',
      actionType: 'WARN_OPERATOR',
      humanApprovalRequired: true,
      proposedAction: { type: 'WARN_OPERATOR' },
      guardrails: { allowed: false, reason: 'Human approval required in mock data.' },
      decidedAt: '2026-06-30T12:08:00Z'
    },
    {
      decisionId: 'mock-decision-2',
      containerId: 'mock-container-warning',
      outcome: 'WATCH',
      source: 'DETERMINISTIC_RULES',
      confidence: 0.68,
      reason: 'Mock RUL uncertainty widened the watch band.',
      actionType: 'WATCH',
      humanApprovalRequired: false,
      proposedAction: { type: 'WATCH' },
      guardrails: { allowed: true },
      decidedAt: '2026-06-30T12:04:00Z'
    }
  ],
  page: 0,
  size: 25,
  totalItems: 2,
  totalPages: 1
};

export const mockAnalyticsSummary: AnalyticsSummary = {
  totalDecisions: 2,
  decisionsByOutcome: {
    PROPOSED: 1,
    WATCH: 1
  },
  decisionsBySource: {
    DETERMINISTIC_RULES: 2
  },
  humanApprovalRequiredCount: 1,
  rulModelHealth: {
    model_loading_enabled: false,
    deterministic_fallback: { active: true }
  },
  ontologyEnrichment: {
    decisionsByCustomerPriority: {
      CRITICAL: 1
    },
    decisionsBySlaPolicy: {
      'sla-mock-cold-chain': 1
    },
    decisionsByTransportLane: {
      'lane-mock-south': 1
    },
    decisionsByFacility: {},
    decisionsByWarehouse: {},
    status: 'PARTIAL_AVAILABLE_DATA',
    limitation: 'Mock analytics includes representative ontology linkage for local UI testing.'
  },
  decisionAggregationScope: 'mock_local_dev_dataset',
  v3DomainContextLinkage: {
    shipmentId: 'shp-pharma-001',
    customerId: 'cust-biscayne-pharma',
    incidentId: 'inc-hurricane-pharma-001',
    replayRunId: 'replay-v3-hurricane-pharma-001'
  },
  advisoryMetrics: {
    advisoryOnly: true,
    recommendationFrequency: 1,
    recommendationCategories: {
      NOTIFY_OPERATOR: 1,
      MONITOR_ONLY: 1
    },
    policyUsage: {
      'business policy customer-priority-urgency': 1,
      'business policy sla-urgency': 2,
      'business policy pharma-hitl-required': 1
    },
    hitlFrequency: 1,
    guardrailBlocks: 0,
    confidenceDistribution: {
      HIGH: 1,
      MEDIUM: 1,
      LOW: 0
    },
    warning: 'Advisory recommendation analytics are local mock/reference metrics only.'
  }
};

const v3Metadata = {
  fixtureBacked: true,
  source: 'docs/fixtures/v3',
  productionData: false,
  warning: 'V3 domain context is fixture-backed reference data only.'
};

const v3DigitalTwinMetadata = {
  fixtureBacked: true,
  source: 'docs/fixtures/v3/digital-twin',
  productionData: false,
  warning: 'V3 digital twin context is fixture-backed reference data only.'
};

export const mockV3ShipmentContext: V3ShipmentContextResponse = {
  metadata: v3Metadata,
  data: {
    shipmentId: 'shp-pharma-001',
    shipment: {
      shipmentId: 'shp-pharma-001',
      status: 'IN_TRANSIT',
      shipmentValueUsd: 1250000
    },
    customer: {
      customerId: 'cust-biscayne-pharma',
      name: 'Biscayne Clinical Supply',
      priority: 'HIGH'
    },
    slaPolicy: {
      slaPolicyId: 'sla-pharma-critical',
      responseTimeMinutes: 15
    },
    commodities: [
      {
        commodityId: 'cmd-pharma-vaccine',
        name: 'Temperature-Controlled Vaccine Kits',
        sensitivityClass: 'VERY_HIGH'
      }
    ],
    lane: {
      laneId: 'lane-mia-air-doral-pharma',
      name: 'MIA Air Cargo to Doral Pharma Warehouse'
    },
    carrier: {
      carrierId: 'car-everglades-coldline',
      name: 'Everglades ColdLine Transport'
    },
    originFacility: {
      facilityId: 'fac-mia-air-cargo',
      name: 'MIA Cold Air Cargo Transfer'
    },
    destinationFacility: {
      facilityId: 'fac-doral-warehouse',
      name: 'Doral Temperature-Controlled Warehouse'
    },
    containerIds: ['container-v3-pharma-001'],
    deviceIds: ['device-v3-pharma-001'],
    incidents: [{ incidentId: 'inc-hurricane-pharma-001', severity: 'CRITICAL' }],
    replayRuns: [{ replayRunId: 'replay-v3-hurricane-pharma-001' }],
    unresolvedReferences: []
  }
};

export const mockV3CustomerImpact: V3CustomerImpactResponse = {
  metadata: v3Metadata,
  data: {
    customerId: 'cust-biscayne-pharma',
    customer: {
      customerId: 'cust-biscayne-pharma',
      name: 'Biscayne Clinical Supply',
      priority: 'HIGH'
    },
    defaultSlaPolicy: {
      slaPolicyId: 'sla-pharma-critical'
    },
    shipments: [{ shipmentId: 'shp-pharma-001' }],
    openIncidents: [{ incidentId: 'inc-hurricane-pharma-001', severity: 'CRITICAL' }],
    affectedLanes: [{ laneId: 'lane-mia-air-doral-pharma' }],
    affectedFacilities: [{ facilityId: 'fac-mia-air-cargo' }],
    affectedCarriers: [{ carrierId: 'car-everglades-coldline' }],
    impactSummary: {
      shipmentCount: 1,
      openIncidentCount: 1,
      criticalIncidentCount: 1
    },
    unresolvedReferences: []
  }
};

export const mockV3IncidentTimeline: V3IncidentTimelineResponse = {
  metadata: v3Metadata,
  data: {
    incidentId: 'inc-hurricane-pharma-001',
    incident: {
      incidentId: 'inc-hurricane-pharma-001',
      title: 'Severe weather pharma lane temperature excursion',
      severity: 'CRITICAL'
    },
    shipment: {
      shipmentId: 'shp-pharma-001'
    },
    timeline: [
      {
        sequence: 1,
        type: 'INCIDENT_OPENED',
        entityId: 'inc-hurricane-pharma-001',
        timestamp: '2026-07-15T13:22:00Z',
        summary: 'Severe weather pharma lane temperature excursion'
      },
      {
        sequence: 2,
        type: 'DECISION_REFERENCE',
        entityId: 'decision-v3-pharma-001',
        summary: 'decisionRefs -> decision-v3-pharma-001'
      },
      {
        sequence: 3,
        type: 'REPLAY_RUN_REFERENCE',
        entityId: 'replay-v3-hurricane-pharma-001',
        summary: 'replayRunRefs -> replay-v3-hurricane-pharma-001'
      }
    ],
    replayRuns: [{ replayRunId: 'replay-v3-hurricane-pharma-001' }],
    unresolvedReferences: []
  }
};

export const mockV3ReplayLinkedIncidentContext: V3ReplayLinkedIncidentContextResponse = {
  metadata: v3Metadata,
  data: {
    replayRunId: 'replay-v3-hurricane-pharma-001',
    replayRun: {
      replayRunId: 'replay-v3-hurricane-pharma-001',
      result: 'DRY_RUN_ACCEPTED'
    },
    incident: {
      incidentId: 'inc-hurricane-pharma-001'
    },
    shipmentContext: mockV3ShipmentContext.data,
    fixtureOnly: true,
    unresolvedReferences: []
  }
};

const mockTwinTimeline = [
  {
    eventId: 'twin-event-pharma-001',
    sequence: 1,
    timestamp: '2026-07-15T13:18:00Z',
    eventType: 'TELEMETRY_OBSERVED',
    entityType: 'CONTAINER',
    entityId: 'container-v3-pharma-001',
    summary: 'Temperature rose above the allowed pharma range.',
    source: 'fixture'
  },
  {
    eventId: 'twin-event-pharma-004',
    sequence: 4,
    timestamp: '2026-07-15T13:24:00Z',
    eventType: 'ADVISORY_RECOMMENDATION',
    entityType: 'RECOMMENDATION',
    entityId: 'twin-rec-pharma-facility-handoff',
    summary: 'Advisory recommendation suggests facility cold-storage handoff.',
    source: 'fixture'
  },
  {
    eventId: 'twin-event-pharma-005',
    sequence: 5,
    timestamp: '2026-07-15T13:48:00Z',
    eventType: 'SIMULATED_RECOVERY',
    entityType: 'CONTAINER',
    entityId: 'container-v3-pharma-001',
    summary: 'Future-state simulation shows recovery after facility intervention.',
    source: 'fixture'
  }
];

export const mockV3DigitalTwinShipment: V3DigitalTwinShipmentResponse = {
  metadata: v3DigitalTwinMetadata,
  data: {
    shipmentId: 'shp-pharma-001',
    shipmentTwins: [
      {
        twinId: 'twin-current-shp-pharma-001',
        twinType: 'CURRENT_STATE',
        currentStatus: 'AT_RISK',
        currentRiskState: 'CRITICAL',
        slaExposure: 'HIGH'
      },
      {
        twinId: 'twin-future-shp-pharma-001',
        twinType: 'FUTURE_STATE',
        currentStatus: 'SIMULATED_RECOVERY',
        currentRiskState: 'WARNING',
        slaExposure: 'MEDIUM'
      }
    ],
    containerTwins: [
      {
        twinId: 'twin-container-pharma-current',
        containerId: 'container-v3-pharma-001',
        riskState: 'CRITICAL',
        temperatureState: { currentC: 9.4, setpointMinC: 2, setpointMaxC: 8, trend: 'RISING' },
        humidityState: { currentPercent: 91, trend: 'RISING' },
        telemetryContinuity: { packetFrequencySeconds: 60, missingIntervalCount: 0, duplicateCount: 0 }
      }
    ],
    laneTwins: [
      {
        twinId: 'twin-lane-mia-doral-hurricane',
        laneId: 'lane-mia-air-doral-pharma',
        routeScenario: 'HURRICANE_DISRUPTION',
        disruptionStatus: 'SEVERE_WEATHER'
      }
    ],
    facilityTwins: [
      {
        twinId: 'twin-facility-mia-air-cargo-current',
        facilityId: 'fac-mia-air-cargo',
        coldStorageCapability: 'AVAILABLE',
        operatingStatus: 'WEATHER_DELAYED'
      }
    ],
    timeline: mockTwinTimeline,
    predictedStates: [
      {
        predictionId: 'twin-pred-pharma-temp-001',
        predictionType: 'temperature_excursion_probability',
        predictionScore: 0.86,
        confidence: 0.74,
        productionData: false,
        trainingData: 'synthetic',
        explanationSummary: 'Severe weather delay and high commodity sensitivity increase excursion probability.'
      }
    ],
    advisoryRecommendations: [
      {
        recommendationId: 'twin-rec-pharma-facility-handoff',
        actionType: 'FACILITY_COLD_STORAGE_HANDOFF',
        actionLabel: 'Request cold-storage handoff at Doral warehouse',
        rank: 1,
        confidence: 0.82,
        advisoryOnly: true,
        executable: false,
        explanation: 'Advisory-only recommendation for operator review; does not execute facility action.'
      }
    ],
    replaySnapshots: [
      {
        replaySnapshotId: 'twin-replay-snapshot-pharma-001',
        replayStatus: 'DRY_RUN_ACCEPTED',
        historyMutated: false,
        payloadSchemaChanged: false
      }
    ],
    fixtureOnly: true
  }
};

export const mockV3DigitalTwinTimeline: V3DigitalTwinTimelineResponse = {
  metadata: v3DigitalTwinMetadata,
  data: {
    shipmentId: 'shp-pharma-001',
    timeline: mockTwinTimeline,
    eventCount: mockTwinTimeline.length,
    historyMutated: false,
    fixtureOnly: true
  }
};

export const mockV3DigitalTwinLane: V3DigitalTwinLaneResponse = {
  metadata: v3DigitalTwinMetadata,
  data: {
    laneId: 'lane-mia-air-doral-pharma',
    laneTwins: [
      {
        twinId: 'twin-lane-mia-doral-hurricane',
        routeScenario: 'HURRICANE_DISRUPTION',
        disruptionStatus: 'SEVERE_WEATHER',
        plannedTransitTimeMinutes: 35
      }
    ],
    routeSegments: [
      {
        segmentId: 'seg-mia-doral-001',
        sequence: 1,
        disruption: 'SEVERE_WEATHER',
        riskContribution: 'MEDIUM'
      },
      {
        segmentId: 'seg-mia-doral-002',
        sequence: 2,
        disruption: 'WIND_AND_RAIN',
        riskContribution: 'HIGH'
      }
    ],
    shipmentTwins: [{ twinId: 'twin-current-shp-pharma-001', shipmentId: 'shp-pharma-001' }],
    fixtureOnly: true
  }
};

export const mockV3DigitalTwinReplaySnapshot: V3DigitalTwinReplaySnapshotResponse = {
  metadata: v3DigitalTwinMetadata,
  data: {
    replaySnapshotId: 'twin-replay-snapshot-pharma-001',
    shipmentId: 'shp-pharma-001',
    replaySnapshot: {
      replaySnapshotId: 'twin-replay-snapshot-pharma-001',
      replayStatus: 'DRY_RUN_ACCEPTED',
      historicalDecision: 'WARN_OPERATOR',
      currentAdvisoryRecommendation: 'FACILITY_COLD_STORAGE_HANDOFF',
      comparisonSummary:
        'Historical decision warned the operator; advisory twin recommends reviewing Doral cold-storage handoff.'
    },
    timeline: mockTwinTimeline,
    historyMutated: false,
    payloadSchemaChanged: false,
    advisoryOnly: true,
    fixtureOnly: true
  }
};

export const mockV3PredictionInferResponse: V3PredictionInferResponse = {
  active: true,
  enabled: true,
  predictionTargets: {
    temperature_excursion_probability: {
      predictionScore: 0.5,
      confidence: 0.6,
      timeHorizonHours: 24,
      recommendedAction: 'review_with_operator',
      explanationSummary:
        'Baseline synthetic reference inference uses the observed positive-label rate from Phase 3E fixtures.',
      supportingEvidence: {
        trainingRowCount: 6,
        positiveCount: 3,
        negativeCount: 3,
        baselineProbability: 0.5,
        featureCountReceived: 3
      },
      explanation: {
        summary:
          'temperature_excursion_probability is 0.500 over 24 hours using a deterministic synthetic baseline observed-rate rule.',
        topSignals: [
          {
            feature: 'temperature_rolling_mean_c',
            value: 5.5,
            interpretation: 'Thermal feature included as evidence for temperature or spoilage review.'
          },
          {
            feature: 'temperature_deviation_from_setpoint_c',
            value: 3.5,
            interpretation: 'Thermal feature included as evidence for temperature or spoilage review.'
          }
        ],
        confidenceReason:
          'Confidence 0.600 is derived from baseline certainty around score 0.500 and synthetic support of 3/6 positive labels.',
        businessInterpretation:
          'Operators should review whether thermal conditions are trending toward commodity limits within the requested horizon.',
        limitations: [
          'Synthetic baseline reference only; not production ML and not SHAP/model attribution.',
          'Score is the artifact-level observed synthetic label rate, not a learned feature-dependent estimate.'
        ],
        recommendedOperatorReview:
          'Review the prediction with current telemetry, domain context, alerts, and operator judgment. Do not treat this synthetic baseline as an autonomous decision.',
        evidenceFieldsUsed: {
          temperature_rolling_mean_c: 5.5,
          temperature_deviation_from_setpoint_c: 3.5
        }
      }
    },
    telemetry_loss_probability: {
      predictionScore: 0.33,
      confidence: 0.55,
      timeHorizonHours: 24,
      recommendedAction: 'review_with_operator',
      explanationSummary:
        'Baseline synthetic reference inference uses the observed positive-label rate from Phase 3E fixtures.',
      supportingEvidence: {
        trainingRowCount: 6,
        positiveCount: 2,
        negativeCount: 4,
        baselineProbability: 0.33,
        featureCountReceived: 3
      },
      explanation: {
        summary:
          'telemetry_loss_probability is 0.330 over 24 hours using a deterministic synthetic baseline observed-rate rule.',
        topSignals: [
          {
            feature: 'telemetry_missing_interval_count',
            value: 1,
            interpretation: 'Telemetry continuity feature included as evidence for communication reliability review.'
          }
        ],
        confidenceReason:
          'Confidence 0.550 is derived from baseline certainty around score 0.330 and synthetic support of 2/6 positive labels.',
        businessInterpretation:
          'Operators should review connectivity, duplicate packets, missing intervals, and battery trend before trusting near-term telemetry continuity.',
        limitations: [
          'Synthetic baseline reference only; not production ML and not SHAP/model attribution.'
        ],
        recommendedOperatorReview:
          'Review the prediction with current telemetry, domain context, alerts, and operator judgment. Do not treat this synthetic baseline as an autonomous decision.',
        evidenceFieldsUsed: {
          telemetry_missing_interval_count: 1
        }
      }
    }
  },
  metadata: {
    artifactSchemaVersion: 'v3-prediction-baseline-artifact-1',
    artifactVersion: 'mock-baseline',
    fixtureBacked: true,
    productionData: false,
    modelType: 'baseline',
    trainingData: 'synthetic',
    runtimeServing: true
  },
  fixtureBacked: true,
  productionData: false,
  runtimeServing: true,
  warning: 'Baseline synthetic reference inference only. Not production ML and not wired into decisions.',
  fallback: {
    active: false,
    reason: null
  }
};

export const mockV3RecommendationResponse: V3RecommendationResponse = {
  advisoryOnly: true,
  executable: false,
  warning: 'V3 recommendations are advisory only and do not trigger live actions.',
  contextId: 'ctx-mock-recommendation',
  containerId: 'mock-container-critical',
  hitlRequired: true,
  guardrailStatus: 'ALLOWED',
  metadata: {
    runtimeDecisionBehaviorChanged: false,
    actionsExecuted: false,
    decisionMutation: false,
    llmUsed: false,
    auditSeparationPreserved: true,
    auditRecordType: 'ADVISORY_RECOMMENDATION_METADATA_ONLY'
  },
  recommendations: [
    {
      optionId: 'notify-operator',
      actionType: 'NOTIFY_OPERATOR',
      actionLabel: 'Notify operator',
      expectedBenefit: 'Improve operator visibility for a high-priority shipment.',
      riskReductionRationale: 'Operator review can reduce unresolved SLA and thermal-risk exposure.',
      operationalCostCategory: 'LOW',
      feasibilityStatus: 'FEASIBLE',
      guardrailStatus: 'ALLOWED',
      requiresHumanApproval: true,
      advisoryOnly: true,
      executable: false,
      explanation:
        'Advisory ranking only; no action will be executed. Business policies influenced this advisory rank. HITL is required by context or policy before any future action path.',
      ranking: {
        score: 96,
        rank: 1,
        confidence: 0.82,
        rankingFactors: [
          'critical risk state',
          'business policy customer-priority-urgency',
          'business policy sla-urgency',
          'business policy pharma-hitl-required'
        ],
        limitations: []
      },
      policyFactors: [
        'business policy customer-priority-urgency',
        'business policy sla-urgency',
        'business policy pharma-hitl-required'
      ],
      policies: [
        {
          policyId: 'pharma-hitl-required',
          policyType: 'PHARMA_HITL',
          ruleSummary: 'Pharmaceutical shipment context requires human-in-the-loop review.'
        }
      ],
      limitations: [],
      costImpactEstimate: {
        operationalCost: 'LOW',
        businessImpact: 'HIGH',
        factors: ['high business impact from critical risk, priority, or SLA exposure']
      }
    },
    {
      optionId: 'continue-monitoring',
      actionType: 'MONITOR_ONLY',
      actionLabel: 'Continue monitoring',
      expectedBenefit: 'Avoid unnecessary disruption.',
      riskReductionRationale: 'Monitoring preserves visibility but does not reduce immediate critical exposure.',
      operationalCostCategory: 'LOW',
      feasibilityStatus: 'FEASIBLE',
      guardrailStatus: 'ALLOWED',
      requiresHumanApproval: false,
      advisoryOnly: true,
      executable: false,
      explanation: 'Advisory ranking only; no action will be executed. Option ranks lower because HITL is required.',
      ranking: {
        score: 64,
        rank: 2,
        confidence: 0.68,
        rankingFactors: ['critical risk state', 'low operational cost'],
        limitations: ['option does not surface required human approval']
      },
      policyFactors: ['business policy sla-urgency'],
      limitations: ['option does not surface required human approval'],
      costImpactEstimate: {
        operationalCost: 'LOW',
        businessImpact: 'HIGH',
        factors: ['high business impact from critical risk, priority, or SLA exposure']
      }
    }
  ]
};

mockAgentDecisions.items[0].advisoryRecommendation = mockV3RecommendationResponse;

export interface MockLiveSnapshot {
  tick: number;
  escalatedContainerId: string;
  riskLevel: 'SAFE' | 'WARNING' | 'CRITICAL';
  alertCount: number;
  decisionCount: number;
  totalDecisions: number;
}

let mockLiveTick = 0;
const mockRecoveredContainers = new Set<string>();

function liveTimestamp(): string {
  return new Date(Date.UTC(2026, 5, 30, 12, 10 + mockLiveTick, 0)).toISOString();
}

function updateDecisionAnalytics(): void {
  mockAnalyticsSummary.totalDecisions = mockAgentDecisions.items.length;
  mockAnalyticsSummary.decisionsByOutcome = mockAgentDecisions.items.reduce<Record<string, number>>((counts, decision) => {
    counts[decision.outcome] = (counts[decision.outcome] ?? 0) + 1;
    return counts;
  }, {});
  mockAnalyticsSummary.decisionsBySource = mockAgentDecisions.items.reduce<Record<string, number>>((counts, decision) => {
    const source = decision.source ?? 'UNKNOWN';
    counts[source] = (counts[source] ?? 0) + 1;
    return counts;
  }, {});
  mockAnalyticsSummary.humanApprovalRequiredCount = mockAgentDecisions.items.filter((decision) => decision.humanApprovalRequired).length;
  (mockAnalyticsSummary as AnalyticsSummary & { resolvedAlertCount?: number }).resolvedAlertCount = mockResolvedAlertCount;
  const advisoryResponses = mockAgentDecisions.items
    .map((decision) => decision.advisoryRecommendation)
    .filter((response): response is V3RecommendationResponse => Boolean(response));
  const recommendations = advisoryResponses.flatMap((response) => response.recommendations);
  mockAnalyticsSummary.advisoryMetrics = {
    advisoryOnly: true,
    recommendationFrequency: advisoryResponses.length,
    recommendationCategories: recommendations.reduce<Record<string, number>>((counts, recommendation) => {
      counts[recommendation.actionType] = (counts[recommendation.actionType] ?? 0) + 1;
      return counts;
    }, {}),
    policyUsage: recommendations.flatMap((recommendation) => recommendation.policyFactors).reduce<Record<string, number>>((counts, policy) => {
      counts[policy] = (counts[policy] ?? 0) + 1;
      return counts;
    }, {}),
    hitlFrequency: recommendations.filter((recommendation) => recommendation.requiresHumanApproval).length,
    guardrailBlocks: recommendations.filter((recommendation) => recommendation.guardrailStatus === 'BLOCKED').length,
    confidenceDistribution: recommendations.reduce<Record<string, number>>((counts, recommendation) => {
      const confidence = recommendation.ranking.confidence;
      const bucket = confidence >= 0.75 ? 'HIGH' : confidence >= 0.45 ? 'MEDIUM' : 'LOW';
      counts[bucket] = (counts[bucket] ?? 0) + 1;
      return counts;
    }, { HIGH: 0, MEDIUM: 0, LOW: 0 }),
    warning: 'Advisory recommendation analytics are local mock/reference metrics only.'
  };
}

function upsertLiveCriticalAlert(containerId: string, timestamp: string): void {
  const alert = mockAlerts.find((entry) => entry.alertId === 'mock-live-alert-safe-escalation');
  const nextAlert = {
    alertId: 'mock-live-alert-safe-escalation',
    sourceEventId: `mock-live-event-${mockLiveTick}`,
    containerId,
    severity: 'CRITICAL' as const,
    lifecycle: 'OPEN',
    reason: 'Live mock temperature excursion reached critical risk.',
    createdAt: timestamp
  };
  if (alert) {
    Object.assign(alert, nextAlert);
  } else {
    mockAlerts.push(nextAlert);
  }
}

function ensureLivePendingApproval(decisionId: string, containerId: string, timestamp: string): void {
  if (mockPendingApprovals.some((approval) => approval.decisionId === decisionId)) {
    return;
  }
  mockPendingApprovals.unshift({
    decisionId,
    containerId,
    proposedAction: 'WARN_OPERATOR',
    reason: 'Live mock simulation requires operator approval before corrective action.',
    requestedAt: timestamp
  });
}

function appendLiveCriticalDecision(containerId: string, timestamp: string): void {
  const decisionId = mockKillSwitchEnabled ? 'mock-live-decision-kill-switch-blocked' : 'mock-live-decision-safe-escalation';
  if (mockAgentDecisions.items.some((decision) => decision.decisionId === decisionId)) {
    return;
  }
  mockAgentDecisions.items.unshift({
    decisionId,
    containerId,
    outcome: mockKillSwitchEnabled ? 'BLOCKED' : 'PROPOSED',
    source: 'LIVE_MOCK_SIMULATION',
    confidence: mockKillSwitchEnabled ? 1.0 : 0.74,
    reason: mockKillSwitchEnabled
      ? 'Live mock simulation reached critical risk, but the local kill switch is enabled.'
      : 'Live mock simulation escalated the container to critical.',
    actionType: mockKillSwitchEnabled ? null : 'WARN_OPERATOR',
    humanApprovalRequired: !mockKillSwitchEnabled,
    proposedAction: mockKillSwitchEnabled ? null : { type: 'WARN_OPERATOR' },
    guardrails: {
      allowed: false,
      reason: mockKillSwitchEnabled
        ? 'Mock kill switch halted local autonomous action.'
        : 'Mock live simulation requires local operator approval.'
    },
    decidedAt: timestamp
  });
  if (!mockKillSwitchEnabled) {
    ensureLivePendingApproval(decisionId, containerId, timestamp);
  }
  mockAgentDecisions.totalItems = mockAgentDecisions.items.length;
  mockAgentDecisions.totalPages = Math.max(1, Math.ceil(mockAgentDecisions.items.length / mockAgentDecisions.size));
  updateDecisionAnalytics();
}

function upsertExecutionDecision(decisionId: string, containerId: string, timestamp: string): void {
  const executionId = `mock-execution-${decisionId}`;
  const existing = mockAgentDecisions.items.find((decision) => decision.decisionId === executionId);
  const executionDecision = {
    decisionId: executionId,
    containerId,
    outcome: 'APPROVED_EXECUTED',
    source: 'LIVE_MOCK_SIMULATION',
    confidence: 0.91,
    reason: 'Operator approval triggered mock corrective action and recovery.',
    actionType: 'MOCK_CORRECTIVE_ACTION',
    humanApprovalRequired: false,
    proposedAction: { type: 'MOCK_CORRECTIVE_ACTION', approvedDecisionId: decisionId },
    guardrails: {
      allowed: true,
      reason: 'Frontend-only mock execution after local operator approval.'
    },
    decidedAt: timestamp
  };
  if (existing) {
    Object.assign(existing, executionDecision);
  } else {
    mockAgentDecisions.items.unshift(executionDecision);
  }
  mockAgentDecisions.totalItems = mockAgentDecisions.items.length;
  mockAgentDecisions.totalPages = Math.max(1, Math.ceil(mockAgentDecisions.items.length / mockAgentDecisions.size));
  updateDecisionAnalytics();
}

function resolveAlertsForContainer(containerId: string, timestamp: string): void {
  for (const alert of mockAlerts) {
    if (alert.containerId === containerId && alert.lifecycle === 'OPEN') {
      alert.lifecycle = 'RESOLVED';
      alert.reason = `${alert.reason} Mock corrective action completed at ${timestamp}.`;
      mockResolvedAlertCount += 1;
    }
  }
}

function applyRecovery(timestamp: string): void {
  if (!mockRecoveryState) {
    return;
  }
  const container = mockFleet.containers.find((entry) => entry.containerId === mockRecoveryState?.containerId);
  if (!container) {
    mockRecoveryState = null;
    return;
  }

  const elapsed = mockLiveTick - mockRecoveryState.startedTick;
  container.updatedAt = timestamp;
  container.telemetryLost = false;
  container.temperature = Number(Math.max(2.4, (container.temperature ?? 9.5) - 1.9).toFixed(2));
  container.relativeHumidity = Number(Math.max(84.5, (container.relativeHumidity ?? 92) - 1.4).toFixed(2));

  if (elapsed >= 3) {
    container.riskLevel = 'SAFE';
    container.latestAlertType = null;
    container.temperature = 2.6;
    container.relativeHumidity = 85.2;
    resolveAlertsForContainer(container.containerId, timestamp);
    mockRecoveredContainers.add(container.containerId);
    mockRecoveryState = null;
  } else if (elapsed >= 1) {
    container.riskLevel = 'WARNING';
  } else {
    container.riskLevel = 'CRITICAL';
  }
  updateDecisionAnalytics();
}

export function advanceMockLiveSimulation(): MockLiveSnapshot {
  mockLiveTick += 1;
  const timestamp = liveTimestamp();
  for (const [index, container] of mockFleet.containers.entries()) {
    container.latitude = Number(((container.latitude ?? 25) + 0.0025 + index * 0.0003).toFixed(6));
    container.longitude = Number(((container.longitude ?? -80) + 0.0018 + index * 0.0002).toFixed(6));
    container.temperature = Number(((container.temperature ?? 2) + 0.15 + index * 0.08).toFixed(2));
    container.relativeHumidity = Number(((container.relativeHumidity ?? 84) + 0.1 + index * 0.05).toFixed(2));
    container.updatedAt = timestamp;
  }

  const escalatingContainer = mockFleet.containers.find((container) => container.containerId === 'mock-container-safe') ?? mockFleet.containers[0];
  if (mockRecoveredContainers.has(escalatingContainer.containerId)) {
    escalatingContainer.riskLevel = 'SAFE';
    escalatingContainer.latestAlertType = null;
  } else if (
    mockRecoveryState?.containerId !== escalatingContainer.containerId
    && mockLiveTick >= 4
  ) {
    escalatingContainer.riskLevel = 'CRITICAL';
    escalatingContainer.latestAlertType = 'LOW_BATTERY';
    escalatingContainer.temperature = Number((9.0 + mockLiveTick * 0.2).toFixed(2));
    escalatingContainer.relativeHumidity = Number((91.0 + mockLiveTick * 0.25).toFixed(2));
    upsertLiveCriticalAlert(escalatingContainer.containerId, timestamp);
    appendLiveCriticalDecision(escalatingContainer.containerId, timestamp);
  } else if (mockLiveTick >= 2) {
    escalatingContainer.riskLevel = 'WARNING';
    escalatingContainer.latestAlertType = null;
    escalatingContainer.temperature = Number((5.2 + mockLiveTick * 0.45).toFixed(2));
    escalatingContainer.relativeHumidity = Number((87.0 + mockLiveTick * 0.2).toFixed(2));
  } else {
    escalatingContainer.riskLevel = 'SAFE';
    escalatingContainer.latestAlertType = null;
  }

  applyRecovery(timestamp);

  return {
    tick: mockLiveTick,
    escalatedContainerId: escalatingContainer.containerId,
    riskLevel: escalatingContainer.riskLevel,
    alertCount: mockAlerts.length,
    decisionCount: mockAgentDecisions.items.length,
    totalDecisions: mockAnalyticsSummary.totalDecisions
  };
}

export function mockContainerDetail(containerId: string): ContainerDetailView {
  const fleetState = mockFleet.containers.find((container) => container.containerId === containerId) ?? mockFleet.containers[0];
  const telemetryRationale = fleetState.temperature == null && fleetState.relativeHumidity == null
    ? 'Mock local detail for frontend testing.'
    : `Mock local detail for frontend testing. Temperature ${fleetState.temperature ?? 'n/a'}C, humidity ${fleetState.relativeHumidity ?? 'n/a'}%.`;
  return {
    containerId,
    fleetState: {
      containerId,
      riskLevel: fleetState.riskLevel,
      lastPredictionId: 'mock-prediction-1',
      riskUpdatedAt: fleetState.updatedAt,
      telemetryLost: fleetState.telemetryLost,
      latestAlertType: fleetState.latestAlertType,
      latestAlertAt: fleetState.updatedAt
    },
    ontology: {
      commodity: 'Mock pharma pallet',
      thermalProfile: '2-8C'
    },
    risk: {
      level: fleetState.riskLevel,
      rationale: telemetryRationale
    },
    openAlerts: mockAlerts.filter((alert) => alert.containerId === containerId),
    auditLineage: {
      replayRunId: 'mock-local-dev'
    },
    agentStatus: mockAgentStatus()
  };
}

export function setMockKillSwitch(enabled: boolean): void {
  mockKillSwitchEnabled = enabled;
}

export function acknowledgeMockAlert(alertId: string): AlertView {
  const index = mockAlerts.findIndex((alert) => alert.alertId === alertId);
  if (index === -1) {
    return {
      alertId,
      sourceEventId: 'mock-event-unknown',
      containerId: 'mock-container-unknown',
      severity: 'SAFE',
      lifecycle: 'ACKNOWLEDGED',
      reason: 'Mock alert was already acknowledged.',
      createdAt: '2026-06-30T12:06:00Z'
    };
  }
  const [alert] = mockAlerts.splice(index, 1);
  return { ...alert, lifecycle: 'ACKNOWLEDGED' };
}

export function snoozeMockAlert(alertId: string): AlertView {
  const alert = mockAlerts.find((entry) => entry.alertId === alertId);
  if (!alert) {
    return {
      alertId,
      sourceEventId: 'mock-event-unknown',
      containerId: 'mock-container-unknown',
      severity: 'SAFE',
      lifecycle: 'SNOOZED',
      reason: 'Mock alert was already snoozed.',
      createdAt: '2026-06-30T12:06:00Z'
    };
  }
  alert.lifecycle = 'SNOOZED';
  return { ...alert };
}

export function approveMockDecision(decisionId: string): { decisionId: string; status: string } {
  const index = mockPendingApprovals.findIndex((approval) => approval.decisionId === decisionId);
  const approval = index === -1 ? null : mockPendingApprovals[index];
  if (index !== -1) {
    mockPendingApprovals.splice(index, 1);
  }
  if (approval) {
    const timestamp = liveTimestamp();
    mockRecoveryState = {
      containerId: approval.containerId,
      startedTick: mockLiveTick,
      approvalDecisionId: decisionId
    };
    upsertExecutionDecision(decisionId, approval.containerId, timestamp);
  }
  return { decisionId, status: 'APPROVED_EXECUTED' };
}

export function rejectMockDecision(decisionId: string): { decisionId: string; status: string } {
  const index = mockPendingApprovals.findIndex((approval) => approval.decisionId === decisionId);
  if (index !== -1) {
    mockPendingApprovals.splice(index, 1);
  }
  return { decisionId, status: 'REJECTED' };
}

const mockCopilotValidIds = {
  shipmentId: 'shp-pharma-001',
  customerId: 'cust-biscayne-pharma',
  incidentId: 'inc-hurricane-pharma-001',
  replayRunId: 'replay-v3-hurricane-pharma-001'
};

function supplied(value: string | undefined): boolean {
  return Boolean(value && value.trim().length > 0);
}

function resolved(value: string | undefined, expected: string): boolean {
  return supplied(value) && value === expected;
}

function missingCopilotContext(request: CopilotAskRequest): string[] {
  const missing: string[] = [];
  for (const [field, expected] of Object.entries(mockCopilotValidIds)) {
    const value = request[field as keyof typeof mockCopilotValidIds];
    if (!supplied(value)) {
      missing.push(`Missing ${field}`);
    } else if (value !== expected) {
      missing.push(`${field.replace('Id', '')[0].toUpperCase()}${field.replace('Id', '').slice(1)} not found: ${value}`);
    }
  }
  return missing;
}

function copilotCoverageScore(request: CopilotAskRequest, unresolvedCount: number): number {
  const requested = Object.keys(mockCopilotValidIds).filter((field) =>
    supplied(request[field as keyof typeof mockCopilotValidIds])
  ).length;
  const resolvedCount = Object.entries(mockCopilotValidIds).filter(([field, expected]) =>
    resolved(request[field as keyof typeof mockCopilotValidIds], expected)
  ).length;

  if (unresolvedCount > 0) {
    return resolvedCount > 0 ? 0.2 : 0.1;
  }
  if (resolvedCount === 4) {
    return 0.95;
  }
  if (resolvedCount === 1 && supplied(request.shipmentId)) {
    return 0.6;
  }
  if (resolvedCount > 0) {
    return 0.45 + resolvedCount * 0.1;
  }
  return requested === 0 ? 0.15 : 0.1;
}

function contextSectionStatus(requested: boolean, isResolved: boolean): string {
  if (!requested) {
    return 'NOT_REQUESTED';
  }
  return isResolved ? 'AVAILABLE' : 'NOT_RESOLVED';
}

export function mockCopilotAnswer(request: CopilotAskRequest | string): CopilotAnswer {
  const requestBody: CopilotAskRequest = typeof request === 'string' ? { query: request } : request;
  const query = requestBody.query;
  const shipmentResolved = resolved(requestBody.shipmentId, mockCopilotValidIds.shipmentId);
  const customerResolved = resolved(requestBody.customerId, mockCopilotValidIds.customerId);
  const incidentResolved = resolved(requestBody.incidentId, mockCopilotValidIds.incidentId);
  const replayResolved = resolved(requestBody.replayRunId, mockCopilotValidIds.replayRunId);
  const missingContext = missingCopilotContext(requestBody);
  const unresolvedCount = missingContext.filter((item) => item.includes('not found')).length;
  const resolvedCount = [shipmentResolved, customerResolved, incidentResolved, replayResolved].filter(Boolean).length;
  const hasRequestedContext = Object.keys(mockCopilotValidIds).some((field) =>
    supplied(requestBody[field as keyof typeof mockCopilotValidIds])
  );
  const hasInvalidContext = unresolvedCount > 0;
  const hasUsefulContext = resolvedCount > 0 && !hasInvalidContext;
  const fullContext = resolvedCount === 4 && !hasInvalidContext;
  const citations = hasUsefulContext
    ? [
        {
          sourceId: 'mock-runbook',
          citation: 'mock-runbook.md#local-dev',
          text: 'Representative local-development citation.',
          score: 0.99
        }
      ]
    : [];
  const evidence = [
    shipmentResolved ? { section: 'domain', label: 'shipmentId', value: mockCopilotValidIds.shipmentId } : null,
    customerResolved ? { section: 'domain', label: 'customerId', value: mockCopilotValidIds.customerId } : null,
    incidentResolved ? { section: 'replay', label: 'incidentId', value: mockCopilotValidIds.incidentId } : null,
    replayResolved ? { section: 'replay', label: 'replayRunId', value: mockCopilotValidIds.replayRunId } : null
  ].filter((item): item is { section: string; label: string; value: string } => item !== null);
  const evidenceStrings = evidence.map((item) => `${item.label}:${item.value}`);
  const briefAvailable = fullContext || shipmentResolved;
  const groundingReadiness = fullContext ? 'READY' : hasUsefulContext ? 'PARTIAL' : 'NOT_READY';
  const liveContext = mockLiveTick > 0
    ? ` Live mock simulation is active at tick ${mockLiveTick}; this is local mock context, not real RAG retrieval.`
    : '';
  return {
    answer: `Mock copilot response for: ${query}.${liveContext}`,
    citations,
    contextEnrichment: {
      status: fullContext ? 'AVAILABLE' : hasUsefulContext ? 'PARTIAL' : hasRequestedContext ? 'UNAVAILABLE' : 'NOT_PROVIDED',
      metadataStatus: fullContext ? 'AVAILABLE' : hasUsefulContext ? 'PARTIAL' : hasRequestedContext ? 'UNAVAILABLE' : 'NOT_PROVIDED',
      requestedLookups: Object.keys(mockCopilotValidIds).filter((field) =>
        supplied(requestBody[field as keyof typeof mockCopilotValidIds])
      ).length,
      availableLookups: resolvedCount,
      metadata: {
        mock: true,
        knowledge: { status: 'AVAILABLE' },
        domain: {
          status: fullContext ? 'AVAILABLE' : hasUsefulContext ? 'PARTIAL' : 'NOT_RESOLVED',
          fixtureBacked: hasUsefulContext,
          productionData: false
        }
      },
      limitation: hasUsefulContext
        ? 'Mock API mode returns only context that resolved against known local fixture IDs.'
        : 'Mock API mode did not resolve usable operational context for this request.'
    },
    detectedIntent: query.toLowerCase().includes('shipment') ? 'SHIPMENT_INQUIRY' : 'GENERAL_KNOWLEDGE',
    contextBundleSummary: {
      knowledge: {
        status: 'AVAILABLE',
        fixtureBacked: false,
        productionData: false,
        missingContext: [],
        warnings: []
      },
      domain: {
        status: contextSectionStatus(hasRequestedContext, hasUsefulContext),
        fixtureBacked: hasUsefulContext,
        productionData: false,
        missingContext,
        warnings: hasUsefulContext
          ? ['Mock operational context is fixture-backed local-dev data only.']
          : ['No valid mock domain context was resolved.']
      },
      prediction: {
        status: 'NOT_REQUESTED',
        fixtureBacked: false,
        productionData: false,
        missingContext: ['prediction'],
        warnings: []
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
      },
      metadata: {
        engine: 'v3-copilot-context-intelligence',
        readOnly: 'true',
        answerGenerationChanged: 'false',
        llmOrchestration: 'false'
      },
      assembledAt: new Date().toISOString()
    },
    coverageScore: copilotCoverageScore(requestBody, unresolvedCount),
    missingContext,
    groundingReadiness,
    fixtureMetadata: {
      fixtureBacked: hasUsefulContext,
      productionData: false,
      sources: hasUsefulContext ? ['mock-api'] : [],
      warning: hasUsefulContext
        ? 'Mock operational context is fixture-backed local-dev data only; it is not production customer data.'
        : 'No valid fixture-backed operational context was resolved for this mock request.'
    },
    contextWarnings: hasUsefulContext
      ? ['Mock operational context is fixture-backed local-dev data only.']
      : ['Mock operational context was not requested or did not resolve to known fixture IDs.'],
    operationalBriefAvailable: briefAvailable,
    operationalBrief: {
      situationSummary: {
        title: 'Situation Summary',
        status: briefAvailable ? 'AVAILABLE' : hasRequestedContext ? 'NOT_RESOLVED' : 'NOT_REQUESTED',
        summary: briefAvailable
          ? 'Mock API mode assembled a deterministic local operational brief from resolved fixture-backed context.'
          : hasRequestedContext
            ? 'Requested mock operational IDs did not resolve, so the operational brief is unavailable.'
            : 'No operational IDs were requested, so only a generic mock answer is available.',
        evidence: evidenceStrings
      },
      riskPredictionSummary: {
        title: 'Risk / Prediction Summary',
        status: shipmentResolved ? 'PARTIAL' : contextSectionStatus(supplied(requestBody.shipmentId), false),
        summary: shipmentResolved
          ? 'Prediction context is partial in mock API mode and is not generated by a live prediction service.'
          : 'Prediction context was not available because shipment context was not resolved.',
        evidence: shipmentResolved ? ['predictionType:temperature_excursion_probability'] : []
      },
      decisionAdvisorySummary: {
        title: 'Decision / Advisory Summary',
        status: shipmentResolved ? 'PARTIAL' : 'NOT_REQUESTED',
        summary: shipmentResolved
          ? 'Mock advisory context remains read-only and does not change backend decisions.'
          : 'No advisory context was requested or resolved for this mock request.',
        evidence: shipmentResolved ? ['recommendationId:twin-rec-pharma-facility-handoff'] : []
      },
      digitalTwinSummary: {
        title: 'Digital Twin Summary',
        status: shipmentResolved ? 'PARTIAL' : 'NOT_REQUESTED',
        summary: shipmentResolved
          ? 'Mock Digital Twin context is fixture-backed reference data for local UI testing.'
          : 'Digital Twin context was not requested or resolved for this mock request.',
        evidence: shipmentResolved ? ['replaySnapshotId:twin-replay-snapshot-pharma-001'] : []
      },
      replayIncidentSummary: {
        title: 'Replay / Incident Summary',
        status: incidentResolved || replayResolved
          ? 'AVAILABLE'
          : contextSectionStatus(supplied(requestBody.incidentId) || supplied(requestBody.replayRunId), false),
        summary: incidentResolved || replayResolved
          ? 'Mock replay-linked incident context is available as local reference data.'
          : 'Replay or incident context was not requested or did not resolve.',
        evidence: [
          incidentResolved ? `incidentId:${mockCopilotValidIds.incidentId}` : null,
          replayResolved ? `replayRunId:${mockCopilotValidIds.replayRunId}` : null
        ].filter((item): item is string => item !== null)
      },
      missingContext,
      operatorReviewNotes: [
        'Knowledge-service citations still determine whether the Copilot answer is grounded.',
        'Fixture-backed context is reference data only and must not be presented as production customer data.'
      ],
      limitations: [
        'Deterministic template-based operational brief only; no LLM generation or prompt orchestration is used.',
        'The brief does not change the knowledge-service answer and does not make uncited answers grounded.',
        ...(!briefAvailable ? ['Operational brief is limited because required mock context was not resolved.'] : [])
      ]
    },
    operationalBriefWarnings: [
      briefAvailable
        ? 'Mock operational brief uses fixture-backed local-dev data only; it is not production customer data.'
        : 'Mock operational brief is unavailable or partial because requested context was missing or unresolved.'
    ],
    operationalBriefEvidence: evidence,
    operationalBriefLimitations: [
      'Deterministic template-based operational brief only; no LLM generation or prompt orchestration is used.',
      'The brief does not change the knowledge-service answer and does not make uncited answers grounded.',
      ...(!briefAvailable ? ['Operational brief is limited because required mock context was not resolved.'] : [])
    ]
  };
}
