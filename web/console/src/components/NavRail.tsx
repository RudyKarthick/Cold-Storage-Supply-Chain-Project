type Page =
  | 'fleet'
  | 'alerts'
  | 'agent'
  | 'analytics'
  | 'domain-context'
  | 'v3-digital-twin'
  | 'v3-predictions'
  | 'v3-recommendations'
  | 'copilot'
  | 'kill-switch';

interface NavRailProps {
  activePage: Page;
  onSelect: (page: Page) => void;
}

const items: Array<{ page: Page; label: string }> = [
  { page: 'fleet', label: 'Fleet Map' },
  { page: 'alerts', label: 'Alerts' },
  { page: 'agent', label: 'Agent Decisions' },
  { page: 'analytics', label: 'Analytics' },
  { page: 'domain-context', label: 'V3 Context' },
  { page: 'v3-digital-twin', label: 'V3 Digital Twin' },
  { page: 'v3-predictions', label: 'V3 Predictions' },
  { page: 'v3-recommendations', label: 'V3 Recommendations' },
  { page: 'copilot', label: 'Copilot' },
  { page: 'kill-switch', label: 'Kill-Switch' }
];

export function NavRail({ activePage, onSelect }: NavRailProps) {
  return (
    <nav className="nav-rail" aria-label="Console navigation">
      {items.map((item) => (
        <button
          key={item.page}
          className={item.page === activePage ? 'active' : ''}
          onClick={() => onSelect(item.page)}
          title={item.label}
        >
          <span>{item.label}</span>
        </button>
      ))}
    </nav>
  );
}
