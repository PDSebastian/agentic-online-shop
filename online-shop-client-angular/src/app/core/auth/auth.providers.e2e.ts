import { Provider, inject } from '@angular/core';
import { AuthService } from './auth.service';
import { FakeAuthService } from './fake-auth.service';
import { KeycloakAuthService } from './keycloak-auth.service';

export const REAL_KEYCLOAK_KEY = 'e2e-real-keycloak';

export const authProviders: Provider[] = [
  FakeAuthService,
  KeycloakAuthService,
  {
    provide: AuthService,
    useFactory: (): AuthService => {
      if (sessionStorage.getItem(REAL_KEYCLOAK_KEY) === null) {
        return inject(FakeAuthService);
      }
      return inject(KeycloakAuthService);
    },
  },
];
