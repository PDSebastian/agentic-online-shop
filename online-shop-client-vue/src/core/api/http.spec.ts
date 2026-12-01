import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { loadConfig } from '@/core/config/app-config';
import { ApiError } from './api-error';
import { api, buildUrl, setTokenProvider } from './http';

const config = {
  apiUrl: 'http://api.test',
  aiUrl: 'http://ai.test',
  keycloakUrl: 'http://kc.test',
  realm: 'online-shop',
  clientId: 'online-shop-client',
};

function respond(status: number, body: unknown): Response {
  return new Response(body === null ? null : JSON.stringify(body), { status });
}

describe('http', () => {
  const fetchMock = vi.fn<typeof fetch>();

  beforeEach(async () => {
    fetchMock.mockReset();
    vi.stubGlobal('fetch', fetchMock);
    fetchMock.mockResolvedValueOnce(respond(200, config));
    await loadConfig();
    setTokenProvider(async () => null);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('construiește adresa fără parametrii nedefiniți', () => {
    // Arrange
    const query = { page: 0, search: undefined, sort: 'name' };

    // Act
    const url = buildUrl('http://api.test', '/api/products', query);

    // Assert
    expect(url).toBe('http://api.test/api/products?page=0&sort=name');
  });

  it('pune tokenul pe cerere când există', async () => {
    // Arrange
    setTokenProvider(async () => 'abc');
    fetchMock.mockResolvedValueOnce(respond(200, []));

    // Act
    await api.get('/api/orders');

    // Assert
    const init = fetchMock.mock.calls[1]?.[1];
    expect(init?.headers).toEqual({ Authorization: 'Bearer abc' });
  });

  it('nu pune antet de autorizare fără token', async () => {
    // Arrange
    fetchMock.mockResolvedValueOnce(respond(200, []));

    // Act
    await api.get('/api/categories');

    // Assert
    expect(fetchMock.mock.calls[1]?.[1]?.headers).toEqual({});
  });

  it('transformă un 409 în ApiError cu detail', async () => {
    // Arrange
    fetchMock.mockResolvedValueOnce(respond(409, { detail: 'Insufficient stock' }));

    // Act
    const result = api.post('/api/orders');

    // Assert
    await expect(result).rejects.toMatchObject({ status: 409, detail: 'Insufficient stock' });
    await expect(result).rejects.toBeInstanceOf(ApiError);
  });

  it('întoarce null la 204 și mesaj implicit când rețeaua pică', async () => {
    // Arrange
    fetchMock.mockResolvedValueOnce(respond(204, null));
    fetchMock.mockRejectedValueOnce(new TypeError('Failed to fetch'));

    // Act
    const deleted = await api.delete('/api/products/1');

    // Assert
    expect(deleted).toBeNull();
    await expect(api.get('/api/cart')).rejects.toMatchObject({
      status: 0,
      detail: 'Serverul nu răspunde.',
    });
  });
});
