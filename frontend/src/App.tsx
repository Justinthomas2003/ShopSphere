import { useEffect, useState } from 'react'
import type { FormEvent, ReactNode } from 'react'
import { BrowserRouter, Link, Navigate, Route, Routes, useLocation, useNavigate } from 'react-router-dom'
import { Menu, Search, ShoppingCart, User } from 'lucide-react'
import { api, getErrorMessage } from './api'
import { AuthProvider, useAuth } from './auth/AuthContext'
import { AdminPage } from './pages/AdminPage'
import { CartPage, CheckoutPage, HomePage, OrderDetailPage, OrdersPage, ProductDetailPage } from './pages/CustomerPages'
import type { Category } from './types'

function Header() {
  const { user, isAdmin, logout } = useAuth()
  const [categories, setCategories] = useState<Category[]>([])
  const [categoryError, setCategoryError] = useState('')
  const [query, setQuery] = useState('')
  const [categoryId, setCategoryId] = useState('')
  const [logoutError, setLogoutError] = useState('')
  const location = useLocation()
  const navigate = useNavigate()

  useEffect(() => {
    const params = new URLSearchParams(location.search)
    setQuery(params.get('keyword') ?? '')
    setCategoryId(params.get('categoryId') ?? '')
  }, [location.search])

  useEffect(() => {
    const controller = new AbortController()
    api.get<Category[]>('/categories', { signal: controller.signal })
      .then(({ data }) => setCategories(data))
      .catch((error: unknown) => {
        if (!controller.signal.aborted) setCategoryError(getErrorMessage(error))
      })
    return () => controller.abort()
  }, [])

  const submitSearch = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const params = new URLSearchParams(location.pathname === '/' ? location.search : '')
    const term = query.trim()
    if (term) params.set('keyword', term)
    else params.delete('keyword')
    if (categoryId) params.set('categoryId', categoryId)
    else params.delete('categoryId')
    params.delete('page')
    navigate({ pathname: '/', search: params.toString() ? `?${params}` : '' })
  }

  const chooseCategory = (id: number | null) => {
    const params = new URLSearchParams(location.pathname === '/' ? location.search : '')
    if (id == null) params.delete('categoryId')
    else params.set('categoryId', String(id))
    params.delete('page')
    navigate({ pathname: '/', search: params.toString() ? `?${params}` : '' })
  }

  const signOut = async () => {
    setLogoutError('')
    try {
      await logout()
      navigate('/')
    } catch (error) {
      setLogoutError(getErrorMessage(error))
    }
  }

  return (
    <>
      <header className="topbar">
        <Link className="logo" to="/">shop<span>sphere</span></Link>
        <form className="search" onSubmit={submitSearch}>
          <label className="visually-hidden" htmlFor="header-category">Category</label>
          <select id="header-category" aria-label="Category" value={categoryId}
            onChange={(event) => setCategoryId(event.target.value)}>
            <option value="">All</option>
            {categories.map((category) => <option value={category.id} key={category.id}>{category.name}</option>)}
          </select>
          <label className="visually-hidden" htmlFor="product-search">Search products</label>
          <input id="product-search" value={query} onChange={(event) => setQuery(event.target.value)}
            placeholder="Search ShopSphere" />
          <button aria-label="Search"><Search size={20} /></button>
        </form>
        <nav className="account-nav" aria-label="Account navigation">
          {user ? (
            <>
              <Link to="/orders"><User size={18} /><span><small>Hello, {user.name}</small><b>Account</b></span></Link>
              <Link to="/orders"><span><small>Returns</small><b>&amp; Orders</b></span></Link>
              {isAdmin && <Link className="admin-nav" to="/admin">Admin</Link>}
              <button type="button" className="nav-button" onClick={() => void signOut()}>Sign out</button>
            </>
          ) : (
            <>
              <Link to="/login"><User size={18} /><span><small>Hello, sign in</small><b>Account</b></span></Link>
              <Link to="/login"><span><small>Returns</small><b>&amp; Orders</b></span></Link>
            </>
          )}
          <Link className="cart-link" to="/cart"><ShoppingCart size={26} /><b>Cart</b></Link>
        </nav>
      </header>
      {categoryError && <p className="banner-error" role="alert">{categoryError}</p>}
      {logoutError && <p className="banner-error" role="alert">{logoutError}</p>}
      <nav className="categorybar" aria-label="Product categories">
        <Menu size={18} />
        <button type="button" onClick={() => chooseCategory(null)}>All</button>
        {categories.map((category) => (
          <button type="button" key={category.id} onClick={() => chooseCategory(category.id)}>
            {category.name}
          </button>
        ))}
      </nav>
    </>
  )
}

