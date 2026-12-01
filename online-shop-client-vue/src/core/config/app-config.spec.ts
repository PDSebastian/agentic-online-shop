import { afterEach, describe, expect, it, vi } from 'vitest';
import { getConfig, isAppConfig, loadConfig } from './app-config';

const valid = {
  apiUrl: 'http://localhost:8080',
  aiUrl: 'http://localhost:8081',
  keycloakUrl: 'http://localhost:8180',
  realm: 'online-shop',
  clientId: 'online-shop-client',
};

function stubFetch(response: Response | Error) {
  vi.stubGlobal(
    'fetch',
    vi.fn(async () => {
      if (response instanceof Error) {
        throw response;
      }
      return response;
    }),
  );
}

describe('isAppConfig', () => {
  it('acceptă cele cinci chei text nevide', () => {
    // Arrange
    const value = { ...valid };

    // Act
    const result = isAppConfig(value);

    // Assert
    expect(result).toBe(true);
  });

  it('respinge o cheie lipsă sau goală', () => {
    // Arrange
    const missing = { ...valid, realm: undefined };
    const empty = { ...valid, apiUrl: '' };

    // Act + Assert
    expect(isAppConfig(missing)).toBe(false);
    expect(isAppConfig(empty)).toBe(false);
    expect(isAppConfig(null)).toBe(false);
  });
});

describe('loadConfig', () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('citește config.json și îl pune la dispoziție', async () => {
    // Arrange
    stubFetch(new Response(JSON.stringify(valid)));

    // Act
    const config = await loadConfig();

    // Assert
    expect(config).toEqual(valid);
    expect(getConfig()).toEqual(valid);
  });

  it('dă mesaj clar când fișierul lipsește', async () => {
    // Arrange
    stubFetch(new Response('', { status: 404 }));

    // Act + Assert
    await expect(loadConfig()).rejects.toThrow('Nu am putut încărca config.json (404).');
  });

  it('dă mesaj clar când fișierul e invalid', async () => {
    // Arrange
    stubFetch(new Response(JSON.stringify({ apiUrl: 'x' })));

    // Act + Assert
    await expect(loadConfig()).rejects.toThrow('config.json este invalid');
  });

  it('dă mesaj clar când răspunsul nu e JSON', async () => {
    // Arrange
    stubFetch(new Response('<html></html>'));

    // Act + Assert
    await expect(loadConfig()).rejects.toThrow('config.json este invalid');
  });
});
