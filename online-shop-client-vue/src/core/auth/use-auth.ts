import { computed, ref, type ComputedRef } from 'vue';
import { errorMessage } from '@/core/api/api-error';
import { setTokenProvider } from '@/core/api/http';
import type { AppConfigValues } from '@/core/config/app-config';
import { getMe } from '@/features/auth/auth.api';
import type { User } from '@/features/auth/auth.types';
import { createAuthClient, type AuthClient } from '@/core/auth/auth-client';
import { hasCallbackParams, stripCallbackParams } from '@/core/auth/callback';

const authenticated = ref(false);
const user = ref<User | null>(null);
const profileError = ref<string | null>(null);
const authFailed = ref(false);

let client: AuthClient | null = null;

const sessionLostListeners: (() => void)[] = [];

function currentPath(): string {
  return window.location.pathname + window.location.search;
}

function clearSession(): void {
  authenticated.value = false;
  user.value = null;
  sessionLostListeners.forEach((listener) => listener());
}

function onSessionLost(listener: () => void): void {
  sessionLostListeners.push(listener);
}

async function loadProfile(): Promise<void> {
  try {
    user.value = await getMe();
  } catch (error) {
    profileError.value = `Nu am putut încărca profilul: ${errorMessage(error)}`;
  }
}

async function init(config: AppConfigValues): Promise<void> {
  client = createAuthClient(config, clearSession);
  setTokenProvider(() => client?.getToken() ?? Promise.resolve(null));
  const returning = hasCallbackParams(new URL(window.location.href));
  try {
    authenticated.value = await client.init();
  } catch (error) {
    if (!returning) {
      throw error;
    }
    authenticated.value = false;
  }
  if (returning) {
    window.history.replaceState(null, '', stripCallbackParams(new URL(window.location.href)));
    authFailed.value = !authenticated.value;
  }
  if (authenticated.value) {
    await loadProfile();
  }
}

async function login(path = currentPath()): Promise<void> {
  await client?.login(path);
}

async function register(path = currentPath()): Promise<void> {
  await client?.register(path);
}

async function logout(): Promise<void> {
  await client?.logout();
}

function can(authority: string): boolean {
  return user.value?.authorities.includes(authority) ?? false;
}

export interface Auth {
  readonly authenticated: ComputedRef<boolean>;
  readonly user: ComputedRef<User | null>;
  readonly profileError: ComputedRef<string | null>;
  readonly authFailed: ComputedRef<boolean>;
  init(config: AppConfigValues): Promise<void>;
  login(path?: string): Promise<void>;
  register(path?: string): Promise<void>;
  logout(): Promise<void>;
  can(authority: string): boolean;
  onSessionLost(listener: () => void): void;
}

const exposed: Auth = {
  authenticated: computed(() => authenticated.value),
  user: computed(() => user.value),
  profileError: computed(() => profileError.value),
  authFailed: computed(() => authFailed.value),
  init,
  login,
  register,
  logout,
  can,
  onSessionLost,
};

export function useAuth(): Auth {
  return exposed;
}
