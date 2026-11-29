import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import CheckoutPage from './CheckoutPage'
import * as api from '../services/api'
import type { Order, Product } from '../types'

vi.mock('../services/api', async (importOriginal) => {
  const original = await importOriginal<typeof import('../services/api')>()
  return { ...original, placeOrder: vi.fn(), getMyAddresses: vi.fn() }
})

// The cart has 5 monitors (there are only 3 in stock)
const monitor: Product = {
  id: 3, sku: 'TS-MON-003', name: '24 inch Monitor', description: null, price: 159.99, quantity: 3,
  status: 'IN_STOCK', categoryId: 1, categoryName: 'Electronics', vendorId: 1, vendorName: 'TechStore Inc.',
}
const clearCart = vi.fn()
vi.mock('../hooks/useCart', () => ({
  useCart: () => ({
    items: [{ product: monitor, quantity: 5 }],
    total: 799.95,
    addToCart: vi.fn(),
    removeFromCart: vi.fn(),
    clearCart,
  }),
}))

function renderCheckout() {
  render(<MemoryRouter><CheckoutPage /></MemoryRouter>)
}

async function fillCreditCard(amount: string) {
  await userEvent.type(screen.getByLabelText('Payment amount ($)'), amount)
  await userEvent.type(screen.getByLabelText('Card holder'), 'Maria Lopez')
  await userEvent.type(screen.getByLabelText('Card number'), '4111111111111111')
  await userEvent.type(screen.getByLabelText('Expiry (MM/YY)'), '12/30')
  await userEvent.type(screen.getByLabelText('CVV'), '123')
  await userEvent.click(screen.getByRole('button', { name: /Place order/ }))
}

describe('CheckoutPage', () => {
  beforeEach(() => {
    vi.mocked(api.placeOrder).mockReset()
    clearCart.mockReset()
    vi.mocked(api.getMyAddresses).mockResolvedValue([
      { id: 1, street: '123 Saint-Denis Street', city: 'Montreal', province: 'Quebec', postalCode: 'H2X 1K4', country: 'Canada' },
    ])
  })

  it('shows the order total and a warning when the quantity is more than the stock', async () => {
    renderCheckout()
    expect(screen.getByText('Order total: $799.95')).toBeInTheDocument()
    expect(screen.getByText('Only 3 in stock')).toBeInTheDocument()
  })

  it('validates the payment form before sending the order', async () => {
    renderCheckout()
    await userEvent.click(screen.getByRole('button', { name: /Place order/ }))

    expect(screen.getByText('Payment amount is required')).toBeInTheDocument()
    expect(screen.getByText('Card number must have 16 digits')).toBeInTheDocument()
    expect(api.placeOrder).not.toHaveBeenCalled()
  })

  it('shows the ROLLBACK message when the backend rejects the purchase', async () => {
    vi.mocked(api.placeOrder).mockRejectedValue(new api.ApiException({
      status: 409, error: 'Conflict', fieldErrors: null,
      message: "Insufficient inventory for '24 inch Monitor': requested 5, available 3",
    }))
    renderCheckout()
    await screen.findByText(/123 Saint-Denis Street/)

    await fillCreditCard('799.95')

    expect(await screen.findByText('Purchase rejected (ROLLBACK)')).toBeInTheDocument()
    expect(screen.getByText(/Insufficient inventory/)).toBeInTheDocument()
    expect(clearCart).not.toHaveBeenCalled()
  })

  it('shows the COMMIT message and the invoice when the purchase works', async () => {
    const order: Order = {
      id: 10, orderDate: '2026-11-21T21:26:35', status: 'PAID', total: 799.95, customerId: 1,
      customerName: 'Maria Lopez', shippingAddress: '123 Saint-Denis Street, Montreal',
      items: [{ productId: 3, productName: '24 inch Monitor', quantity: 5, unitPrice: 159.99, lineTotal: 799.95 }],
      invoice: { id: 10, invoiceNumber: 'INV-2026-00010', issueDate: '2026-11-21T21:26:35', total: 799.95, orderId: 10, customerName: 'Maria Lopez' },
      payments: [{ id: 1, paymentMethod: 'CREDIT_CARD', amount: 799.95, paymentDate: '2026-11-21T21:26:35' }],
    }
    vi.mocked(api.placeOrder).mockResolvedValue(order)
    renderCheckout()
    await screen.findByText(/123 Saint-Denis Street/)

    await fillCreditCard('799.95')

    expect(await screen.findByText('Purchase completed (COMMIT)')).toBeInTheDocument()
    expect(screen.getByText('Invoice INV-2026-00010')).toBeInTheDocument()
    expect(clearCart).toHaveBeenCalled()
  })
})