function LoginPage() {
  const { login, user } = useAuth()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const navigate = useNavigate()
  const location = useLocation()
  const returnTo = (location.state as { from?: string } | null)?.from

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSubmitting(true)
    setError('')
    try {
      await login(email, password)
      navigate(returnTo?.startsWith('/') && !returnTo.startsWith('//') ? returnTo : '/', { replace: true })
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setSubmitting(false)
    }
  }

  if (user) return <Navigate to="/" replace />

  return (
    <main className="auth-page">
      <form className="auth-card" onSubmit={submit}>
        <Link className="logo dark" to="/">shop<span>sphere</span></Link>
        <h1>Sign in</h1>
        {error && <div className="form-error" role="alert">{error}</div>}
        <label>Email<input type="email" autoComplete="username" value={email} required
          onChange={(event) => setEmail(event.target.value)} /></label>
        <label>Password<input type="password" autoComplete="current-password" value={password} required
          onChange={(event) => setPassword(event.target.value)} /></label>
        <button className="primary" disabled={submitting}>{submitting ? 'Signing in…' : 'Sign in'}</button>
        <p>New to ShopSphere? <Link to="/register">Create an account</Link></p>
      </form>
    </main>
  )
}

function RegisterPage() {
  const { register } = useAuth()
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const navigate = useNavigate()

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSubmitting(true)
    setError('')
    try {
      await register(name, email, password)
      navigate('/')
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="auth-page">
      <form className="auth-card" onSubmit={submit}>
        <h1>Create account</h1>
        {error && <div className="form-error" role="alert">{error}</div>}
        <label>Name<input value={name} required maxLength={100} onChange={(event) => setName(event.target.value)} /></label>
        <label>Email<input type="email" autoComplete="email" value={email} required
          onChange={(event) => setEmail(event.target.value)} /></label>
        <label>Password<input type="password" autoComplete="new-password" value={password} required minLength={8}
          onChange={(event) => setPassword(event.target.value)} /></label>
        <button className="primary" disabled={submitting}>{submitting ? 'Creating account…' : 'Create account'}</button>
        <p>Already registered? <Link to="/login">Sign in</Link></p>
      </form>
    </main>
  )
}

function ProtectedRoute({ children, adminOnly = false }: { children: ReactNode; adminOnly?: boolean }) {
  const { user, loading, isAdmin } = useAuth()
  const location = useLocation()
  if (loading) return <main className="cart-page"><div className="empty" role="status">Checking your session…</div></main>
  if (!user) return <Navigate to="/login" state={{ from: location.pathname + location.search }} replace />
  if (adminOnly && !isAdmin) return <Navigate to="/forbidden" replace />
  return children
}

function ForbiddenPage() {
  return (
    <main className="cart-page">
      <div className="empty"><h1>Access denied</h1><p>Your account cannot open this page.</p><Link to="/">Return to shopping</Link></div>
    </main>
  )
}

export function AppRoutes() {
  const { loading } = useAuth()
  if (loading) return <main className="cart-page"><div className="empty" role="status">Checking your session…</div></main>
  return (
    <>
      <Header />
      <Routes>
        <Route path="/" element={<HomePage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/products/:productId" element={<ProductDetailPage />} />
        <Route path="/cart" element={<ProtectedRoute><CartPage /></ProtectedRoute>} />
        <Route path="/checkout" element={<ProtectedRoute><CheckoutPage /></ProtectedRoute>} />
        <Route path="/orders" element={<ProtectedRoute><OrdersPage /></ProtectedRoute>} />
        <Route path="/orders/:orderId" element={<ProtectedRoute><OrderDetailPage /></ProtectedRoute>} />
        <Route path="/admin/*" element={<ProtectedRoute adminOnly><AdminPage /></ProtectedRoute>} />
        <Route path="/forbidden" element={<ForbiddenPage />} />
        <Route path="*" element={<main className="cart-page"><div className="empty">Page not found. <Link to="/">Go home</Link></div></main>} />
      </Routes>
      <footer>
        <div><b>ShopSphere</b><p>One destination. A world of choices.</p></div>
        <small>© 2026 ShopSphere demo platform</small>
      </footer>
    </>
  )
}

export default function App() {
  return <AuthProvider><BrowserRouter><AppRoutes /></BrowserRouter></AuthProvider>
}
