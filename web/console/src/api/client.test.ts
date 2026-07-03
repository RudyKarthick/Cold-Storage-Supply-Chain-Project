import { afterEach, describe, expect, it, vi } from 'vitest';

describe('api client mode selection', () => {
  afterEach(() => {
    vi.clearAllMocks();
    vi.resetModules();
    vi.unstubAllEnvs();
    vi.unstubAllGlobals();
  });

  it('uses real BFF fetch calls by default', async () => {
    vi.stubEnv('VITE_API_MODE', '');
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      json: async () => ({
        containers: []
      })
    });
    vi.stubGlobal('fetch', fetchMock);
    const { fetchFleet, mockApiEnabled } = await import('./client');

    const fleet = await fetchFleet('real-token');

    expect(mockApiEnabled).toBe(false);
    expect(fleet.containers).toEqual([]);
    expect(fetchMock).toHaveBeenCalledWith(
      'http://localhost:8080/api/bff/fleet',
      expect.objectContaining({
        headers: expect.objectContaining({
          Authorization: 'Bearer real-token',
          Accept: 'application/json'
        })
      })
    );
  });

  it('returns representative mock data without calling BFF endpoints in mock mode', async () => {
    vi.stubEnv('VITE_API_MODE', 'mock');
    const fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
    const {
      askCopilot,
      fetchAgentDecisions,
      fetchAgentStatus,
      fetchAnalyticsSummary,
      fetchFleet,
      fetchOpenAlerts,
      fetchV3ShipmentContext,
      inferV3Prediction,
      mockApiEnabled,
      setKillSwitch
    } = await import('./client');

    const fleet = await fetchFleet('mock-token');
    const alerts = await fetchOpenAlerts('mock-token');
    const decisions = await fetchAgentDecisions('mock-token');
    const analytics = await fetchAnalyticsSummary('mock-token');
    await setKillSwitch({ enabled: true }, 'mock-token');
    const status = await fetchAgentStatus('mock-token');
    const copilot = await askCopilot({ query: 'What should I inspect?' }, 'mock-token');
    const prediction = await inferV3Prediction({ features: { temperature_rolling_mean_c: 5.5 } }, 'mock-token');
    const shipment = await fetchV3ShipmentContext('shp-pharma-001', 'mock-token');

    expect(mockApiEnabled).toBe(true);
    expect(fetchMock).not.toHaveBeenCalled();
    expect(fleet.containers.map((container) => container.containerId)).toContain('mock-container-critical');
    expect(alerts[0].containerId).toBe('mock-container-critical');
    expect(decisions.items[0].decisionId).toBe('mock-decision-1');
    expect(analytics.totalDecisions).toBe(2);
    expect(status.killSwitchEnabled).toBe(true);
    expect(copilot.answer).toContain('What should I inspect?');
    expect(copilot.coverageScore).toBeLessThanOrEqual(0.25);
    expect(copilot.groundingReadiness).toBe('NOT_READY');
    expect(copilot.citations).toEqual([]);
    expect(copilot.missingContext).toContain('Missing shipmentId');
    expect(shipment.data.shipmentId).toBe('shp-pharma-001');
    expect(prediction.predictionTargets.temperature_excursion_probability.explanation.topSignals[0].feature).toBe(
      'temperature_rolling_mean_c'
    );
    expect(prediction.warning).toContain('Baseline synthetic reference inference only');
  });

  it('does not fall back to default V3 fixture data for unknown mock IDs', async () => {
    vi.stubEnv('VITE_API_MODE', 'mock');
    const { fetchV3ShipmentContext } = await import('./client');

    await expect(fetchV3ShipmentContext('bad-shipment-id', 'mock-token')).rejects.toMatchObject({
      status: 404
    });
  });
});
