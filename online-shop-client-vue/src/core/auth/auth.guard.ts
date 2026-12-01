import type { NavigationGuard } from 'vue-router';
import type { User } from '@/features/auth/auth.types';

export interface GuardAuth {
  readonly authenticated: { readonly value: boolean };
  readonly user: { readonly value: User | null };
  readonly authFailed: { readonly value: boolean };
  login(path?: string): Promise<void>;
  can(authority: string): boolean;
}

export function authGuard(auth: GuardAuth, authority?: string): NavigationGuard {
  return async (to) => {
    if (!auth.authenticated.value) {
      if (auth.authFailed.value) {
        return false;
      }
      await auth.login(to.fullPath);
      return false;
    }
    if (!auth.user.value) {
      return '/';
    }
    if (authority && !auth.can(authority)) {
      return '/forbidden';
    }
    return true;
  };
}
