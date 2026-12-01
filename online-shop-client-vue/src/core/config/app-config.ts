export interface AppConfigValues {
  apiUrl: string;
  aiUrl: string;
  keycloakUrl: string;
  realm: string;
  clientId: string;
}

const KEYS: (keyof AppConfigValues)[] = ['apiUrl', 'aiUrl', 'keycloakUrl', 'realm', 'clientId'];

let current: AppConfigValues | null = null;

export function isAppConfig(value: unknown): value is AppConfigValues {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const record = value as Record<string, unknown>;
  return KEYS.every((key) => typeof record[key] === 'string' && record[key] !== '');
}

export async function loadConfig(): Promise<AppConfigValues> {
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
  current = body;
  return body;
}

export function getConfig(): AppConfigValues {
  if (current === null) {
    throw new Error('Configurarea nu a fost încărcată.');
  }
  return current;
}
