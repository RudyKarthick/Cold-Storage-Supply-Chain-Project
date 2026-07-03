import type {
  AgentDecisionPage,
  AgentStatusView,
  AnalyticsSummary,
  AlertView,
  ContainerDetailView,
  CopilotAnswer,
  CopilotAskRequest,
  FleetView,
  KillSwitchRequest,
  SnoozeRequest,
  V3CustomerImpactResponse,
  V3DigitalTwinLaneResponse,
  V3DigitalTwinReplaySnapshotResponse,
  V3DigitalTwinShipmentResponse,
  V3DigitalTwinTimelineResponse,
  V3IncidentTimelineResponse,
  V3PredictionInferRequest,
  V3PredictionInferResponse,
  V3RecommendationRequest,
  V3RecommendationResponse,
  V3ReplayLinkedIncidentContextResponse,
  V3ShipmentContextResponse
} from './types';
import {
  acknowledgeMockAlert,
  approveMockDecision,
  mockAgentDecisions,
  mockAgentStatus,
  mockAlerts,
  mockAnalyticsSummary,
  mockContainerDetail,
  mockCopilotAnswer,
  mockFleet,
  mockV3CustomerImpact,
  mockV3DigitalTwinLane,
  mockV3DigitalTwinReplaySnapshot,
  mockV3DigitalTwinShipment,
  mockV3DigitalTwinTimeline,
  mockV3IncidentTimeline,
  mockV3PredictionInferResponse,
  mockV3RecommendationResponse,
  mockV3ReplayLinkedIncidentContext,
  mockV3ShipmentContext,
  rejectMockDecision,
  setMockKillSwitch,
  snoozeMockAlert
} from './mockData';

const apiBaseUrl = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080';
export const mockApiEnabled = (import.meta.env.VITE_API_MODE ?? '').toLowerCase() === 'mock';
export const mockLiveEnabled = mockApiEnabled && (import.meta.env.VITE_MOCK_LIVE ?? '').toLowerCase() === 'true';

export class ApiError extends Error {
  constructor(
    message: string,
    public readonly status: number
  ) {
    super(message);
  }
}

