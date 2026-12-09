import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { api, getErrorMessage } from '../api'
import { useAuth } from '../auth/AuthContext'
import type { Cart, Order, Page, Payment, Product } from '../types'

const money = (amount: number) => new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  maximumFractionDigits: 2,
}).format(amount)

const emptyPage: Page<Product> = { content: [], number: 0, size: 12, totalElements: 0, totalPages: 0 }

function ProductImageCredit({ imageUrl }: { imageUrl?: string | null }) {
  if (imageUrl?.includes('Air_Fryer_2020')) {
    return (
      <small className="image-credit">
        <a href="https://commons.wikimedia.org/w/index.php?curid=132121523" target="_blank" rel="noreferrer">
          “Air Fryer 2020” by I am R. / Wikimedia Commons
        </a>
        {' · '}
        <a href="https://creativecommons.org/licenses/by/2.0/" target="_blank" rel="noreferrer">CC BY 2.0</a>
      </small>
    )
  }
  if (imageUrl?.includes('2784133799')) {
    return (
      <small className="image-credit">
        <a href="https://www.flickr.com/photos/64379474@N00/2784133799" target="_blank" rel="noreferrer">
          “Nice portable projector” by Tilemahos Efthimiadis / Flickr
        </a>
        {' · '}
        <a href="https://creativecommons.org/licenses/by-sa/2.0/" target="_blank" rel="noreferrer">CC BY-SA 2.0</a>
      </small>
    )
  }
  if (!imageUrl?.includes('Rood_emaille_pannenset')) return null
  return (
    <small className="image-credit">
      <a href="https://commons.wikimedia.org/wiki/File:Rood_emaille_pannenset_-_Vrijheidsmuseum_Groesbeek_2086.jpg" target="_blank" rel="noreferrer">
        Photo by Chris Booms / Wikimedia Commons
      </a>
      {' · '}
      <a href="https://creativecommons.org/licenses/by/4.0/" target="_blank" rel="noreferrer">CC BY 4.0</a>
    </small>
  )
}

type CatalogFilters = {
  minPrice: string
  maxPrice: string
  brandId: string
  inStock: boolean
  sortBy: string
  direction: string
}

function readFilters(search: string): CatalogFilters {
  const params = new URLSearchParams(search)
  return {
    minPrice: params.get('minPrice') ?? '',
    maxPrice: params.get('maxPrice') ?? '',
    brandId: params.get('brandId') ?? '',
    inStock: params.get('inStock') === 'true',
    sortBy: params.get('sortBy') ?? 'id',
    direction: params.get('direction') ?? 'asc',
  }
}

function ProductCard({ product }: { product: Product }) {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [adding, setAdding] = useState(false)
  const [message, setMessage] = useState('')

  const addToCart = async () => {
    if (!user) {
      navigate('/login', { state: { from: '/' } })
      return
    }
    setAdding(true)
    setMessage('')
    try {
      await api.post('/cart/items', { productId: product.id, quantity: 1 })
      setMessage('Added to cart.')
    } catch (error) {
      setMessage(getErrorMessage(error))
    } finally {
      setAdding(false)
    }
  }

  return (
    <article className="product-card">
      <div className="product-image">
        <Link to={`/products/${product.id}`} aria-label={`View ${product.name}`}>
          <img src={product.imageUrl || `https://images.unsplash.com/photo-1441986300917-64674bd600d8?auto=format&fit=crop&w=800&q=80`} alt={product.name} />
        </Link>
        <ProductImageCredit imageUrl={product.imageUrl} />
      </div>
      <div className="product-copy">
        <h3><Link to={`/products/${product.id}`}>{product.name}</Link></h3>
        {product.category && <p className="muted">{product.category.name}</p>}
        {product.rating != null && product.reviewCount != null && (
          <div className="rating">
            <span aria-label="Rating">{product.rating.toFixed(1)}</span>
            <small>({product.reviewCount})</small>
          </div>
        )}
        <div className="price">
          <strong>{money(product.price)}</strong>
          {product.originalPrice != null && <del>{money(product.originalPrice)}</del>}
        </div>
        <p className={(product.stock ?? 0) > 0 ? 'stock' : 'out'}>
          {(product.stock ?? 0) > 0 ? `In stock (${product.stock})` : 'Out of stock'}
        </p>
        <button className="add" onClick={addToCart} disabled={(product.stock ?? 0) < 1 || adding}>
          {adding ? 'Adding…' : 'Add to Cart'}
        </button>
        {message && <p className="inline-message" role="status">{message}</p>}
      </div>
    </article>
  )
}

