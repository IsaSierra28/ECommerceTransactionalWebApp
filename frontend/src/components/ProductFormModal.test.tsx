import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import ProductFormModal from './ProductFormModal'
import * as api from '../services/api'
import type { Category } from '../types'

vi.mock('../services/api', async (importOriginal) => {
  const original = await importOriginal<typeof import('../services/api')>()
  return { ...original, createProduct: vi.fn(), updateProduct: vi.fn() }
})

const categories: Category[] = [{ id: 1, name: 'Electronics', description: null }]

function renderForm(onSaved = vi.fn()) {
  render(<ProductFormModal product={null} categories={categories} vendors={[]} isAdmin={false}
                           onClose={vi.fn()} onSaved={onSaved} />)
  return onSaved
}

describe('ProductFormModal', () => {
  beforeEach(() => {
    vi.mocked(api.createProduct).mockReset()
  })

  it('shows the validation messages and does not call the API with empty fields', async () => {
    renderForm()
    await userEvent.click(screen.getByRole('button', { name: 'Save' }))

    expect(screen.getByText('Category is required')).toBeInTheDocument()
    expect(screen.getByText('SKU is required')).toBeInTheDocument()
    expect(screen.getByText('Product name is required')).toBeInTheDocument()
    expect(screen.getByText('Price is required')).toBeInTheDocument()
    expect(api.createProduct).not.toHaveBeenCalled()
  })

  it('rejects a negative price', async () => {
    renderForm()
    await userEvent.type(screen.getByLabelText('Price ($)'), '-5')
    await userEvent.click(screen.getByRole('button', { name: 'Save' }))

    expect(screen.getByText('Price must be a valid number with at most 2 decimals')).toBeInTheDocument()
  })

  it('sends a valid product to the API with numbers', async () => {
    vi.mocked(api.createProduct).mockResolvedValue({} as never)
    const onSaved = renderForm()

    await userEvent.selectOptions(screen.getByLabelText('Category'), '1')
    await userEvent.type(screen.getByLabelText('SKU'), 'TS-TEST-001')
    await userEvent.type(screen.getByLabelText('Product name'), 'Test product')
    await userEvent.type(screen.getByLabelText('Price ($)'), '19.99')
    await userEvent.type(screen.getByLabelText('Quantity in stock'), '5')
    await userEvent.click(screen.getByRole('button', { name: 'Save' }))

    expect(api.createProduct).toHaveBeenCalledWith(expect.objectContaining({
      categoryId: 1, sku: 'TS-TEST-001', name: 'Test product', price: 19.99, quantity: 5,
    }))
    expect(onSaved).toHaveBeenCalled()
  })

  it('shows the error of the backend (for example a duplicated SKU)', async () => {
    vi.mocked(api.createProduct).mockRejectedValue(new api.ApiException({
      status: 409, error: 'Conflict', message: "A product with SKU 'TS-KEY-001' already exists", fieldErrors: null,
    }))
    renderForm()

    await userEvent.selectOptions(screen.getByLabelText('Category'), '1')
    await userEvent.type(screen.getByLabelText('SKU'), 'TS-KEY-001')
    await userEvent.type(screen.getByLabelText('Product name'), 'Copy')
    await userEvent.type(screen.getByLabelText('Price ($)'), '10')
    await userEvent.type(screen.getByLabelText('Quantity in stock'), '1')
    await userEvent.click(screen.getByRole('button', { name: 'Save' }))

    expect(await screen.findByText("A product with SKU 'TS-KEY-001' already exists")).toBeInTheDocument()
  })
})
