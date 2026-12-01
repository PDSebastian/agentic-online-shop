import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { errorMessage, isApiError, request } from './api'
import { loadConfig } from './config'

const getToken = vi.hoisted(() => vi.fn<() => Promise<string | null>>())

vi.mock('@/features/auth/authClient', () => ({ authClient: { getToken } }))

const config = {
  apiUrl: 'http://api.test',
  aiUrl: 'http://ai.test',
  keycloakUrl: 'http://kc.test',
  realm: 'online-shop',
  clientId: 'online-shop-client',
}

function respond(status: number, body: unknown): Response {
  return new Response(body === null ? null : JSON.stringify(body), { status })
}

describe('request', () => {
  const fetchMock = vi.fn<typeof fetch>()

  beforeEach(async () => {
    fetchMock.mockReset()
    getToken.mockReset()
    getToken.mockResolvedValue(null)
    vi.stubGlobal('fetch', fetchMock)
    fetchMock.mockResolvedValueOnce(respond(200, config))
    await loadConfig()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('pune tokenul pe cerere când există', async () => {
    // Arrange
    getToken.mockResolvedValue('abc')
    fetchMock.mockResolvedValueOnce(respond(200, []))

    // Act
    await request('/api/orders')

    // Assert
    expect(fetchMock.mock.calls[1]?.[0]).toBe('http://api.test/api/orders')
    expect(fetchMock.mock.calls[1]?.[1]?.headers).toEqual({ Authorization: 'Bearer abc' })
  })

  it('nu pune antet de autorizare fără token', async () => {
    // Arrange
    fetchMock.mockResolvedValueOnce(respond(200, []))

    // Act
    await request('/api/categories')

    // Assert
    expect(fetchMock.mock.calls[1]?.[1]?.headers).toEqual({})
  })

  it('trimite corpul ca JSON și folosește adresa serviciului AI', async () => {
    // Arrange
    fetchMock.mockResolvedValueOnce(respond(200, { answer: 'da', sources: [] }))

    // Act
    await request('/api/assistant/ask', { method: 'POST', body: { question: 'x' }, baseUrl: 'ai' })

    // Assert
    const [url, init] = fetchMock.mock.calls[1] ?? []
    expect(url).toBe('http://ai.test/api/assistant/ask')
    expect(init?.method).toBe('POST')
    expect(init?.body).toBe('{"question":"x"}')
    expect(init?.headers).toEqual({ 'Content-Type': 'application/json' })
  })

  it('transformă un 409 în eroare cu detail', async () => {
    // Arrange
    fetchMock.mockResolvedValueOnce(respond(409, { detail: 'Insufficient stock' }))

    // Act
    const result = request('/api/orders', { method: 'POST' })

    // Assert
    await expect(result).rejects.toMatchObject({ status: 409, detail: 'Insufficient stock' })
  })

  it('păstrează erorile pe câmpuri la validare', async () => {
    // Arrange
    fetchMock.mockResolvedValueOnce(
      respond(400, { detail: 'Validation failed', errors: { name: 'must not be blank' } }),
    )

    // Act
    const error = await request('/api/products', { method: 'POST', body: {} }).catch(
      (e: unknown) => e,
    )

    // Assert
    expect(isApiError(error)).toBe(true)
    expect(error).toMatchObject({ status: 400, errors: { name: 'must not be blank' } })
  })

  it('întoarce nimic la 204 și mesaj implicit când rețeaua pică', async () => {
    // Arrange
    fetchMock.mockResolvedValueOnce(respond(204, null))
    fetchMock.mockRejectedValueOnce(new TypeError('Failed to fetch'))

    // Act
    const deleted = await request('/api/products/1', { method: 'DELETE' })

    // Assert
    expect(deleted).toBeUndefined()
    await expect(request('/api/cart')).rejects.toMatchObject({
      status: 0,
      detail: 'Serverul nu răspunde.',
    })
  })
})

describe('errorMessage', () => {
  it('întoarce detail pentru erorile API și un mesaj general pentru restul', () => {
    // Arrange
    const apiError = Object.assign(new Error('x'), { status: 409, detail: 'Conflict', errors: {} })

    // Act + Assert
    expect(errorMessage(apiError)).toBe('Conflict')
    expect(errorMessage(new Error('altceva'))).toBe('A apărut o eroare neașteptată.')
  })
})
