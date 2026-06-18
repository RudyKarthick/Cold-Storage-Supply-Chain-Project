interface TopBarProps {
  operatorName: string;
  onLogout: () => void;
}

export function TopBar({ operatorName, onLogout }: TopBarProps) {
  return (
    <header className="top-bar">
      <div>
        <h1>Cold Chain Dispatch Console</h1>
        <span>Live fleet risk map</span>
      </div>
      <div className="operator-chip">
        <span>{operatorName}</span>
        <button onClick={onLogout}>Logout</button>
      </div>
    </header>
  );
}
