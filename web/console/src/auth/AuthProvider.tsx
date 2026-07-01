import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import type { KeycloakTokenParsed } from 'keycloak-js';
import { keycloak } from './keycloak';

interface AuthState {
  ready: boolean;
  authenticated: boolean;
  token: string | null;
  operatorName: string;
  error: string | null;
  mockAuth: boolean;
  login: () => void;
  logout: () => void;
}

const AuthContext = createContext<AuthState | null>(null);
let initPromise: Promise<boolean> | null = null;
const mockAuthEnabled = (import.meta.env.VITE_AUTH_MODE ?? '').toLowerCase() === 'mock';

function operatorNameFromToken(tokenParsed?: KeycloakTokenParsed): string {
  const preferred = tokenParsed?.preferred_username;
  const name = tokenParsed?.name;
  return typeof preferred === 'string' ? preferred : typeof name === 'string' ? name : 'operator';
}

function initKeycloak(): Promise<boolean> {
  initPromise ??= keycloak.init({
    onLoad: 'check-sso',
    pkceMethod: 'S256',
    checkLoginIframe: false
  });
  return initPromise;
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [ready, setReady] = useState(false);
  const [authenticated, setAuthenticated] = useState(false);
  const [token, setToken] = useState<string | null>(null);
  const [operatorName, setOperatorName] = useState('operator');
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (mockAuthEnabled) {
      setReady(true);
      setAuthenticated(true);
      setToken('mock-local-dev-token');
      setOperatorName('Mock Local Operator');
      setError(null);
      return;
    }

    let mounted = true;

    initKeycloak()
      .then((isAuthenticated) => {
        if (!mounted) {
          return;
        }
        setError(null);
        setAuthenticated(isAuthenticated);
        setToken(keycloak.token ?? null);
        setOperatorName(operatorNameFromToken(keycloak.tokenParsed));
        setReady(true);
      })
      .catch((initError: unknown) => {
        console.error('Keycloak initialization failed', initError);
        if (mounted) {
          setReady(true);
          setAuthenticated(false);
          setToken(null);
          setError(initError instanceof Error ? initError.message : 'Keycloak initialization failed');
        }
      });

    const refresh = window.setInterval(() => {
      if (keycloak.authenticated) {
        keycloak
          .updateToken(30)
          .then(() => {
            if (mounted) {
              setToken(keycloak.token ?? null);
              setOperatorName(operatorNameFromToken(keycloak.tokenParsed));
            }
          })
          .catch((refreshError: unknown) => {
            console.error('Keycloak token refresh failed', refreshError);
            if (mounted) {
              setAuthenticated(false);
              setToken(null);
              setError(refreshError instanceof Error ? refreshError.message : 'Keycloak token refresh failed');
            }
          });
      }
    }, 15_000);

    return () => {
      mounted = false;
      window.clearInterval(refresh);
    };
  }, []);

  const value = useMemo<AuthState>(
    () => ({
      ready,
      authenticated,
      token,
      operatorName,
      error,
      mockAuth: mockAuthEnabled,
      login: () => {
        if (!mockAuthEnabled) {
          keycloak.login({ redirectUri: `${window.location.origin}/` });
        }
      },
      logout: () => {
        if (!mockAuthEnabled) {
          keycloak.logout({ redirectUri: window.location.origin });
        }
      }
    }),
    [authenticated, error, operatorName, ready, token]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return context;
}
