import { ActivatedRouteSnapshot, Router } from '@angular/router';

function deepest(route: ActivatedRouteSnapshot): ActivatedRouteSnapshot {
  return route.firstChild ? deepest(route.firstChild) : route;
}

export function currentPath(): string {
  return window.location.pathname + window.location.search;
}

export function redirectToLoginIfProtected(
  router: Router,
  login: (path: string) => Promise<void>,
): void {
  const route = deepest(router.routerState.snapshot.root);
  if (route.data['requiresAuth']) {
    void login(router.url);
  }
}
