import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { AuthProvider } from '../hooks/useAuth'
import LoginPage from './LoginPage'
import * as api from '../services/api'

// The real API is replaced by fake functions
vi.mock('../services/api', async (importOriginal) => {
  const original = await importOriginal<typeof import('../services/api')>()
  return { ...original, login: vi.fn(), hasCredentials: vi.fn(() => false) }
})

function renderLogin() {
  render(
    <MemoryRouter>
      <AuthProvider>
        <LoginPage />
      </AuthProvider>
    </MemoryRouter>
  )
}

describe('LoginPage', () => {
  beforeEach(() => {
    vi.mocked(api.login).mockReset()
  })

  it('shows the required messages and does not call the API when the fields are empty', async () => {
    renderLogin()
    await userEvent.click(screen.getByRole('button', { name: 'Login' }))

    expect(screen.getByText('Username is required')).toBeInTheDocument()
    expect(screen.getByText('Password is required')).toBeInTheDocument()
    expect(api.login).not.toHaveBeenCalled()
  })

  it('shows a clear message when the password is wrong (401)', async () => {
    vi.mocked(api.login).mockRejectedValue(
      new api.ApiException({ status: 401, error: 'Unauthorized', message: 'You must log in', fieldErrors: null })
    )
    renderLogin()

    await userEvent.type(screen.getByLabelText('Username'), 'maria')
    await userEvent.type(screen.getByLabelText('Password'), 'wrong')
    await userEvent.click(screen.getByRole('button', { name: 'Login' }))

    expect(await screen.findByText('Wrong username or password')).toBeInTheDocument()
    expect(api.login).toHaveBeenCalledWith('maria', 'wrong')
  })
})