async function request<T>(path: string, token: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${apiBaseUrl}${path}`, {
    ...init,
    headers: {
      Authorization: `Bearer ${token}`,
      Accept: 'application/json',
      ...(init?.body ? { 'Content-Type': 'application/json' } : {}),
      ...init?.headers
    }
  });

  if (!response.ok) {
    throw new ApiError(`Request failed: ${path}`, response.status);
  }

  return (await response.json()) as T;
}

export function fetchFleet(token: string): Promise<FleetView> {
  if (mockApiEnabled) {
    return Promise.resolve(mockFleet);
  }
  return request<FleetView>('/api/bff/fleet', token);
}

export function fetchContainerDetail(containerId: string, token: string): Promise<ContainerDetailView> {
  if (mockApiEnabled) {
    return Promise.resolve(mockContainerDetail(containerId));
  }
  return request<ContainerDetailView>(`/api/bff/containers/${encodeURIComponent(containerId)}`, token);
}

export function fetchOpenAlerts(token: string): Promise<AlertView[]> {
  if (mockApiEnabled) {
    return Promise.resolve(mockAlerts.filter((alert) => alert.lifecycle !== 'RESOLVED').map((alert) => ({ ...alert })));
  }
  return request<AlertView[]>('/api/bff/alerts/open', token);
}

export function acknowledgeAlert(alertId: string, token: string): Promise<AlertView> {
  if (mockApiEnabled) {
    return Promise.resolve(acknowledgeMockAlert(alertId));
  }
  return request<AlertView>(`/api/bff/alerts/${encodeURIComponent(alertId)}/ack`, token, {
    method: 'POST'
  });
}

export function snoozeAlert(alertId: string, requestBody: SnoozeRequest, token: string): Promise<AlertView> {
  if (mockApiEnabled) {
    void requestBody;
    return Promise.resolve(snoozeMockAlert(alertId));
  }
  return request<AlertView>(`/api/bff/alerts/${encodeURIComponent(alertId)}/snooze`, token, {
    method: 'POST',
    body: JSON.stringify(requestBody)
  });
}

export function fetchAgentStatus(token: string): Promise<AgentStatusView> {
  if (mockApiEnabled) {
    return Promise.resolve(mockAgentStatus());
  }
  return request<AgentStatusView>('/api/bff/agent/status', token);
}

export function fetchAgentDecisions(token: string, page = 0, size = 25): Promise<AgentDecisionPage> {
  if (mockApiEnabled) {
    return Promise.resolve({ ...mockAgentDecisions, page, size });
  }
  const query = new URLSearchParams({ page: String(page), size: String(size) });
  return request<AgentDecisionPage>(`/api/bff/agent/decisions?${query.toString()}`, token);
}

export function fetchAnalyticsSummary(token: string): Promise<AnalyticsSummary> {
  if (mockApiEnabled) {
    return Promise.resolve(mockAnalyticsSummary);
  }
  return request<AnalyticsSummary>('/api/bff/analytics/summary', token);
}

export function askCopilot(requestBody: CopilotAskRequest, token: string): Promise<CopilotAnswer> {
  if (mockApiEnabled) {
    return Promise.resolve(mockCopilotAnswer(requestBody));
  }
  return request<CopilotAnswer>('/api/bff/copilot/ask', token, {
    method: 'POST',
    body: JSON.stringify(requestBody)
  });
}

export function setKillSwitch(requestBody: KillSwitchRequest, token: string): Promise<unknown> {
  if (mockApiEnabled) {
    setMockKillSwitch(requestBody.enabled);
    return Promise.resolve({ enabled: requestBody.enabled });
  }
  return request<unknown>('/api/bff/agent/kill-switch', token, {
    method: 'POST',
    body: JSON.stringify(requestBody)
  });
}

export function approveAgentDecision(decisionId: string, token: string): Promise<unknown> {
  if (mockApiEnabled) {
    return Promise.resolve(approveMockDecision(decisionId));
  }
  return request<unknown>(`/api/bff/agent/approvals/${encodeURIComponent(decisionId)}/approve`, token, {
    method: 'POST'
  });
}

export function rejectAgentDecision(decisionId: string, token: string): Promise<unknown> {
  if (mockApiEnabled) {
    return Promise.resolve(rejectMockDecision(decisionId));
  }
  return request<unknown>(`/api/bff/agent/approvals/${encodeURIComponent(decisionId)}/reject`, token, {
    method: 'POST'
  });
}

export function fetchV3ShipmentContext(shipmentId: string, token: string): Promise<V3ShipmentContextResponse> {
  if (mockApiEnabled) {
    if (shipmentId !== mockV3ShipmentContext.data.shipmentId) {
      return Promise.reject(new ApiError(`Mock shipment not found: ${shipmentId}`, 404));
    }
    return Promise.resolve(mockV3ShipmentContext);
  }
  return request<V3ShipmentContextResponse>(
    `/api/bff/v3/domain/shipments/${encodeURIComponent(shipmentId)}/context`,
    token
  );
}

export function fetchV3CustomerImpact(customerId: string, token: string): Promise<V3CustomerImpactResponse> {
  if (mockApiEnabled) {
    if (customerId !== mockV3CustomerImpact.data.customerId) {
      return Promise.reject(new ApiError(`Mock customer not found: ${customerId}`, 404));
    }
    return Promise.resolve(mockV3CustomerImpact);
  }
  return request<V3CustomerImpactResponse>(
    `/api/bff/v3/domain/customers/${encodeURIComponent(customerId)}/impact`,
    token
  );
}

export function fetchV3IncidentTimeline(incidentId: string, token: string): Promise<V3IncidentTimelineResponse> {
  if (mockApiEnabled) {
    if (incidentId !== mockV3IncidentTimeline.data.incidentId) {
      return Promise.reject(new ApiError(`Mock incident not found: ${incidentId}`, 404));
    }
    return Promise.resolve(mockV3IncidentTimeline);
  }
  return request<V3IncidentTimelineResponse>(
    `/api/bff/v3/domain/incidents/${encodeURIComponent(incidentId)}/timeline`,
    token
  );
}

export function fetchV3ReplayLinkedIncidentContext(
  replayRunId: string,
  token: string
): Promise<V3ReplayLinkedIncidentContextResponse> {
  if (mockApiEnabled) {
    if (replayRunId !== mockV3ReplayLinkedIncidentContext.data.replayRunId) {
      return Promise.reject(new ApiError(`Mock replay run not found: ${replayRunId}`, 404));
    }
    return Promise.resolve(mockV3ReplayLinkedIncidentContext);
  }
  return request<V3ReplayLinkedIncidentContextResponse>(
    `/api/bff/v3/domain/replay-runs/${encodeURIComponent(replayRunId)}/incident-context`,
    token
  );
}

export function fetchV3DigitalTwinShipment(
  shipmentId: string,
  token: string
): Promise<V3DigitalTwinShipmentResponse> {
  if (mockApiEnabled) {
    void shipmentId;
    return Promise.resolve(mockV3DigitalTwinShipment);
  }
  return request<V3DigitalTwinShipmentResponse>(
    `/api/bff/v3/digital-twin/shipments/${encodeURIComponent(shipmentId)}`,
    token
  );
}

export function fetchV3DigitalTwinShipmentTimeline(
  shipmentId: string,
  token: string
): Promise<V3DigitalTwinTimelineResponse> {
  if (mockApiEnabled) {
    void shipmentId;
    return Promise.resolve(mockV3DigitalTwinTimeline);
  }
  return request<V3DigitalTwinTimelineResponse>(
    `/api/bff/v3/digital-twin/shipments/${encodeURIComponent(shipmentId)}/timeline`,
    token
  );
}

export function fetchV3DigitalTwinLane(laneId: string, token: string): Promise<V3DigitalTwinLaneResponse> {
  if (mockApiEnabled) {
    void laneId;
    return Promise.resolve(mockV3DigitalTwinLane);
  }
  return request<V3DigitalTwinLaneResponse>(`/api/bff/v3/digital-twin/lanes/${encodeURIComponent(laneId)}`, token);
}

export function fetchV3DigitalTwinReplaySnapshot(
  replaySnapshotId: string,
  token: string
): Promise<V3DigitalTwinReplaySnapshotResponse> {
  if (mockApiEnabled) {
    void replaySnapshotId;
    return Promise.resolve(mockV3DigitalTwinReplaySnapshot);
  }
  return request<V3DigitalTwinReplaySnapshotResponse>(
    `/api/bff/v3/digital-twin/replay-snapshots/${encodeURIComponent(replaySnapshotId)}`,
    token
  );
}

export function inferV3Prediction(
  requestBody: V3PredictionInferRequest,
  token: string
): Promise<V3PredictionInferResponse> {
  if (mockApiEnabled) {
    void requestBody;
    return Promise.resolve(mockV3PredictionInferResponse);
  }
  return request<V3PredictionInferResponse>('/api/bff/v3/predictions/infer', token, {
    method: 'POST',
    body: JSON.stringify(requestBody)
  });
}

export function fetchV3Recommendations(
  requestBody: V3RecommendationRequest,
  token: string
): Promise<V3RecommendationResponse> {
  if (mockApiEnabled) {
    void requestBody;
    return Promise.resolve(mockV3RecommendationResponse);
  }
  return request<V3RecommendationResponse>('/api/bff/v3/decision-intelligence/recommendations', token, {
    method: 'POST',
    body: JSON.stringify(requestBody)
  });
}
