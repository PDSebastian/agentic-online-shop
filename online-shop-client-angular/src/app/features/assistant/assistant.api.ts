import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AppConfig } from '../../core/config/app-config';
import { AskResponse } from './assistant.types';

@Injectable({ providedIn: 'root' })
export class AssistantApi {
  private readonly http = inject(HttpClient);
  private readonly config = inject(AppConfig);

  ask(question: string): Observable<AskResponse> {
    return this.http.post<AskResponse>(`${this.config.aiUrl}/api/assistant/ask`, { question });
  }
}
