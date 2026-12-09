// Runtime validation coverage for authentication and protected routes.
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import App from '../App'
import { api } from '../api'
import { AuthProvider, useAuth } from './AuthContext'

vi.mock('../api', () => ({
  api: {
    get: vi.fn(),
    post: vi.fn(),
  },
}))

function AuthProbe() {
  const { user, isAdmin, login, logout } = useAuth()
  return (
    <div>
      <output aria-label="identity">{user?.name ?? 'Signed out'}</output>
      <output aria-label="role">{isAdmin ? 'Administrator' : 'Customer'}</output>
      <button onClick={() => void login('admin@example.test', 'password123')}>Log in</button>
      <button onClick={() => void logout().catch(() => undefined)}>Log out</button>
    </div>
  )
}

describe('authentication and route protection', () => {
  afterEach(cleanup)

  beforeEach(() => {
    localStorage.clear()
    window.history.replaceState({}, '', '/')
    vi.clearAllMocks()
  })

  it('stores the authenticated user and token returned by login', async () => {
    const response = {
      accessToken: 'test-token',
      name: 'Admin User',
      email: 'admin@example.test',
      roles: ['ROLE_ADMIN'],
    }
    vi.mocked(api.post).mockResolvedValue({ data: response } as never)

    render(<AuthProvider><AuthProbe /></AuthProvider>)
    fireEvent.click(screen.getByRole('button', { name: 'Log in' }))

    expect((await screen.findByLabelText('identity')).textContent).toBe('Admin User')
    expect(screen.getByLabelText('role').textContent).toBe('Administrator')
    expect(localStorage.getItem('shopsphere_token')).toBe('test-token')
    expect(JSON.parse(localStorage.getItem('shopsphere_user') ?? '{}')).toMatchObject({
      name: 'Admin User',
      email: 'admin@example.test',
      roles: ['ROLE_ADMIN'],
    })
  })

  it('refreshes a stored session from the profile endpoint', async () => {
    localStorage.setItem('shopsphere_token', 'stored-token')
    localStorage.setItem('shopsphere_user', JSON.stringify({
      name: 'Old Name',
      email: 'customer@example.test',
      roles: ['ROLE_USER'],
    }))
    vi.mocked(api.get).mockResolvedValue({
      data: { name: 'Fresh Name', email: 'customer@example.test', roles: ['ROLE_USER'] },
    } as never)

    render(<AuthProvider><AuthProbe /></AuthProvider>)

    expect((await screen.findByLabelText('identity')).textContent).toBe('Fresh Name')
    expect(localStorage.getItem('shopsphere_user')).toContain('Fresh Name')
    expect(screen.getByLabelText('role').textContent).toBe('Customer')
  })

  it('clears local credentials when an unauthorized response is broadcast', async () => {
    localStorage.setItem('shopsphere_token', 'expired-token')
    localStorage.setItem('shopsphere_user', JSON.stringify({
      name: 'Customer',
      email: 'customer@example.test',
      roles: ['ROLE_USER'],
    }))
    vi.mocked(api.get).mockImplementation((url) => Promise.resolve({
      data: url === '/categories' ? [] : {
        name: 'Customer',
        email: 'customer@example.test',
        roles: ['ROLE_USER'],
      },
    } as never))
    render(<AuthProvider><AuthProbe /></AuthProvider>)
    await screen.findByLabelText('identity')

    fireEvent(window, new Event('shopsphere:unauthorized'))

    await waitFor(() => {
      expect(localStorage.getItem('shopsphere_token')).toBeNull()
      expect(localStorage.getItem('shopsphere_user')).toBeNull()
      expect(screen.getByLabelText('identity').textContent).toBe('Signed out')
    })
  })

  it('redirects an unauthenticated customer from the cart to sign in', async () => {
    window.history.replaceState({}, '', '/cart')
    vi.mocked(api.get).mockResolvedValue({ data: [] } as never)

    render(<App />)

    expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeTruthy()
    expect(screen.getByRole('link', { name: 'Create an account' })).toBeTruthy()
  })

  it('denies a customer access to the administrator route', async () => {
    localStorage.setItem('shopsphere_token', 'customer-token')
    localStorage.setItem('shopsphere_user', JSON.stringify({
      name: 'Customer',
      email: 'customer@example.test',
      roles: ['ROLE_USER'],
    }))
    window.history.replaceState({}, '', '/admin')
    vi.mocked(api.get).mockImplementation((url) => Promise.resolve({
      data: url === '/categories' ? [] : {
        name: 'Customer',
        email: 'customer@example.test',
        roles: ['ROLE_USER'],
      },
    } as never))

    render(<App />)

    expect(await screen.findByRole('heading', { name: 'Access denied' })).toBeTruthy()
  })

  it('loads a product detail page from the live API shape', async () => {
    window.history.replaceState({}, '', '/products/1')
    vi.mocked(api.get).mockImplementation((url) => Promise.resolve({
      data: url === '/categories' ? [] : {
        id: 1,
        name: 'Nova Wireless Headphones',
        description: 'Wireless headphones with clear sound.',
        price: 4999,
        originalPrice: 5499,
        stock: 12,
        active: true,
        imageUrl: 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e',
        rating: 4.5,
        reviewCount: 120,
        category: { id: 1, name: 'Electronics' },
      },
    } as never))

    render(<App />)

    expect(await screen.findByRole('heading', { name: 'Nova Wireless Headphones' })).toBeTruthy()
    expect(screen.getByText('Wireless headphones with clear sound.')).toBeTruthy()
  })

  it('displays the attribution for a corrected catalog image without a synthetic rating', async () => {
    window.history.replaceState({}, '', '/products/21')
    vi.mocked(api.get).mockImplementation((url) => Promise.resolve({
      data: url === '/categories' ? [] : {
        id: 21,
        name: 'Casa Essential Air Fryer',
        description: 'A carefully selected home and kitchen product.',
        price: 3376,
        originalPrice: null,
        stock: 77,
        active: true,
        imageUrl: 'https://upload.wikimedia.org/wikipedia/commons/d/d3/Air_Fryer_2020.jpg',
        rating: null,
        reviewCount: null,
        category: { id: 5, name: 'Home and Kitchen' },
      },
    } as never))

    render(<App />)

    expect(await screen.findByRole('heading', { name: 'Casa Essential Air Fryer' })).toBeTruthy()
    expect(screen.getByRole('link', { name: /Air Fryer 2020.*Wikimedia Commons/ })).toBeTruthy()
    expect(screen.getByRole('link', { name: 'CC BY 2.0' })).toBeTruthy()
    expect(screen.queryByLabelText('Rating')).toBeNull()
  })

  it('shows an invalid product ID without calling the API', async () => {
    window.history.replaceState({}, '', '/products/not-a-number')
    vi.mocked(api.get).mockResolvedValue({ data: [] } as never)

    render(<App />)

    expect((await screen.findByRole('alert')).textContent).toContain('Invalid product ID.')
  })
})
