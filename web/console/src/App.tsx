import { useState } from 'react';
import { NavRail } from './components/NavRail';
import { TopBar } from './components/TopBar';
import { AgentDecisionsPage } from './pages/AgentDecisionsPage';
import { AnalyticsPage } from './pages/AnalyticsPage';
import { AlertsPage } from './pages/AlertsPage';
import { CopilotPage } from './pages/CopilotPage';
import { DomainContextPage } from './pages/DomainContextPage';
import { FleetViewPage } from './pages/FleetViewPage';
import { KillSwitchPage } from './pages/KillSwitchPage';
import { V3DigitalTwinPage } from './pages/V3DigitalTwinPage';
import { V3PredictionsPage } from './pages/V3PredictionsPage';
import { V3RecommendationsPage } from './pages/V3RecommendationsPage';
import { useAuth } from './auth/AuthProvider';
import { mockApiEnabled, mockLiveEnabled } from './api/client';
import { useMockLiveSimulation } from './api/useMockLiveSimulation';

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

export default function App() {
  const auth = useAuth();
  const [page, setPage] = useState<Page>('fleet');
  useMockLiveSimulation();

  if (!auth.ready) {
    return <main className="boot-screen">Starting console...</main>;
  }

  if (!auth.authenticated || !auth.token) {
    return (
      <main className="boot-screen">
        <h1>Cold Chain Console</h1>
        {auth.error ? <p className="auth-error">{auth.error}</p> : null}
        <button className="primary-button" onClick={auth.login}>
          Sign in
        </button>
      </main>
    );
  }

  return (
    <div className="app-shell">
      <TopBar
        operatorName={auth.operatorName}
        mockAuth={auth.mockAuth}
        mockApi={mockApiEnabled}
        mockLive={mockLiveEnabled}
        onLogout={auth.logout}
      />
      <div className="workspace">
        <NavRail activePage={page} onSelect={setPage} />
        {page === 'fleet' ? <FleetViewPage token={auth.token} /> : null}
        {page === 'alerts' ? <AlertsPage token={auth.token} /> : null}
        {page === 'agent' ? <AgentDecisionsPage token={auth.token} /> : null}
        {page === 'analytics' ? <AnalyticsPage token={auth.token} /> : null}
        {page === 'domain-context' ? <DomainContextPage token={auth.token} /> : null}
        {page === 'v3-digital-twin' ? <V3DigitalTwinPage token={auth.token} /> : null}
        {page === 'v3-predictions' ? <V3PredictionsPage token={auth.token} /> : null}
        {page === 'v3-recommendations' ? <V3RecommendationsPage token={auth.token} /> : null}
        {page === 'copilot' ? <CopilotPage token={auth.token} /> : null}
        {page === 'kill-switch' ? <KillSwitchPage token={auth.token} /> : null}
      </div>
    </div>
  );
}
