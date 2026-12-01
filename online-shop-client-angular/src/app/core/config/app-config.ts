import { Injectable } from '@angular/core';

export interface AppConfigValues {
  apiUrl: string;
  aiUrl: string;
  keycloakUrl: string;
  realm: string;
  clientId: string;
}

const KEYS: (keyof AppConfigValues)[] = ['apiUrl', 'aiUrl', 'keycloakUrl', 'realm', 'clientId'];

export function isAppConfig(value: unknown): value is AppConfigValues {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const record = value as Record<string, unknown>;
  return KEYS.every((key) => typeof record[key] === 'string' && record[key] !== '');
}

@Injectable({ providedIn: 'root' })
export class AppConfig implements AppConfigValues {
  apiUrl = '';
  aiUrl = '';
  keycloakUrl = '';
  realm = '';
  clientId = '';

  async load(): Promise<void> {
    let response: Response;
    try {
      response = await fetch('/config.json', { cache: 'no-store' });
    } catch {
      throw new Error('Nu am putut încărca config.json.');
    }
    if (!response.ok) {
      throw new Error(`Nu am putut încărca config.json (${response.status}).`);
    }
    const body: unknown = await response.json().catch(() => null);
    if (!isAppConfig(body)) {
      throw new Error(`config.json este invalid: trebuie să conțină ${KEYS.join(', ')}.`);
    }
    Object.assign(this, body);
  }
}
