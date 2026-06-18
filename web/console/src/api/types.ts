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
