import type { AppConfigValues } from '@/core/config/app-config';
import { createAuthClient as createKeycloakClient, type AuthClient } from './auth-client';

export const FAKE_SESSION_KEY = 'e2e-session';
export const REAL_KEYCLOAK_KEY = 'e2e-real-keycloak';

export function createAuthClient(config: AppConfigValues, onSessionLost: () => void): AuthClient {
  if (sessionStorage.getItem(REAL_KEYCLOAK_KEY) !== null) {
    return createKeycloakClient(config, onSessionLost);
  }
  let signedIn = false;

  function realmUrl(endpoint: string, redirectUri: string): string {
    const query = new URLSearchParams({ client_id: config.clientId, redirect_uri: redirectUri });
    return `${config.keycloakUrl}/realms/${config.realm}/protocol/openid-connect/${endpoint}?${query}`;
  }

  return {
    async init() {
      signedIn = sessionStorage.getItem(FAKE_SESSION_KEY) !== null;
      return signedIn;
    },

    async getToken() {
      if (sessionStorage.getItem(FAKE_SESSION_KEY) !== null) {
        return 'fake-token';
      }
      if (signedIn) {
        signedIn = false;
        onSessionLost();
      }
      return null;
    },

    async login(path) {
      window.location.assign(realmUrl('auth', `${window.location.origin}${path}`));
    },

    async register(path) {
      window.location.assign(realmUrl('registrations', `${window.location.origin}${path}`));
    },

    async logout() {
      sessionStorage.removeItem(FAKE_SESSION_KEY);
      window.location.assign('/');
    },
  };
}
