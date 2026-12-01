import { keycloakClient } from './keycloakClient'
import { REAL_KEYCLOAK_KEY, mockClient } from './mockClient'
import type { AuthClient } from './types'

const useMock =
  import.meta.env.VITE_AUTH_MODE === 'mock' && sessionStorage.getItem(REAL_KEYCLOAK_KEY) === null

export const authClient: AuthClient = useMock ? mockClient : keycloakClient
