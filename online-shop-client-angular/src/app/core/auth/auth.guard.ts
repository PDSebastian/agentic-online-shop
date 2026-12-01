import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export function authGuard(authority?: string): CanActivateFn {
  return async (_route, state) => {
    const auth = inject(AuthService);
    const router = inject(Router);

    if (!auth.authenticated()) {
      if (auth.authFailed()) {
        return false;
      }
      await auth.login(state.url);
      return false;
    }
    if (!auth.user()) {
      return router.createUrlTree(['/']);
    }
    if (authority && !auth.can(authority)) {
      return router.createUrlTree(['/forbidden']);
    }
    return true;
  };
}
