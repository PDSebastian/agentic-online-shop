import { getConfig } from '@/lib/config'
import type { AuthClient } from './types'

export const MOCK_SESSION_KEY = 'e2e-session'
export const REAL_KEYCLOAK_KEY = 'e2e-real-keycloak'

let signedIn = false
const sessionLostListeners = new Set<() => void>()

function realmUrl(endpoint: string, redirectUri: string): string {
  const config = getConfig()
  const query = new URLSearchParams({ client_id: config.clientId, redirect_uri: redirectUri })
  return `${config.keycloakUrl}/realms/${config.realm}/protocol/openid-connect/${endpoint}?${query}`
}

export const mockClient: AuthClient = {
  async init() {
    signedIn = sessionStorage.getItem(MOCK_SESSION_KEY) !== null
    return signedIn
  },

  async login(redirectUri) {
    window.location.assign(realmUrl('auth', redirectUri))
  },

  async register(redirectUri) {
    window.location.assign(realmUrl('registrations', redirectUri))
  },

  async logout(redirectUri) {
    sessionStorage.removeItem(MOCK_SESSION_KEY)
    window.location.assign(redirectUri)
  },

  async getToken() {
    if (sessionStorage.getItem(MOCK_SESSION_KEY) !== null) {
      return 'fake-token'
    }
    if (signedIn) {
      signedIn = false
      sessionLostListeners.forEach((listener) => listener())
    }
    return null
  },

  onSessionLost(listener) {
    sessionLostListeners.add(listener)
    return () => {
      sessionLostListeners.delete(listener)
    }
  },
}