export function HomePage() {
  const location = useLocation()
  const navigate = useNavigate()
  const [products, setProducts] = useState<Page<Product>>(emptyPage)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [filters, setFilters] = useState(() => readFilters(location.search))
  const params = new URLSearchParams(location.search)

  useEffect(() => {
    setFilters(readFilters(location.search))
  }, [location.search])

  useEffect(() => {
    const controller = new AbortController()
    const current = new URLSearchParams(location.search)
    const page = Math.max(0, Number(current.get('page') ?? 0))
    const queryParams: Record<string, string | number | boolean> = {
      page,
      size: 12,
    }
    const keyword = current.get('keyword')?.trim()
    const categoryId = current.get('categoryId')
    const minPrice = current.get('minPrice')
    const maxPrice = current.get('maxPrice')
    const brandId = current.get('brandId')
    const inStock = current.get('inStock')
    const sortBy = current.get('sortBy') ?? 'id'
    const direction = current.get('direction') ?? 'asc'
    const hasFilters = Boolean(keyword || categoryId || minPrice || maxPrice || brandId || inStock === 'true')

    if (keyword) queryParams.keyword = keyword
    if (categoryId) queryParams.categoryId = categoryId
    if (minPrice) queryParams.minPrice = minPrice
    if (maxPrice) queryParams.maxPrice = maxPrice
    if (brandId) queryParams.brandId = brandId
    if (inStock === 'true') queryParams.inStock = true
    if (hasFilters) {
      queryParams.sortBy = sortBy
      queryParams.direction = direction
    } else {
      queryParams.sort = sortBy
      queryParams.direction = direction
    }

    setLoading(true)
    setError('')
    api.get<Page<Product>>(hasFilters ? '/products/search' : '/products', {
      params: queryParams,
      signal: controller.signal,
    })
      .then(({ data }) => setProducts(data))
      .catch((requestError: unknown) => {
        if (!controller.signal.aborted) setError(getErrorMessage(requestError))
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
    return () => controller.abort()
  }, [location.search])

  const updateQuery = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const next = new URLSearchParams(location.search)
    for (const [key, value] of Object.entries(filters)) {
      if (typeof value === 'boolean') {
        if (value) next.set(key, 'true')
        else next.delete(key)
      } else if (value) {
        next.set(key, value)
      } else {
        next.delete(key)
      }
    }
    next.set('page', '0')
    navigate({ pathname: '/', search: next.toString() ? `?${next}` : '' })
  }

  const clearSearch = () => {
    setFilters({ minPrice: '', maxPrice: '', brandId: '', inStock: false, sortBy: 'id', direction: 'asc' })
    navigate('/')
  }

  const changePage = (page: number) => {
    const next = new URLSearchParams(location.search)
    next.set('page', String(page))
    navigate({ pathname: '/', search: `?${next}` })
  }

  return (
    <main>
      <section className="hero-banner">
        <div>
          <p>NEW COLLECTION</p>
          <h1>Everyday essentials,<br /><span>better prices.</span></h1>
          <a href="#deals">Shop the collection</a>
        </div>
      </section>
      <section className="section" id="deals">
        <div className="section-heading">
          <div>
            <h2>{params.get('keyword') ? `Results for “${params.get('keyword')}”` : 'Shop products'}</h2>
            {!loading && <p className="muted">{products.totalElements} products</p>}
          </div>
          <button type="button" className="text-button" onClick={clearSearch}>Clear search and filters</button>
        </div>
        <form className="filter-panel" onSubmit={updateQuery}>
          <label>Minimum price
            <input aria-label="Minimum price" type="number" min="0" step="0.01" value={filters.minPrice}
              onChange={(event) => setFilters({ ...filters, minPrice: event.target.value })} />
          </label>
          <label>Maximum price
            <input aria-label="Maximum price" type="number" min="0" step="0.01" value={filters.maxPrice}
              onChange={(event) => setFilters({ ...filters, maxPrice: event.target.value })} />
          </label>
          <label>Brand ID
            <input aria-label="Brand ID" type="number" min="1" value={filters.brandId}
              onChange={(event) => setFilters({ ...filters, brandId: event.target.value })} />
          </label>
          <label className="checkbox-label">
            <input type="checkbox" checked={filters.inStock}
              onChange={(event) => setFilters({ ...filters, inStock: event.target.checked })} />
            In stock only
          </label>
          <label>Sort by
            <select aria-label="Sort by" value={filters.sortBy}
              onChange={(event) => setFilters({ ...filters, sortBy: event.target.value })}>
              <option value="id">Featured</option>
              <option value="name">Name</option>
              <option value="price">Price</option>
            </select>
          </label>
          <label>Order
            <select aria-label="Sort direction" value={filters.direction}
              onChange={(event) => setFilters({ ...filters, direction: event.target.value })}>
              <option value="asc">Ascending</option>
              <option value="desc">Descending</option>
            </select>
          </label>
          <button className="primary filter-submit">Apply filters</button>
        </form>
        {loading && <div className="empty" role="status">Loading products…</div>}
        {!loading && error && <div className="error-box" role="alert">{error}</div>}
        {!loading && !error && products.content.length === 0 && (
          <div className="empty" role="status">No products match these filters. <button className="text-button" onClick={clearSearch}>Clear filters</button></div>
        )}
        {!loading && !error && products.content.length > 0 && (
          <>
            <div className="product-grid">
              {products.content.map((product) => <ProductCard key={product.id} product={product} />)}
            </div>
            {products.totalPages > 1 && (
              <nav className="pagination" aria-label="Product pages">
                <button disabled={products.number === 0 || loading} onClick={() => changePage(products.number - 1)}>Previous</button>
                <span>Page {products.number + 1} of {products.totalPages}</span>
                <button disabled={products.number + 1 >= products.totalPages || loading}
                  onClick={() => changePage(products.number + 1)}>Next</button>
              </nav>
            )}
          </>
        )}
      </section>
    </main>
  )
}

export function ProductDetailPage() {
  const { productId } = useParams()
  const { user } = useAuth()
  const navigate = useNavigate()
  const [product, setProduct] = useState<Product | null>(null)
  const [loading, setLoading] = useState(true)
  const [adding, setAdding] = useState(false)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')

  useEffect(() => {
    if (!productId || !/^\d+$/.test(productId)) {
      setLoading(false)
      setError('Invalid product ID.')
      return
    }
    const controller = new AbortController()
    setLoading(true)
    setError('')
    api.get<Product>(`/products/${productId}`, { signal: controller.signal })
      .then(({ data }) => setProduct(data))
      .catch((requestError: unknown) => {
        if (!controller.signal.aborted) setError(getErrorMessage(requestError))
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
    return () => controller.abort()
  }, [productId])

  const addToCart = async () => {
    if (!product) return
    if (!user) {
      navigate('/login', { state: { from: `/products/${productId}` } })
      return
    }
    setAdding(true)
    setMessage('')
    try {
      await api.post('/cart/items', { productId: product.id, quantity: 1 })
      setMessage('Added to cart.')
    } catch (requestError) {
      setMessage(getErrorMessage(requestError))
    } finally {
      setAdding(false)
    }
  }

  return (
    <main className="cart-page">
      <p><Link to="/">← Back to catalog</Link></p>
      {loading && <div className="empty" role="status">Loading product…</div>}
      {!loading && error && <div className="error-box" role="alert">{error}</div>}
      {!loading && !error && product && (
        <section className="product-detail">
          <div className="product-detail-image">
            <img
              src={product.imageUrl || `https://images.unsplash.com/photo-1441986300917-64674bd600d8?auto=format&fit=crop&w=800&q=80`}
              alt={product.name}
            />
            <ProductImageCredit imageUrl={product.imageUrl} />
          </div>
          <div className="product-detail-copy">
            {product.category && <p className="muted">{product.category.name}</p>}
            <h1>{product.name}</h1>
            {product.description && <p>{product.description}</p>}
            {product.rating != null && product.reviewCount != null && (
              <div className="rating">
                <span aria-label="Rating">{product.rating.toFixed(1)}</span>
                <small>({product.reviewCount})</small>
              </div>
            )}
            <div className="price"><strong>{money(product.price)}</strong>
              {product.originalPrice != null && <del>{money(product.originalPrice)}</del>}
            </div>
            <p className={(product.stock ?? 0) > 0 ? 'stock' : 'out'}>
              {(product.stock ?? 0) > 0 ? `In stock (${product.stock})` : 'Out of stock'}
            </p>
            <button className="primary" onClick={addToCart}
              disabled={(product.stock ?? 0) < 1 || adding}>
              {adding ? 'Adding…' : 'Add to Cart'}
            </button>
            {message && <p className="inline-message" role="status">{message}</p>}
          </div>
        </section>
      )}
    </main>
  )
}

export function CartPage() {
  const [cart, setCart] = useState<Cart | null>(null)
  const [loading, setLoading] = useState(true)
  const [busyItem, setBusyItem] = useState<number | null>(null)
  const [error, setError] = useState('')

  const loadCart = async (signal?: AbortSignal) => {
    setLoading(true)
    setError('')
    try {
      const { data } = await api.get<Cart>('/cart', { signal })
      setCart(data)
    } catch (requestError) {
      if (!signal?.aborted) setError(getErrorMessage(requestError))
    } finally {
      if (!signal?.aborted) setLoading(false)
    }
  }

  useEffect(() => {
    const controller = new AbortController()
    void loadCart(controller.signal)
    return () => controller.abort()
  }, [])

  const changeQuantity = async (itemId: number, quantity: number) => {
    setBusyItem(itemId)
    setError('')
    try {
      const { data } = await api.put<Cart>(`/cart/items/${itemId}`, null, { params: { quantity } })
      setCart(data)
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setBusyItem(null)
    }
  }

  const removeItem = async (itemId: number) => {
    setBusyItem(itemId)
    setError('')
    try {
      await api.delete(`/cart/items/${itemId}`)
      await loadCart()
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setBusyItem(null)
    }
  }

  const clearCart = async () => {
    setError('')
    try {
      await api.delete('/cart')
      await loadCart()
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    }
  }

  return (
    <main className="cart-page">
      <h1>Shopping Cart</h1>
      {error && <div className="error-box" role="alert">{error}</div>}
      {loading && <div className="empty" role="status">Loading your cart…</div>}
      {!loading && cart && cart.items.length === 0 && (
        <div className="empty">Your cart is empty. <Link to="/">Continue shopping</Link></div>
      )}
      {!loading && cart && cart.items.length > 0 && (
        <>
          <div className="cart-items">
            {cart.items.map((item) => (
              <div className="cart-row" key={item.id}>
                <img src={item.imageUrl || `https://picsum.photos/seed/${item.productId}/180/180`} alt={item.name} />
                <div className="cart-item-copy">
                  <h3>{item.name}</h3>
                  <b>{money(item.price)}</b>
                  <button className="text-button danger-text" disabled={busyItem === item.id} onClick={() => void removeItem(item.id)}>Remove</button>
                </div>
                <div className="quantity-control" aria-label={`Quantity for ${item.name}`}>
                  <button aria-label={`Decrease ${item.name} quantity`} disabled={busyItem === item.id || item.quantity <= 1}
                    onClick={() => void changeQuantity(item.id, item.quantity - 1)}>−</button>
                  <span>{item.quantity}</span>
                  <button aria-label={`Increase ${item.name} quantity`} disabled={busyItem === item.id}
                    onClick={() => void changeQuantity(item.id, item.quantity + 1)}>+</button>
                </div>
              </div>
            ))}
          </div>
          <aside className="cart-summary">
            <h2>Order Summary</h2>
            <div><span>Subtotal</span><b>{money(cart.subtotal)}</b></div>
            <div><span>Delivery</span><b>{cart.delivery === 0 ? 'FREE' : money(cart.delivery)}</b></div>
            <div className="summary-total"><span>Total</span><b>{money(cart.total)}</b></div>
            <Link className="primary button-link" to="/checkout">Proceed to checkout</Link>
            <button type="button" className="text-button" onClick={() => void clearCart()}>Clear cart</button>
          </aside>
        </>
      )}
    </main>
  )
}

export function CheckoutPage() {
  const [cart, setCart] = useState<Cart | null>(null)
  const [order, setOrder] = useState<Order | null>(null)
  const [payment, setPayment] = useState<Payment | null>(null)
  const [method, setMethod] = useState('UPI')
  const [result, setResult] = useState<'SUCCESS' | 'FAIL'>('SUCCESS')
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    api.get<Cart>('/cart', { signal: controller.signal })
      .then(({ data }) => setCart(data))
      .catch((requestError: unknown) => {
        if (!controller.signal.aborted) setError(getErrorMessage(requestError))
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
    return () => controller.abort()
  }, [])

  const submitOrder = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!cart?.items.length || submitting || order) return
    setSubmitting(true)
    setError('')
    try {
      const created = await api.post<Order>('/orders', { paymentMethod: method })
      setOrder(created.data)
      try {
        const processed = await api.post<Payment>('/payments', {
          orderId: created.data.id,
          method,
          result,
        })
        setPayment(processed.data)
      } catch (paymentError) {
        setError(`Order #${created.data.id} was placed, but the payment result could not be confirmed. ${getErrorMessage(paymentError)}`)
      }
    } catch (orderError) {
      setError(getErrorMessage(orderError))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="cart-page">
      <h1>Checkout</h1>
      {error && <div className="error-box" role="alert">{error}</div>}
      {loading && <div className="empty" role="status">Loading checkout…</div>}
      {!loading && cart && cart.items.length === 0 && !order && (
        <div className="empty">Your cart is empty. <Link to="/cart">Return to cart</Link></div>
      )}
      {!loading && cart && cart.items.length > 0 && !order && (
        <div className="checkout-layout">
          <section className="panel">
            <h2>Review your items</h2>
            {cart.items.map((item) => (
              <div className="checkout-item" key={item.id}>
                <span>{item.name} × {item.quantity}</span>
                <b>{money(item.price * item.quantity)}</b>
              </div>
            ))}
            <div className="checkout-total"><span>Backend cart total</span><b>{money(cart.total)}</b></div>
            <p className="muted">Final order and payment totals are calculated by the server.</p>
          </section>
          <form className="panel form-stack" onSubmit={submitOrder}>
            <h2>Simulated payment</h2>
            <label>Payment method
              <select value={method} onChange={(event) => setMethod(event.target.value)}>
                <option value="UPI">UPI</option>
                <option value="CARD">Card (simulated)</option>
                <option value="COD">Cash on delivery</option>
              </select>
            </label>
            <label>Simulated result
              <select value={result} onChange={(event) => setResult(event.target.value as 'SUCCESS' | 'FAIL')}>
                <option value="SUCCESS">Success</option>
                <option value="FAIL">Failure</option>
              </select>
            </label>
            <button className="primary" disabled={submitting}>
              {submitting ? 'Placing order…' : 'Place order and process payment'}
            </button>
          </form>
        </div>
      )}
      {order && (
        <section className="panel payment-result">
          <h2>Order #{order.id} placed</h2>
          <p>Order total: <b>{money(order.total)}</b></p>
          <p>Order status: <b>{order.status}</b></p>
          <p>Payment status: <b>{payment?.status ?? order.payment?.status ?? 'Not confirmed'}</b></p>
          {payment?.status === 'SUCCESS' && <p className="success-message" role="status">Payment confirmed by the server.</p>}
          {payment?.status === 'FAILED' && <p className="error-box" role="alert">Payment failed. You can review or cancel this order from order history.</p>}
          <Link className="primary button-link" to={`/orders/${order.id}`}>View order</Link>
          <Link className="text-button" to="/orders">Order history</Link>
        </section>
      )}
    </main>
  )
}

function OrderSummary({ order }: { order: Order }) {
  return (
    <div className="order-summary">
      <div><span>Order #{order.id}</span><b>{money(order.total)}</b></div>
      <div><span>Placed</span><span>{new Date(order.createdAt).toLocaleString()}</span></div>
      <div><span>Status</span><span className="status-pill">{order.status}</span></div>
      <div><span>Payment</span><span className="status-pill">{order.payment?.status ?? 'Not available'}</span></div>
      <Link to={`/orders/${order.id}`}>View details</Link>
    </div>
  )
}

export function OrdersPage() {
  const [orders, setOrders] = useState<Order[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    api.get<Order[]>('/orders', { signal: controller.signal })
      .then(({ data }) => setOrders(data))
      .catch((requestError: unknown) => {
        if (!controller.signal.aborted) setError(getErrorMessage(requestError))
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
    return () => controller.abort()
  }, [])

  return (
    <main className="cart-page">
      <h1>Your orders</h1>
      {loading && <div className="empty" role="status">Loading orders…</div>}
      {!loading && error && <div className="error-box" role="alert">{error}</div>}
      {!loading && !error && orders.length === 0 && <div className="empty">You have no orders yet. <Link to="/">Start shopping</Link></div>}
      {!loading && !error && orders.length > 0 && (
        <div className="order-list">{orders.map((order) => <OrderSummary key={order.id} order={order} />)}</div>
      )}
    </main>
  )
}

const cancellableStatuses = new Set(['PENDING', 'CONFIRMED', 'PROCESSING'])

export function OrderDetailPage() {
  const { orderId } = useParams()
  const [order, setOrder] = useState<Order | null>(null)
  const [loading, setLoading] = useState(true)
  const [cancelling, setCancelling] = useState(false)
  const [error, setError] = useState('')

  const loadOrder = async (signal?: AbortSignal) => {
    if (!orderId) return
    setLoading(true)
    setError('')
    try {
      const { data } = await api.get<Order>(`/orders/${orderId}`, { signal })
      setOrder(data)
    } catch (requestError) {
      if (!signal?.aborted) setError(getErrorMessage(requestError))
    } finally {
      if (!signal?.aborted) setLoading(false)
    }
  }

  useEffect(() => {
    const controller = new AbortController()
    void loadOrder(controller.signal)
    return () => controller.abort()
  }, [orderId])

  const cancelOrder = async () => {
    if (!orderId || !order || !cancellableStatuses.has(order.status)) return
    setCancelling(true)
    setError('')
    try {
      const { data } = await api.post<Order>(`/orders/${orderId}/cancel`)
      setOrder(data)
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setCancelling(false)
    }
  }

  return (
    <main className="cart-page">
      <p><Link to="/orders">← Back to orders</Link></p>
      <h1>Order {orderId ? `#${orderId}` : ''}</h1>
      {loading && <div className="empty" role="status">Loading order…</div>}
      {!loading && error && <div className="error-box" role="alert">{error}</div>}
      {!loading && order && (
        <section className="panel">
          <div className="order-meta">
            <p>Placed: {new Date(order.createdAt).toLocaleString()}</p>
            <p>Order status: <b>{order.status}</b></p>
            <p>Payment status: <b>{order.payment?.status ?? 'Not available'}</b></p>
            <p>Total: <b>{money(order.total)}</b></p>
          </div>
          <h2>Items</h2>
          <div className="order-items">
            {order.items.map((item) => (
              <div className="checkout-item" key={item.id}>
                <span>{item.productName} × {item.quantity}</span>
                <b>{money(item.unitPrice * item.quantity)}</b>
              </div>
            ))}
          </div>
          {cancellableStatuses.has(order.status) && (
            <button className="danger-button" disabled={cancelling} onClick={() => void cancelOrder()}>
              {cancelling ? 'Cancelling…' : 'Cancel order'}
            </button>
          )}
        </section>
      )}
    </main>
  )
}

