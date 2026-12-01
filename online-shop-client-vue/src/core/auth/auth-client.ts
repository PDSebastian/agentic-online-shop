import Keycloak from 'keycloak-js';
import type { AppConfigValues } from '@/core/config/app-config';

export const MIN_VALIDITY_SECONDS = 30;

export interface AuthClient {
  init(): Promise<boolean>;
  getToken(): Promise<string | null>;
  login(path: string): Promise<void>;
  register(path: string): Promise<void>;
  logout(): Promise<void>;
}

export function createAuthClient(config: AppConfigValues, onSessionLost: () => void): AuthClient {
  const keycloak = new Keycloak({
    url: config.keycloakUrl,
    realm: config.realm,
    clientId: config.clientId,
  });

  keycloak.onTokenExpired = () => {
    keycloak.updateToken(MIN_VALIDITY_SECONDS).catch(onSessionLost);
  };

  return {
    init: () =>
      keycloak.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
        checkLoginIframe: false,
      }),

    async getToken() {
      if (!keycloak.authenticated) {
        return null;
      }
      try {
        await keycloak.updateToken(MIN_VALIDITY_SECONDS);
      } catch {
        onSessionLost();
        return null;
      }
      return keycloak.token ?? null;
    },

    login: (path) => keycloak.login({ redirectUri: `${window.location.origin}${path}` }),
    register: (path) => keycloak.register({ redirectUri: `${window.location.origin}${path}` }),
    logout: () => keycloak.logout({ redirectUri: `${window.location.origin}/` }),
  };
}
