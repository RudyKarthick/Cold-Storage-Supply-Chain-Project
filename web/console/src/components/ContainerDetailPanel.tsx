import { useQuery } from '@tanstack/react-query';
import { fetchContainerDetail } from '../api/client';
import type { ContainerSummary } from '../api/types';

interface ContainerDetailPanelProps {
  token: string;
  selected: ContainerSummary | null;
  onClose: () => void;
}

function JsonBlock({ value }: { value: unknown }) {
  if (value === null || value === undefined) {
    return <span className="muted">Not available</span>;
  }
  return <pre>{JSON.stringify(value, null, 2)}</pre>;
}

export function ContainerDetailPanel({ token, selected, onClose }: ContainerDetailPanelProps) {
  const detailQuery = useQuery({
    queryKey: ['container-detail', selected?.containerId],
    queryFn: () => fetchContainerDetail(selected!.containerId, token),
    enabled: Boolean(selected),
    staleTime: 5_000
  });

  return (
    <aside className={`detail-panel ${selected ? 'open' : ''}`} aria-live="polite">
      <div className="detail-panel-header">
        <div>
          <span className="eyebrow">Container</span>
          <h2>{selected?.containerId ?? 'No container selected'}</h2>
        </div>
        <button onClick={onClose} aria-label="Close container detail">
          Close
        </button>
      </div>

      {!selected ? (
        <p className="muted">Select a map marker or fleet row to inspect aggregated BFF detail.</p>
      ) : detailQuery.isLoading ? (
        <p className="muted">Loading detail...</p>
      ) : detailQuery.isError ? (
        <p className="error">Could not load container detail.</p>
      ) : detailQuery.data ? (
        <div className="detail-content">
          <section>
            <h3>Fleet State</h3>
            <JsonBlock value={detailQuery.data.fleetState} />
          </section>
          <section>
            <h3>Ontology</h3>
            <JsonBlock value={detailQuery.data.ontology} />
          </section>
          <section>
            <h3>Risk</h3>
            <JsonBlock value={detailQuery.data.risk} />
          </section>
          <section>
            <h3>Open Alerts</h3>
            <JsonBlock value={detailQuery.data.openAlerts} />
          </section>
          <section>
            <h3>Agent Status</h3>
            <JsonBlock value={detailQuery.data.agentStatus} />
          </section>
        </div>
      ) : null}
    </aside>
  );
}
