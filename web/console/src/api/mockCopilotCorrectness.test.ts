import { describe, expect, it } from 'vitest';
import { mockCopilotAnswer } from './mockData';

describe('mock Copilot context correctness', () => {
  it('returns high coverage and resolved evidence for full valid IDs', () => {
    const answer = mockCopilotAnswer({
      query: 'Why is this shipment critical?',
      shipmentId: 'shp-pharma-001',
      customerId: 'cust-biscayne-pharma',
      incidentId: 'inc-hurricane-pharma-001',
      replayRunId: 'replay-v3-hurricane-pharma-001'
    });

    expect(answer.coverageScore).toBeGreaterThanOrEqual(0.9);
    expect(answer.groundingReadiness).toBe('READY');
    expect(answer.missingContext).toEqual([]);
    expect(answer.citations?.length).toBeGreaterThan(0);
    expect(answer.operationalBriefAvailable).toBe(true);
    expect(answer.operationalBriefEvidence).toEqual(
      expect.arrayContaining([
        expect.objectContaining({ label: 'shipmentId', value: 'shp-pharma-001' }),
        expect.objectContaining({ label: 'customerId', value: 'cust-biscayne-pharma' }),
        expect.objectContaining({ label: 'incidentId', value: 'inc-hurricane-pharma-001' }),
        expect.objectContaining({ label: 'replayRunId', value: 'replay-v3-hurricane-pharma-001' })
      ])
    );
  });

  it('returns partial coverage and missing context for shipment-only requests', () => {
    const answer = mockCopilotAnswer({
      query: 'Why is this shipment critical?',
      shipmentId: 'shp-pharma-001'
    });

    expect(answer.coverageScore).toBeGreaterThanOrEqual(0.5);
    expect(answer.coverageScore).toBeLessThanOrEqual(0.7);
    expect(answer.groundingReadiness).toBe('PARTIAL');
    expect(answer.missingContext).toEqual(
      expect.arrayContaining(['Missing customerId', 'Missing incidentId', 'Missing replayRunId'])
    );
    expect(answer.operationalBriefEvidence).toEqual([
      expect.objectContaining({ label: 'shipmentId', value: 'shp-pharma-001' })
    ]);
  });

  it('returns low coverage and no evidence when no IDs are supplied', () => {
    const answer = mockCopilotAnswer({ query: 'What should I inspect?' });

    expect(answer.coverageScore).toBeGreaterThanOrEqual(0.1);
    expect(answer.coverageScore).toBeLessThanOrEqual(0.25);
    expect(answer.groundingReadiness).toBe('NOT_READY');
    expect(answer.citations).toEqual([]);
    expect(answer.operationalBriefAvailable).toBe(false);
    expect(answer.operationalBriefEvidence).toEqual([]);
    expect(answer.missingContext).toEqual(
      expect.arrayContaining(['Missing shipmentId', 'Missing customerId', 'Missing incidentId', 'Missing replayRunId'])
    );
  });

  it('does not return default fixture evidence for a bad shipment ID', () => {
    const answer = mockCopilotAnswer({
      query: 'What is this shipment?',
      shipmentId: 'bad-shipment-id'
    });

    expect(answer.coverageScore).toBeLessThanOrEqual(0.2);
    expect(answer.groundingReadiness).toBe('NOT_READY');
    expect(answer.citations).toEqual([]);
    expect(answer.missingContext).toContain('Shipment not found: bad-shipment-id');
    expect(answer.operationalBriefAvailable).toBe(false);
    expect(answer.operationalBriefEvidence).toEqual([]);
    expect(JSON.stringify(answer.operationalBrief)).not.toContain('shp-pharma-001');
  });
});
