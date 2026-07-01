type Page = 'fleet' | 'alerts' | 'agent' | 'analytics' | 'copilot' | 'kill-switch';

interface NavRailProps {
  activePage: Page;
  onSelect: (page: Page) => void;
}

const items: Array<{ page: Page; label: string }> = [
  { page: 'fleet', label: 'Fleet Map' },
  { page: 'alerts', label: 'Alerts' },
  { page: 'agent', label: 'Agent Decisions' },
  { page: 'analytics', label: 'Analytics' },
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
