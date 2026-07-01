import { useCallback, useMemo, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { fetchFleet } from '../api/client';
import type { ContainerSummary } from '../api/types';
import { ContainerDetailPanel } from '../components/ContainerDetailPanel';
import { FleetMap } from '../components/FleetMap';
import { RiskLegend } from '../components/RiskLegend';

const pollIntervalMs = Number(import.meta.env.VITE_FLEET_POLL_INTERVAL_MS ?? 5000);

function riskRank(container: ContainerSummary): number {
  if (container.telemetryLost) {
    return 4;
  }
  if (container.riskLevel === 'CRITICAL') {
    return 3;
  }
  if (container.riskLevel === 'WARNING') {
    return 2;
  }
  return 1;
}

function telemetryLabel(container: ContainerSummary): string | null {
  if (container.temperature == null && container.relativeHumidity == null) {
    return null;
  }
  const temperature = container.temperature == null ? 'n/a' : `${container.temperature.toFixed(1)}C`;
  const humidity = container.relativeHumidity == null ? 'n/a' : `${container.relativeHumidity.toFixed(0)}% RH`;
  return `${temperature} · ${humidity}`;
}

export function FleetViewPage({ token }: { token: string }) {
  const [selected, setSelected] = useState<ContainerSummary | null>(null);

  const fleetQuery = useQuery({
    queryKey: ['fleet'],
    queryFn: () => fetchFleet(token),
    refetchInterval: pollIntervalMs
  });

  const containers = fleetQuery.data?.containers ?? [];
  const sortedContainers = useMemo(
    () => [...containers].sort((left, right) => riskRank(right) - riskRank(left) || left.containerId.localeCompare(right.containerId)),
    [containers]
  );

  const handleSelect = useCallback((container: ContainerSummary) => {
    setSelected(container);
  }, []);

  return (
    <main className="fleet-page">
      <section className="fleet-map-panel">
        <div className="panel-header">
          <div>
            <span className="eyebrow">Fleet</span>
            <h2>Live Risk Map</h2>
          </div>
          <RiskLegend />
        </div>

        {fleetQuery.isLoading ? <div className="map-status">Loading fleet...</div> : null}
        {fleetQuery.isError ? <div className="map-status error">Could not load /api/bff/fleet.</div> : null}
        {!fleetQuery.isLoading && !fleetQuery.isError && containers.length === 0 ? (
          <div className="map-status">No containers are currently visible.</div>
        ) : null}

        <FleetMap containers={containers} selectedContainerId={selected?.containerId ?? null} onSelect={handleSelect} />
      </section>

      <section className="fleet-list">
        <div className="panel-header compact">
          <h2>Containers</h2>
          <span>{containers.length}</span>
        </div>
        <div className="fleet-list-scroll">
          {sortedContainers.map((container) => (
            <button
              key={container.containerId}
              className={`fleet-row ${selected?.containerId === container.containerId ? 'selected' : ''}`}
              onClick={() => handleSelect(container)}
            >
              <strong>{container.containerId}</strong>
              <span className={`risk-pill ${container.telemetryLost ? 'lost' : container.riskLevel.toLowerCase()}`}>
                {container.telemetryLost ? 'TELEMETRY_LOST' : container.riskLevel}
              </span>
              {telemetryLabel(container) ? <small>{telemetryLabel(container)}</small> : null}
              <small>{container.latestAlertType ?? 'No alert'} · {container.updatedAt ?? 'No timestamp'}</small>
            </button>
          ))}
        </div>
      </section>

      <ContainerDetailPanel token={token} selected={selected} onClose={() => setSelected(null)} />
    </main>
  );
}
