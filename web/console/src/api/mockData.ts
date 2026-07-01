import type {
  AgentDecisionPage,
  AgentStatusView,
  AnalyticsSummary,
  AlertView,
  ContainerDetailView,
  CopilotAnswer,
  FleetView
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
  decisionAggregationScope: 'mock_local_dev_dataset'
};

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

export function mockCopilotAnswer(query: string): CopilotAnswer {
  const liveContext = mockLiveTick > 0
    ? ` Live mock simulation is active at tick ${mockLiveTick}; this is local mock context, not real RAG retrieval.`
    : '';
  return {
    answer: `Mock copilot response for: ${query}.${liveContext}`,
    citations: [
      {
        sourceId: 'mock-runbook',
        citation: 'mock-runbook.md#local-dev',
        text: 'Representative local-development citation.',
        score: 0.99
      }
    ],
    contextEnrichment: {
      status: 'NOT_SUPPORTED_YET',
      metadataStatus: 'PARTIAL',
      requestedLookups: 1,
      availableLookups: 1,
      metadata: {
        mock: true
      },
      limitation: 'Mock API mode returns representative context status without calling backend services.'
    }
  };
}
