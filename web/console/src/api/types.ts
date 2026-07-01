export type RiskLevel = 'SAFE' | 'WARNING' | 'CRITICAL';
export type AlertType = 'TELEMETRY_LOST' | 'LOW_BATTERY' | 'FROZEN_SENSOR' | null;

export interface FleetView {
  containers: ContainerSummary[];
}

export interface ContainerSummary {
  containerId: string;
  riskLevel: RiskLevel;
  telemetryLost: boolean;
  latestAlertType: AlertType;
  updatedAt: string | null;
  latitude: number | null;
  longitude: number | null;
  temperature?: number | null;
  relativeHumidity?: number | null;
}

export interface FleetReadModel {
  containerId: string;
  riskLevel: RiskLevel;
  lastPredictionId: string | null;
  riskUpdatedAt: string | null;
  telemetryLost: boolean;
  latestAlertType: AlertType;
  latestAlertAt: string | null;
}

export interface AlertView {
  alertId: string;
  sourceEventId: string;
  containerId: string;
  severity: RiskLevel;
  lifecycle: string;
  reason: string;
  createdAt: string;
}

export interface SnoozeRequest {
  reason: string;
}

export interface AgentStatusView {
  killSwitchEnabled: boolean;
  pendingApprovals: AgentApproval[];
}

export interface AgentDecisionPage {
  items: AgentDecisionRecord[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface AgentDecisionRecord {
  decisionId: string;
  containerId: string;
  outcome: string;
  source: string | null;
  confidence: number | null;
  reason: string | null;
  actionType: string | null;
  humanApprovalRequired: boolean;
  proposedAction?: unknown;
  guardrails?: unknown;
  decidedAt: string | null;
}

export interface AnalyticsSummary {
  totalDecisions: number;
  decisionsByOutcome: Record<string, number>;
  decisionsBySource: Record<string, number>;
  humanApprovalRequiredCount: number;
  rulModelHealth: unknown | null;
  ontologyEnrichment: OntologyAnalyticsEnrichment;
  decisionAggregationScope: string;
}

export interface OntologyAnalyticsEnrichment {
  decisionsByCustomerPriority: Record<string, number>;
  decisionsBySlaPolicy: Record<string, number>;
  decisionsByTransportLane: Record<string, number>;
  decisionsByFacility: Record<string, number>;
  decisionsByWarehouse: Record<string, number>;
  status: 'AVAILABLE_DATA' | 'PARTIAL_AVAILABLE_DATA' | 'NOT_AVAILABLE' | 'REQUIRES_DECISION_TO_ONTOLOGY_LINKAGE' | string;
  limitation: string;
}

export interface CopilotAskRequest {
  query: string;
  topK?: number;
  containerId?: string;
  customerId?: string;
  laneId?: string;
  transportLaneId?: string;
  facilityId?: string;
  warehouseId?: string;
  slaPolicyId?: string;
}

export interface CopilotCitation {
  chunkId?: string;
  sourceId?: string;
  text?: string;
  score?: number;
  citation?: string;
  [key: string]: unknown;
}

export interface CopilotAnswer {
  answer?: string;
  citedChunks?: CopilotCitation[];
  citations?: CopilotCitation[];
  sources?: CopilotCitation[];
  insufficientContext?: boolean | string;
  insufficient_context?: boolean | string;
  contextEnrichment?: CopilotContextEnrichment;
  [key: string]: unknown;
}

export interface CopilotContextEnrichment {
  status: 'NOT_PROVIDED' | 'NOT_SUPPORTED_YET' | 'AVAILABLE' | 'PARTIAL' | 'UNAVAILABLE' | string;
  metadataStatus: 'NOT_PROVIDED' | 'AVAILABLE' | 'PARTIAL' | 'UNAVAILABLE' | string;
  requestedLookups: number;
  availableLookups: number;
  metadata: unknown;
  limitation: string;
}

export interface AgentApproval {
  decisionId?: string;
  containerId?: string;
  proposedAction?: string;
  actionType?: string;
  reason?: string;
  reasoningSummary?: string;
  createdAt?: string;
  requestedAt?: string;
  [key: string]: unknown;
}

export interface KillSwitchRequest {
  enabled: boolean;
}

export interface ContainerDetailView {
  containerId: string;
  fleetState: FleetReadModel | null;
  ontology: unknown;
  risk: unknown;
  openAlerts: AlertView[];
  auditLineage: unknown;
  agentStatus: AgentStatusView;
}
