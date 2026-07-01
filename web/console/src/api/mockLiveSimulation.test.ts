import { afterEach, describe, expect, it, vi } from 'vitest';

describe('live mock simulation', () => {
  afterEach(() => {
    vi.resetModules();
    vi.unstubAllEnvs();
  });

  it('advances mock fleet state deterministically from safe to warning to critical', async () => {
    const { advanceMockLiveSimulation, mockFleet } = await import('./mockData');
    const startingSafe = mockFleet.containers.find((container) => container.containerId === 'mock-container-safe');
    expect(startingSafe?.riskLevel).toBe('SAFE');
    expect(startingSafe?.temperature).toBeUndefined();

    const first = advanceMockLiveSimulation();
    const second = advanceMockLiveSimulation();
    const third = advanceMockLiveSimulation();
    const fourth = advanceMockLiveSimulation();

    expect(first.riskLevel).toBe('SAFE');
    expect(second.riskLevel).toBe('WARNING');
    expect(third.riskLevel).toBe('WARNING');
    expect(fourth.riskLevel).toBe('CRITICAL');

    const liveContainer = mockFleet.containers.find((container) => container.containerId === 'mock-container-safe');
    expect(liveContainer?.riskLevel).toBe('CRITICAL');
    expect(liveContainer?.latitude).toBeGreaterThan(34.0522);
    expect(liveContainer?.longitude).toBeGreaterThan(-118.2437);
    expect(liveContainer?.temperature).toBe(9.8);
    expect(liveContainer?.relativeHumidity).toBe(92);
  });

  it('creates a mock alert and appends a decision when critical is reached', async () => {
    const { advanceMockLiveSimulation, mockAgentDecisions, mockAlerts, mockAnalyticsSummary } = await import('./mockData');

    for (let index = 0; index < 4; index += 1) {
      advanceMockLiveSimulation();
    }

    expect(mockAlerts.some((alert) => alert.alertId === 'mock-live-alert-safe-escalation')).toBe(true);
    expect(mockAlerts.find((alert) => alert.alertId === 'mock-live-alert-safe-escalation')).toEqual(
      expect.objectContaining({
        containerId: 'mock-container-safe',
        severity: 'CRITICAL',
        lifecycle: 'OPEN'
      })
    );
    expect(mockAgentDecisions.items[0]).toEqual(
      expect.objectContaining({
        decisionId: 'mock-live-decision-safe-escalation',
        containerId: 'mock-container-safe',
        source: 'LIVE_MOCK_SIMULATION'
      })
    );
    expect(mockAnalyticsSummary.totalDecisions).toBe(3);
    expect(mockAnalyticsSummary.decisionsBySource.LIVE_MOCK_SIMULATION).toBe(1);
  });

  it('approval triggers mock execution state and analytics updates', async () => {
    const { advanceMockLiveSimulation, approveMockDecision, mockAgentDecisions, mockAnalyticsSummary } = await import('./mockData');

    for (let index = 0; index < 4; index += 1) {
      advanceMockLiveSimulation();
    }
    const result = approveMockDecision('mock-live-decision-safe-escalation');

    expect(result.status).toBe('APPROVED_EXECUTED');
    expect(mockAgentDecisions.items[0]).toEqual(
      expect.objectContaining({
        decisionId: 'mock-execution-mock-live-decision-safe-escalation',
        outcome: 'APPROVED_EXECUTED',
        actionType: 'MOCK_CORRECTIVE_ACTION',
        reason: 'Operator approval triggered mock corrective action and recovery.'
      })
    );
    expect(JSON.stringify(mockAgentDecisions.items[0].guardrails)).toContain('mock execution');
    expect(mockAnalyticsSummary.decisionsByOutcome.APPROVED_EXECUTED).toBe(1);
  });

  it('recovery changes critical risk to warning then safe and resolves open alert', async () => {
    vi.stubEnv('VITE_API_MODE', 'mock');
    const {
      advanceMockLiveSimulation,
      approveMockDecision,
      mockAlerts,
      mockFleet
    } = await import('./mockData');
    const { fetchOpenAlerts } = await import('./client');

    for (let index = 0; index < 4; index += 1) {
      advanceMockLiveSimulation();
    }
    approveMockDecision('mock-live-decision-safe-escalation');
    const criticalContainer = mockFleet.containers.find((container) => container.containerId === 'mock-container-safe');
    expect(criticalContainer?.riskLevel).toBe('CRITICAL');

    advanceMockLiveSimulation();
    expect(criticalContainer?.riskLevel).toBe('WARNING');
    expect(criticalContainer?.temperature).toBeLessThan(9.8);

    advanceMockLiveSimulation();
    advanceMockLiveSimulation();
    expect(criticalContainer?.riskLevel).toBe('SAFE');
    expect(criticalContainer?.temperature).toBe(2.6);
    expect(criticalContainer?.relativeHumidity).toBe(85.2);
    expect(mockAlerts.find((alert) => alert.alertId === 'mock-live-alert-safe-escalation')?.lifecycle).toBe('RESOLVED');
    expect((await fetchOpenAlerts('mock-token')).some((alert) => alert.alertId === 'mock-live-alert-safe-escalation')).toBe(false);

    advanceMockLiveSimulation();
    expect(criticalContainer?.riskLevel).toBe('SAFE');
  });

  it('records a blocked mock decision when kill switch is enabled before critical risk', async () => {
    const { advanceMockLiveSimulation, mockAgentDecisions, setMockKillSwitch } = await import('./mockData');

    setMockKillSwitch(true);
    for (let index = 0; index < 4; index += 1) {
      advanceMockLiveSimulation();
    }

    expect(mockAgentDecisions.items[0]).toEqual(
      expect.objectContaining({
        decisionId: 'mock-live-decision-kill-switch-blocked',
        containerId: 'mock-container-safe',
        outcome: 'BLOCKED',
        actionType: null,
        humanApprovalRequired: false,
        proposedAction: null
      })
    );
    expect(JSON.stringify(mockAgentDecisions.items[0].guardrails)).toContain('kill switch');
    expect(mockAgentDecisions.items.some((decision) => decision.decisionId === 'mock-live-decision-safe-escalation')).toBe(false);
  });

  it('adds live mock context to copilot responses only after simulation advances', async () => {
    const { advanceMockLiveSimulation, mockCopilotAnswer } = await import('./mockData');

    expect(mockCopilotAnswer('What changed?').answer).not.toContain('Live mock simulation is active');
    advanceMockLiveSimulation();

    expect(mockCopilotAnswer('What changed?').answer).toContain('Live mock simulation is active at tick 1');
    expect(mockCopilotAnswer('What changed?').answer).toContain('not real RAG retrieval');
  });

  it('keeps static mock mode unchanged when live mode is disabled', async () => {
    vi.stubEnv('VITE_API_MODE', 'mock');
    vi.stubEnv('VITE_MOCK_LIVE', 'false');
    const { fetchFleet, mockLiveEnabled } = await import('./client');

    const first = await fetchFleet('mock-token');
    const second = await fetchFleet('mock-token');

    expect(mockLiveEnabled).toBe(false);
    expect(second).toEqual(first);
    expect(second.containers.find((container) => container.containerId === 'mock-container-safe')?.riskLevel).toBe('SAFE');
    expect(second.containers.find((container) => container.containerId === 'mock-container-safe')?.temperature).toBeUndefined();
  });

  it('enables live mock mode only when mock API mode is also enabled', async () => {
    vi.stubEnv('VITE_API_MODE', 'real');
    vi.stubEnv('VITE_MOCK_LIVE', 'true');
    const realMode = await import('./client');
    expect(realMode.mockLiveEnabled).toBe(false);

    vi.resetModules();
    vi.stubEnv('VITE_API_MODE', 'mock');
    vi.stubEnv('VITE_MOCK_LIVE', 'true');
    const mockMode = await import('./client');
    expect(mockMode.mockLiveEnabled).toBe(true);
  });
});
