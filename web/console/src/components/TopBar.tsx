interface TopBarProps {
  operatorName: string;
  mockAuth?: boolean;
  mockApi?: boolean;
  mockLive?: boolean;
  onLogout: () => void;
}

export function TopBar({ operatorName, mockAuth = false, mockApi = false, mockLive = false, onLogout }: TopBarProps) {
  return (
    <header className="top-bar">
      <div>
        <h1>Cold Chain Dispatch Console</h1>
        <span>Live fleet risk map</span>
      </div>
      <div className="operator-chip">
        {mockAuth ? <span className="mock-auth-indicator">Mock Auth / Local Dev</span> : null}
        {mockApi ? <span className="mock-api-indicator">Mock API / Local Dev</span> : null}
        {mockLive ? <span className="mock-live-indicator">Live Mock Simulation</span> : null}
        <span>{operatorName}</span>
        <button onClick={onLogout}>Logout</button>
      </div>
    </header>
  );
}
