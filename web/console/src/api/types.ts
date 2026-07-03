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
  shipmentId?: string | null;
  customerId?: string | null;
  incidentId?: string | null;
  replayRunId?: string | null;
  outcome: string;
  source: string | null;
  confidence: number | null;
  reason: string | null;
  actionType: string | null;
  humanApprovalRequired: boolean;
  proposedAction?: unknown;
  guardrails?: unknown;
  advisoryRecommendation?: V3RecommendationResponse | null;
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
  v3DomainContextLinkage?: V3DomainContextLinkage | null;
  advisoryMetrics?: AdvisoryRecommendationAnalytics | null;
}

export interface AdvisoryRecommendationAnalytics {
  advisoryOnly: boolean;
  recommendationFrequency: number;
  recommendationCategories: Record<string, number>;
  policyUsage: Record<string, number>;
  hitlFrequency: number;
  guardrailBlocks: number;
  confidenceDistribution: Record<string, number>;
  warning: string;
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

export interface V3DomainContextLinkage {
  shipmentId?: string | null;
  customerId?: string | null;
  incidentId?: string | null;
  replayRunId?: string | null;
}

export interface CopilotAskRequest {
  query: string;
  topK?: number;
  containerId?: string;
  shipmentId?: string;
  customerId?: string;
  incidentId?: string;
  replayRunId?: string;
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
  detectedIntent?: string;
  contextBundleSummary?: CopilotContextBundleSummary;
  coverageScore?: number;
  missingContext?: string[];
  groundingReadiness?: string;
  fixtureMetadata?: CopilotFixtureMetadata;
  contextWarnings?: string[];
  operationalBrief?: CopilotOperationalBrief;
  operationalBriefAvailable?: boolean;
  operationalBriefWarnings?: string[];
  operationalBriefEvidence?: CopilotOperationalBriefEvidence[];
  operationalBriefLimitations?: string[];
  [key: string]: unknown;
}

export interface CopilotOperationalBriefSection {
  title: string;
  status: string;
  summary: string;
  evidence: string[];
}

export interface CopilotOperationalBrief {
  situationSummary?: CopilotOperationalBriefSection;
  riskPredictionSummary?: CopilotOperationalBriefSection;
  decisionAdvisorySummary?: CopilotOperationalBriefSection;
  digitalTwinSummary?: CopilotOperationalBriefSection;
  replayIncidentSummary?: CopilotOperationalBriefSection;
  missingContext?: string[];
  operatorReviewNotes?: string[];
  limitations?: string[];
}

export interface CopilotOperationalBriefEvidence {
  section: string;
  label: string;
  value: string;
}

export interface CopilotContextSectionSummary {
  status: string;
  fixtureBacked: boolean;
  productionData: boolean;
  retrievedAt?: string;
  missingContext: string[];
  warnings: string[];
}

export interface CopilotContextBundleSummary {
  knowledge?: CopilotContextSectionSummary;
  prediction?: CopilotContextSectionSummary;
  decision?: CopilotContextSectionSummary;
  domain?: CopilotContextSectionSummary;
  digitalTwin?: CopilotContextSectionSummary;
  replay?: CopilotContextSectionSummary;
  metadata?: Record<string, string>;
  assembledAt?: string;
}

export interface CopilotFixtureMetadata {
  fixtureBacked: boolean;
  productionData: boolean;
  sources?: string[];
  warning: string;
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

export interface V3DomainMetadata {
  fixtureBacked: boolean;
  source: string;
  productionData: boolean;
  warning: string;
}

export interface V3DomainResponse<T> {
  metadata: V3DomainMetadata;
  data: T;
}

export interface V3ShipmentContext {
  shipmentId: string;
  shipment?: Record<string, unknown>;
  customer?: Record<string, unknown>;
  slaPolicy?: Record<string, unknown>;
  commodities?: Array<Record<string, unknown>>;
  lane?: Record<string, unknown>;
  carrier?: Record<string, unknown>;
  originFacility?: Record<string, unknown>;
  destinationFacility?: Record<string, unknown>;
  containerIds?: string[];
  deviceIds?: string[];
  incidents?: Array<Record<string, unknown>>;
  replayRuns?: Array<Record<string, unknown>>;
  unresolvedReferences?: Array<Record<string, unknown>>;
}

export interface V3CustomerImpact {
  customerId: string;
  customer?: Record<string, unknown>;
  defaultSlaPolicy?: Record<string, unknown>;
  shipments?: Array<Record<string, unknown>>;
  openIncidents?: Array<Record<string, unknown>>;
  affectedLanes?: Array<Record<string, unknown>>;
  affectedFacilities?: Array<Record<string, unknown>>;
  affectedCarriers?: Array<Record<string, unknown>>;
  impactSummary?: Record<string, number>;
  unresolvedReferences?: Array<Record<string, unknown>>;
}

export interface V3IncidentTimelineEntry {
  sequence: number;
  type: string;
  entityId: string;
  timestamp?: string | null;
  summary?: string | null;
}

export interface V3IncidentTimeline {
  incidentId: string;
  incident?: Record<string, unknown>;
  shipment?: Record<string, unknown>;
  timeline?: V3IncidentTimelineEntry[];
  replayRuns?: Array<Record<string, unknown>>;
  unresolvedReferences?: Array<Record<string, unknown>>;
}

export interface V3ReplayLinkedIncidentContext {
  replayRunId: string;
  replayRun?: Record<string, unknown>;
  incident?: Record<string, unknown>;
  shipmentContext?: V3ShipmentContext;
  fixtureOnly?: boolean;
  unresolvedReferences?: Array<Record<string, unknown>>;
}

export type V3ShipmentContextResponse = V3DomainResponse<V3ShipmentContext>;
export type V3CustomerImpactResponse = V3DomainResponse<V3CustomerImpact>;
export type V3IncidentTimelineResponse = V3DomainResponse<V3IncidentTimeline>;
export type V3ReplayLinkedIncidentContextResponse = V3DomainResponse<V3ReplayLinkedIncidentContext>;

export type V3DigitalTwinMetadata = V3DomainMetadata;

export interface V3DigitalTwinResponse<T> {
  metadata: V3DigitalTwinMetadata;
  data: T;
}

export interface V3DigitalTwinShipment {
  shipmentId: string;
  shipmentTwins?: Array<Record<string, unknown>>;
  containerTwins?: Array<Record<string, unknown>>;
  laneTwins?: Array<Record<string, unknown>>;
  facilityTwins?: Array<Record<string, unknown>>;
  timeline?: Array<Record<string, unknown>>;
  predictedStates?: Array<Record<string, unknown>>;
  advisoryRecommendations?: Array<Record<string, unknown>>;
  replaySnapshots?: Array<Record<string, unknown>>;
  fixtureOnly?: boolean;
}

export interface V3DigitalTwinTimeline {
  shipmentId: string;
  timeline?: Array<Record<string, unknown>>;
  eventCount?: number;
  historyMutated?: boolean;
  fixtureOnly?: boolean;
}

export interface V3DigitalTwinLane {
  laneId: string;
  laneTwins?: Array<Record<string, unknown>>;
  routeSegments?: Array<Record<string, unknown>>;
  shipmentTwins?: Array<Record<string, unknown>>;
  fixtureOnly?: boolean;
}

export interface V3DigitalTwinReplaySnapshot {
  replaySnapshotId: string;
  replaySnapshot?: Record<string, unknown>;
  shipmentId?: string;
  timeline?: Array<Record<string, unknown>>;
  historyMutated?: boolean;
  payloadSchemaChanged?: boolean;
  advisoryOnly?: boolean;
  fixtureOnly?: boolean;
}

export type V3DigitalTwinShipmentResponse = V3DigitalTwinResponse<V3DigitalTwinShipment>;
export type V3DigitalTwinTimelineResponse = V3DigitalTwinResponse<V3DigitalTwinTimeline>;
export type V3DigitalTwinLaneResponse = V3DigitalTwinResponse<V3DigitalTwinLane>;
export type V3DigitalTwinReplaySnapshotResponse = V3DigitalTwinResponse<V3DigitalTwinReplaySnapshot>;

export interface V3PredictionInferRequest {
  features: Record<string, number>;
  time_horizon_hours?: number | null;
}

export interface V3PredictionExplanation {
  summary: string;
  topSignals: Array<{
    feature: string;
    value: number;
    interpretation?: string;
  }>;
  confidenceReason: string;
  businessInterpretation: string;
  limitations: string[];
  recommendedOperatorReview: string;
  evidenceFieldsUsed: Record<string, number>;
}

export interface V3PredictionTargetResult {
  predictionScore: number;
  confidence: number;
  timeHorizonHours?: number | null;
  recommendedAction?: string;
  explanationSummary?: string;
  supportingEvidence?: Record<string, unknown>;
  explanation: V3PredictionExplanation;
}

export interface V3PredictionInferResponse {
  active: boolean;
  enabled: boolean;
  predictionTargets: Record<string, V3PredictionTargetResult>;
  metadata: Record<string, unknown>;
  fixtureBacked?: boolean | null;
  productionData?: boolean | null;
  runtimeServing: boolean;
  warning: string;
  fallback?: {
    active: boolean;
    reason?: string | null;
  };
  validationErrors?: string[];
  error?: string;
  message?: string;
}

export interface V3RecommendationRequest {
  contextId?: string;
  containerId?: string;
  predictionSummary?: Record<string, unknown>;
  domainContextSummary?: Record<string, unknown>;
  riskStateSummary?: Record<string, unknown>;
  shipmentContextSummary?: Record<string, unknown>;
  commoditySensitivity?: string;
  operationalConstraints?: Record<string, unknown>;
  guardrailStatus?: string;
  hitlRequired?: boolean;
  recommendationOptions?: Array<Record<string, unknown>>;
}

export interface V3RecommendationRanking {
  score: number;
  rank: number;
  rankingFactors: string[];
  confidence: number;
  limitations: string[];
}

export interface V3RecommendationResult {
  optionId: string;
  actionType: string;
  actionLabel: string;
  expectedBenefit: string;
  riskReductionRationale: string;
  operationalCostCategory: string;
  feasibilityStatus: string;
  guardrailStatus: string;
  requiresHumanApproval: boolean;
  advisoryOnly: boolean;
  executable: boolean;
  explanation: string;
  ranking: V3RecommendationRanking;
  policyFactors: string[];
  policies?: Array<Record<string, unknown>>;
  limitations: string[];
  costImpactEstimate?: {
    operationalCost?: string;
    businessImpact?: string;
    factors?: string[];
  };
}

export interface V3RecommendationResponse {
  advisoryOnly: boolean;
  executable: boolean;
  warning: string;
  contextId?: string;
  containerId?: string;
  hitlRequired?: boolean;
  guardrailStatus?: string;
  metadata: Record<string, unknown>;
  recommendations: V3RecommendationResult[];
  error?: string;
  message?: string;
}
