import { Provider } from '@angular/core';
import { AuthService } from './auth.service';
import { KeycloakAuthService } from './keycloak-auth.service';

export const authProviders: Provider[] = [{ provide: AuthService, useClass: KeycloakAuthService }];
