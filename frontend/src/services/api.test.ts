import { afterEach, describe, expect, it, vi } from 'vitest'
import { ApiException, getProducts, placeOrder } from './api'
import type { OrderRequest } from '../types'

// Tests of the API error handling. fetch is replaced by a fake function, so no server is needed.

function mockFetch(status: number, body: unknown) {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue({
    ok: status >= 200 && status < 300,
    status,
    statusText: 'Error',
    json: () => Promise.resolve(body),
  }))
}

const order: OrderRequest = {
  addressId: 1,
  items: [{ productId: 3, quantity: 5 }],
  payment: { method: 'CREDIT_CARD', amount: 799.95 },
}

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('api service', () => {
  it('returns the data when the request works', async () => {
    mockFetch(200, [{ id: 1, name: 'Wireless Keyboard' }])
    const products = await getProducts()
    expect(products[0].name).toBe('Wireless Keyboard')
  })

  it('throws an ApiException with the message of the backend (409 rollback)', async () => {
    mockFetch(409, {
      status: 409, error: 'Conflict', fieldErrors: null,
      message: "Insufficient inventory for '24 inch Monitor': requested 5, available 3",
    })

    const error = await placeOrder(order).catch((e) => e)
    expect(error).toBeInstanceOf(ApiException)
    expect(error.status).toBe(409)
    expect(error.message).toContain('Insufficient inventory')
  })

  it('keeps the field errors of a 400 response', async () => {
    mockFetch(400, { status: 400, error: 'Bad Request', message: 'Invalid input', fieldErrors: { price: 'Price must be greater than 0' } })

    const error = await getProducts().catch((e) => e)
    expect(error.status).toBe(400)
    expect(error.fieldErrors.price).toBe('Price must be greater than 0')
  })

  it('shows a clear message when the backend is not running', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))

    const error = await getProducts().catch((e) => e)
    expect(error.status).toBe(0)
    expect(error.message).toContain('Cannot connect to the server')
  })
})
