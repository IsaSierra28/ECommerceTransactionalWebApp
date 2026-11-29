// Adds matchers like toBeInTheDocument() to the tests
import '@testing-library/jest-dom/vitest'
import { afterEach } from 'vitest'
import { cleanup } from '@testing-library/react'

// Remove the rendered components after each test
afterEach(() => {
  cleanup()
})
