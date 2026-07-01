import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';

function keycloakMock(overrides: Record<string, unknown> = {}) {
  return {
    authenticated: true,
    token: 'real-keycloak-token',
    tokenParsed: {
      preferred_username: 'operator-keycloak'
    },
    init: vi.fn().mockResolvedValue(true),
    updateToken: vi.fn().mockResolvedValue(true),
    login: vi.fn(),
    logout: vi.fn(),
    ...overrides
  };
}

describe('AuthProvider', () => {
  afterEach(() => {
    vi.clearAllMocks();
    vi.resetModules();
    vi.unstubAllEnvs();
  });

  it('uses mock local operator auth without initializing or redirecting to Keycloak', async () => {
    vi.stubEnv('VITE_AUTH_MODE', 'mock');
    const keycloak = keycloakMock();
    vi.doMock('./keycloak', () => ({ keycloak }));
    const { AuthProvider, useAuth } = await import('./AuthProvider');

    function Probe() {
      const auth = useAuth();
      return (
        <div>
          <span>{auth.ready ? 'ready' : 'not-ready'}</span>
          <span>{auth.authenticated ? 'authenticated' : 'anonymous'}</span>
          <span>{auth.token}</span>
          <span>{auth.operatorName}</span>
          <span>{auth.mockAuth ? 'mock-auth' : 'keycloak-auth'}</span>
          <button onClick={auth.login}>Login</button>
          <button onClick={auth.logout}>Logout</button>
        </div>
      );
    }

    const user = userEvent.setup();
    render(
      <AuthProvider>
        <Probe />
      </AuthProvider>
    );

    expect(await screen.findByText('ready')).toBeInTheDocument();
    expect(screen.getByText('authenticated')).toBeInTheDocument();
    expect(screen.getByText('mock-local-dev-token')).toBeInTheDocument();
    expect(screen.getByText('Mock Local Operator')).toBeInTheDocument();
    expect(screen.getByText('mock-auth')).toBeInTheDocument();

    await user.click(screen.getByText('Login'));
    await user.click(screen.getByText('Logout'));

    expect(keycloak.init).not.toHaveBeenCalled();
    expect(keycloak.login).not.toHaveBeenCalled();
    expect(keycloak.logout).not.toHaveBeenCalled();
  });

  it('keeps the default Keycloak check-sso auth path when mock mode is not enabled', async () => {
    vi.stubEnv('VITE_AUTH_MODE', 'keycloak');
    const keycloak = keycloakMock();
    vi.doMock('./keycloak', () => ({ keycloak }));
    const { AuthProvider, useAuth } = await import('./AuthProvider');

    function Probe() {
      const auth = useAuth();
      return (
        <div>
          <span>{auth.ready ? 'ready' : 'not-ready'}</span>
          <span>{auth.token}</span>
          <span>{auth.operatorName}</span>
          <span>{auth.mockAuth ? 'mock-auth' : 'keycloak-auth'}</span>
          <button onClick={auth.login}>Login</button>
          <button onClick={auth.logout}>Logout</button>
        </div>
      );
    }

    const user = userEvent.setup();
    render(
      <AuthProvider>
        <Probe />
      </AuthProvider>
    );

    expect(await screen.findByText('ready')).toBeInTheDocument();
    expect(screen.getByText('real-keycloak-token')).toBeInTheDocument();
    expect(screen.getByText('operator-keycloak')).toBeInTheDocument();
    expect(screen.getByText('keycloak-auth')).toBeInTheDocument();

    await user.click(screen.getByText('Login'));
    await user.click(screen.getByText('Logout'));

    await waitFor(() => {
      expect(keycloak.init).toHaveBeenCalledWith({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        checkLoginIframe: false
      });
    });
    expect(keycloak.login).toHaveBeenCalledWith({ redirectUri: `${window.location.origin}/` });
    expect(keycloak.logout).toHaveBeenCalledWith({ redirectUri: window.location.origin });
  });
});
