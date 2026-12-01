import { Injectable, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthApi } from '../../features/auth/auth.api';
import { User } from '../../features/auth/auth.types';
import { errorMessage } from '../api/api-error';
import { AppConfig } from '../config/app-config';
import { AuthService } from './auth.service';
import { currentPath, redirectToLoginIfProtected } from './session-lost';

export const FAKE_SESSION_KEY = 'e2e-session';

@Injectable()
export class FakeAuthService extends AuthService {
  private readonly config = inject(AppConfig);
  private readonly authApi = inject(AuthApi);
  private readonly router = inject(Router);

  readonly authenticated = signal(false);
  readonly user = signal<User | null>(null);
  readonly profileError = signal<string | null>(null);
  readonly authFailed = signal(false);

  async init(): Promise<void> {
    if (sessionStorage.getItem(FAKE_SESSION_KEY) === null) {
      return;
    }
    this.authenticated.set(true);
    try {
      this.user.set(await firstValueFrom(this.authApi.getMe()));
    } catch (error) {
      this.profileError.set(`Nu am putut încărca profilul: ${errorMessage(error)}`);
    }
  }

  async getToken(): Promise<string | null> {
    if (!this.authenticated()) {
      return null;
    }
    if (sessionStorage.getItem(FAKE_SESSION_KEY) === null) {
      this.authenticated.set(false);
      this.user.set(null);
      redirectToLoginIfProtected(this.router, (path) => this.login(path));
      return null;
    }
    return 'fake-token';
  }

  async login(path = currentPath()): Promise<void> {
    window.location.assign(this.realmUrl('auth', `${window.location.origin}${path}`));
  }

  async register(path = currentPath()): Promise<void> {
    window.location.assign(this.realmUrl('registrations', `${window.location.origin}${path}`));
  }

  async logout(): Promise<void> {
    sessionStorage.removeItem(FAKE_SESSION_KEY);
    window.location.assign('/');
  }

  private realmUrl(endpoint: string, redirectUri: string): string {
    const { keycloakUrl, realm, clientId } = this.config;
    const query = new URLSearchParams({ client_id: clientId, redirect_uri: redirectUri });
    return `${keycloakUrl}/realms/${realm}/protocol/openid-connect/${endpoint}?${query}`;
  }
}
