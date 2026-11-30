import { afterEach, describe, expect, it, vi } from 'vitest'
import { ApiError, api } from './http'

function mockFetch(status: number, body: unknown, contentType = 'application/json') {
  const fetchMock = vi.fn().mockResolvedValue(
    new Response(body === undefined ? null : JSON.stringify(body), {
      status,
      headers: { 'Content-Type': contentType },
    }),
  )
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('api client', () => {
  it('returns parsed JSON on success', async () => {
    mockFetch(200, { id: 1 })
    await expect(api.get<{ id: number }>('/api/things/1')).resolves.toEqual({ id: 1 })
  })

  it('sends JSON bodies and passes the abort signal through', async () => {
    const fetchMock = mockFetch(201, { id: 2 })
    const controller = new AbortController()

    await api.post('/api/things', { name: 'x' }, controller.signal)

    const [, init] = fetchMock.mock.calls[0]!
    expect(init.method).toBe('POST')
    expect(init.body).toBe('{"name":"x"}')
    expect(init.headers['Content-Type']).toBe('application/json')
    expect(init.signal).toBe(controller.signal)
  })

  it('turns problem responses into ApiError with field errors and request id', async () => {
    mockFetch(
      400,
      {
        title: 'Bad Request',
        detail: 'Validation failed',
        errors: { name: 'must not be blank' },
        requestId: 'abc-123',
      },
      'application/problem+json',
    )

    const error = await api.post('/api/things', {}).catch((e: unknown) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect((error as ApiError).status).toBe(400)
    expect((error as ApiError).message).toBe('Validation failed')
    expect((error as ApiError).fieldErrors).toEqual({ name: 'must not be blank' })
    expect((error as ApiError).requestId).toBe('abc-123')
  })

  it('still throws ApiError when the error body is not JSON', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(new Response('<html>Bad Gateway</html>', { status: 502 })),
    )

    const error = await api.get('/api/things').catch((e: unknown) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect((error as ApiError).status).toBe(502)
  })

  it('falls back to a status message when the error body is not JSON and statusText is empty', async () => {
    vi.stubGlobal(
      'fetch',
      vi
        .fn()
        .mockResolvedValue(
          new Response('<html>Bad Gateway</html>', { status: 502, statusText: '' }),
        ),
    )

    const error = await api.get('/api/things').catch((e: unknown) => e)

    expect((error as ApiError).message).toBe('Request failed with status 502')
  })

  it('ignores a JSON error body that is not an object', async () => {
    mockFetch(500, 'oops')

    const error = await api.get('/api/things').catch((e: unknown) => e)

    expect((error as ApiError).problem).toEqual({ status: 500 })
    expect((error as ApiError).message).toBe('Request failed with status 500')
  })
})
