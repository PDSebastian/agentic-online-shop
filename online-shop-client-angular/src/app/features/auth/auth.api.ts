import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AppConfig } from '../../core/config/app-config';
import { User } from './auth.types';

@Injectable({ providedIn: 'root' })
export class AuthApi {
  private readonly http = inject(HttpClient);
  private readonly config = inject(AppConfig);

  getMe(): Observable<User> {
    return this.http.get<User>(`${this.config.apiUrl}/api/users/me`);
  }
}
