export function RiskLegend() {
  return (
    <div className="risk-legend" aria-label="Risk legend">
      <span>
        <i className="legend-dot safe" /> Safe
      </span>
      <span>
        <i className="legend-dot warning" /> Warning
      </span>
      <span>
        <i className="legend-dot critical" /> Critical
      </span>
      <span>
        <i className="legend-dot lost" /> Telemetry lost
      </span>
    </div>
  );
}
