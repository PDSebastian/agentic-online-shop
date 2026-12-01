import { Injectable, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import Keycloak from 'keycloak-js';
import { AuthApi } from '../../features/auth/auth.api';
import { User } from '../../features/auth/auth.types';
import { errorMessage } from '../api/api-error';
import { AppConfig } from '../config/app-config';
import { AuthService } from './auth.service';
import { hasCallbackParams, stripCallbackParams } from './callback';
import { currentPath, redirectToLoginIfProtected } from './session-lost';

const MIN_VALIDITY_SECONDS = 30;

@Injectable()
export class KeycloakAuthService extends AuthService {
  private readonly config = inject(AppConfig);
  private readonly authApi = inject(AuthApi);
  private readonly router = inject(Router);
  private keycloak?: Keycloak;
  private failedPath: string | null = null;

  readonly authenticated = signal(false);
  readonly user = signal<User | null>(null);
  readonly profileError = signal<string | null>(null);
  readonly authFailed = signal(false);

  async init(): Promise<void> {
    const keycloak = new Keycloak({
      url: this.config.keycloakUrl,
      realm: this.config.realm,
      clientId: this.config.clientId,
    });
    this.keycloak = keycloak;

    keycloak.onTokenExpired = () => {
      keycloak.updateToken(MIN_VALIDITY_SECONDS).catch(() => this.clearSession());
    };

    const returning = hasCallbackParams(new URL(window.location.href));
    let authenticated = false;
    try {
      authenticated = await keycloak.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
        checkLoginIframe: false,
      });
    } catch (error) {
      if (!returning) {
        throw error;
      }
    }
    if (returning) {
      window.history.replaceState(null, '', stripCallbackParams(new URL(window.location.href)));
      this.authFailed.set(!authenticated);
      this.failedPath = authenticated ? null : currentPath();
    }
    this.authenticated.set(authenticated);

    if (authenticated) {
      await this.loadProfile();
    }
  }

  async getToken(): Promise<string | null> {
    const keycloak = this.keycloak;
    if (!keycloak?.authenticated) {
      return null;
    }
    try {
      await keycloak.updateToken(MIN_VALIDITY_SECONDS);
    } catch {
      this.clearSession();
      return null;
    }
    return keycloak.token ?? null;
  }

  async login(path = this.failedPath ?? currentPath()): Promise<void> {
    await this.keycloak?.login({ redirectUri: `${window.location.origin}${path}` });
  }

  async register(path = currentPath()): Promise<void> {
    await this.keycloak?.register({ redirectUri: `${window.location.origin}${path}` });
  }

  async logout(): Promise<void> {
    await this.keycloak?.logout({ redirectUri: `${window.location.origin}/` });
  }

  private async loadProfile(): Promise<void> {
    try {
      this.user.set(await firstValueFrom(this.authApi.getMe()));
    } catch (error) {
      this.profileError.set(`Nu am putut încărca profilul: ${errorMessage(error)}`);
    }
  }

  private clearSession(): void {
    this.authenticated.set(false);
    this.user.set(null);
    redirectToLoginIfProtected(this.router, (path) => this.login(path));
  }
}
