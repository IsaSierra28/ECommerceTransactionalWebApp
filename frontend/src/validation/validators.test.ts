import { describe, expect, it } from 'vitest'
import { hasErrors, validateAccount, validateBuyQuantity, validateLogin, validatePayment, validateProduct } from './validators'
import type { AccountForm, PaymentForm, ProductForm } from './validators'

// Unit tests of the frontend validation rules

const validProduct: ProductForm = {
  vendorId: '1', categoryId: '1', sku: 'TS-KEY-001', name: 'Keyboard',
  description: '', price: '49.99', quantity: '10',
}

const validCard: PaymentForm = {
  method: 'CREDIT_CARD', amount: '49.99', cardHolder: 'Maria Lopez', cardNumber: '4111 1111 1111 1111',
  expiryDate: '12/30', cvv: '123', accountHolder: '', institutionNumber: '', transitNumber: '', accountNumber: '',
}

describe('validateLogin', () => {
  it('requires username and password', () => {
    const errors = validateLogin('', '')
    expect(errors.username).toBe('Username is required')
    expect(errors.password).toBe('Password is required')
  })

  it('accepts a username and a password', () => {
    expect(hasErrors(validateLogin('maria', 'Password123!'))).toBe(false)
  })
})

describe('validateProduct', () => {
  it('accepts a valid product', () => {
    expect(hasErrors(validateProduct(validProduct, true))).toBe(false)
  })

  it('requires the fields and the vendor for an admin', () => {
    const errors = validateProduct({ ...validProduct, vendorId: '', sku: '', name: '', price: '', quantity: '' }, true)
    expect(errors.vendorId).toBe('Vendor is required')
    expect(errors.sku).toBe('SKU is required')
    expect(errors.name).toBe('Product name is required')
    expect(errors.price).toBe('Price is required')
    expect(errors.quantity).toBe('Quantity is required')
  })

  it('does not require the vendor for a vendor user', () => {
    expect(validateProduct({ ...validProduct, vendorId: '' }, false).vendorId).toBeUndefined()
  })

  it('rejects a price of 0, a negative price and more than 2 decimals', () => {
    expect(validateProduct({ ...validProduct, price: '0' }, false).price).toBe('Price must be greater than 0')
    expect(validateProduct({ ...validProduct, price: '-5' }, false).price).toBeDefined()
    expect(validateProduct({ ...validProduct, price: '9.999' }, false).price).toBeDefined()
  })

  it('rejects a negative or decimal quantity', () => {
    expect(validateProduct({ ...validProduct, quantity: '-1' }, false).quantity).toBeDefined()
    expect(validateProduct({ ...validProduct, quantity: '1.5' }, false).quantity).toBeDefined()
  })
})

describe('validateBuyQuantity', () => {
  it('only accepts whole numbers greater than 0', () => {
    expect(validateBuyQuantity('2')).toBeNull()
    expect(validateBuyQuantity('0')).not.toBeNull()
    expect(validateBuyQuantity('abc')).not.toBeNull()
  })
})

describe('validatePayment', () => {
  it('accepts a valid credit card payment', () => {
    expect(hasErrors(validatePayment(validCard))).toBe(false)
  })

  it('rejects wrong credit card data', () => {
    const errors = validatePayment({ ...validCard, cardNumber: '1234', expiryDate: '13/30', cvv: '12', amount: '' })
    expect(errors.cardNumber).toBe('Card number must have 16 digits')
    expect(errors.expiryDate).toBe('Expiry date must have the format MM/YY')
    expect(errors.cvv).toBe('CVV must have 3 digits')
    expect(errors.amount).toBe('Payment amount is required')
  })

  it('rejects an expired card', () => {
    expect(validatePayment({ ...validCard, expiryDate: '01/20' }).expiryDate).toBe('The card is expired')
  })

  it('checks the bank fields for a bank transfer', () => {
    const errors = validatePayment({ ...validCard, method: 'BANK_TRANSFER', institutionNumber: '1', transitNumber: '12' })
    expect(errors.accountHolder).toBe('Account holder is required')
    expect(errors.institutionNumber).toBe('Institution number must have 3 digits')
    expect(errors.transitNumber).toBe('Transit number must have 5 digits')
    expect(errors.accountNumber).toBe('Account number must have 7 to 12 digits')
  })
})

describe('validateAccount', () => {
  const account: AccountForm = {
    username: 'sofia', email: 'sofia@email.com', password: 'Password123!',
    companyName: '', firstName: 'Sofia', lastName: 'Martin', phone: '',
  }

  it('accepts a valid customer', () => {
    expect(hasErrors(validateAccount(account, 'CUSTOMER'))).toBe(false)
  })

  it('rejects a wrong email and a short password', () => {
    const errors = validateAccount({ ...account, email: 'not-an-email', password: '123' }, 'CUSTOMER')
    expect(errors.email).toBe('Email is not valid')
    expect(errors.password).toBe('Password must have at least 8 characters')
  })

  it('does not check username and password when editing', () => {
    const errors = validateAccount({ ...account, username: '', password: '' }, 'CUSTOMER', true)
    expect(hasErrors(errors)).toBe(false)
  })
})
