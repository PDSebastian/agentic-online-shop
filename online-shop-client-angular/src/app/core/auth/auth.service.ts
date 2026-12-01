import { Signal } from '@angular/core';
import { User } from '../../features/auth/auth.types';

export abstract class AuthService {
  abstract readonly authenticated: Signal<boolean>;
  abstract readonly user: Signal<User | null>;
  abstract readonly profileError: Signal<string | null>;
  abstract readonly authFailed: Signal<boolean>;

  abstract init(): Promise<void>;
  abstract getToken(): Promise<string | null>;
  abstract login(path?: string): Promise<void>;
  abstract register(path?: string): Promise<void>;
  abstract logout(): Promise<void>;

  can(authority: string): boolean {
    return this.user()?.authorities.includes(authority) ?? false;
  }
}
