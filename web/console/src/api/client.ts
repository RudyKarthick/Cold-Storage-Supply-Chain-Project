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
  SnoozeRequest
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
    return Promise.resolve(mockCopilotAnswer(requestBody.query));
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
