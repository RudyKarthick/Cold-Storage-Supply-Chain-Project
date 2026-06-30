import type {
  AgentDecisionPage,
  AgentStatusView,
  AlertView,
  ContainerDetailView,
  FleetView,
  KillSwitchRequest,
  SnoozeRequest
} from './types';

const apiBaseUrl = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080';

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
  return request<FleetView>('/api/bff/fleet', token);
}

export function fetchContainerDetail(containerId: string, token: string): Promise<ContainerDetailView> {
  return request<ContainerDetailView>(`/api/bff/containers/${encodeURIComponent(containerId)}`, token);
}

export function fetchOpenAlerts(token: string): Promise<AlertView[]> {
  return request<AlertView[]>('/api/bff/alerts/open', token);
}

export function acknowledgeAlert(alertId: string, token: string): Promise<AlertView> {
  return request<AlertView>(`/api/bff/alerts/${encodeURIComponent(alertId)}/ack`, token, {
    method: 'POST'
  });
}

export function snoozeAlert(alertId: string, requestBody: SnoozeRequest, token: string): Promise<AlertView> {
  return request<AlertView>(`/api/bff/alerts/${encodeURIComponent(alertId)}/snooze`, token, {
    method: 'POST',
    body: JSON.stringify(requestBody)
  });
}

export function fetchAgentStatus(token: string): Promise<AgentStatusView> {
  return request<AgentStatusView>('/api/bff/agent/status', token);
}

export function fetchAgentDecisions(token: string, page = 0, size = 25): Promise<AgentDecisionPage> {
  const query = new URLSearchParams({ page: String(page), size: String(size) });
  return request<AgentDecisionPage>(`/api/bff/agent/decisions?${query.toString()}`, token);
}

export function setKillSwitch(requestBody: KillSwitchRequest, token: string): Promise<unknown> {
  return request<unknown>('/api/bff/agent/kill-switch', token, {
    method: 'POST',
    body: JSON.stringify(requestBody)
  });
}

export function approveAgentDecision(decisionId: string, token: string): Promise<unknown> {
  return request<unknown>(`/api/bff/agent/approvals/${encodeURIComponent(decisionId)}/approve`, token, {
    method: 'POST'
  });
}

export function rejectAgentDecision(decisionId: string, token: string): Promise<unknown> {
  return request<unknown>(`/api/bff/agent/approvals/${encodeURIComponent(decisionId)}/reject`, token, {
    method: 'POST'
  });
}
