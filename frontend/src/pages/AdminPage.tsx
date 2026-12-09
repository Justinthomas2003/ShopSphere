import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { api, getErrorMessage } from '../api'
import type { AdminCustomer, AdminDashboard, Category, Order, Page, Product } from '../types'

type AdminSection = 'overview' | 'products' | 'categories' | 'orders' | 'customers'

const money = (amount: number) => new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  maximumFractionDigits: 2,
}).format(amount)

function ErrorMessage({ message }: { message: string }) {
  return message ? <div className="error-box" role="alert">{message}</div> : null
}

function AdminOverview() {
  const [dashboard, setDashboard] = useState<AdminDashboard | null>(null)
  const [sales, setSales] = useState<Record<string, number>>({})
  const [lowStock, setLowStock] = useState<Product[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    Promise.all([
      api.get<AdminDashboard>('/admin/dashboard', { signal: controller.signal }),
      api.get<{ ordersByStatus: Record<string, number> }>('/admin/reports/sales', { signal: controller.signal }),
      api.get<Product[]>('/admin/reports/inventory', { signal: controller.signal }),
    ])
      .then(([dashboardResponse, salesResponse, inventoryResponse]) => {
        setDashboard(dashboardResponse.data)
        setSales(salesResponse.data.ordersByStatus)
        setLowStock(inventoryResponse.data)
      })
      .catch((requestError: unknown) => {
        if (!controller.signal.aborted) setError(getErrorMessage(requestError))
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
    return () => controller.abort()
  }, [])

  if (loading) return <p role="status">Loading dashboard…</p>
  return (
    <section>
      <h2>Dashboard overview</h2>
      <ErrorMessage message={error} />
      {dashboard && (
        <div className="metric-grid">
          <div className="metric-card"><span>Products</span><strong>{dashboard.totalProducts}</strong></div>
          <div className="metric-card"><span>Categories</span><strong>{dashboard.totalCategories}</strong></div>
          <div className="metric-card"><span>Customers</span><strong>{dashboard.totalCustomers}</strong></div>
          <div className="metric-card"><span>Orders</span><strong>{dashboard.totalOrders}</strong></div>
          <div className="metric-card"><span>Delivered-order revenue</span><strong>{money(dashboard.revenue)}</strong></div>
          <div className="metric-card"><span>Low-stock products</span><strong>{dashboard.lowStockProducts}</strong></div>
        </div>
      )}
      <div className="admin-columns">
        <section className="panel">
          <h3>Orders by status</h3>
          {Object.entries(sales).map(([status, count]) => (
            <div className="table-line" key={status}><span>{status}</span><b>{count}</b></div>
          ))}
        </section>
        <section className="panel">
          <h3>Low-stock inventory</h3>
          {lowStock.length === 0 && <p>No low-stock products reported.</p>}
          {lowStock.map((product) => (
            <div className="table-line" key={product.id}><span>{product.name}</span><b>{product.stock ?? 0} left</b></div>
          ))}
        </section>
      </div>
    </section>
  )
}

type ProductForm = {
  name: string
  description: string
  price: string
  originalPrice: string
  imageUrl: string
  stock: string
  categoryId: string
  brandId: string
  active: boolean
}

const blankProduct: ProductForm = {
  name: '',
  description: '',
  price: '',
  originalPrice: '',
  imageUrl: '',
  stock: '0',
  categoryId: '',
  brandId: '',
  active: true,
}

function AdminProducts() {
  const [products, setProducts] = useState<Product[]>([])
  const [categories, setCategories] = useState<Category[]>([])
  const [form, setForm] = useState<ProductForm>(blankProduct)
  const [editing, setEditing] = useState<Product | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const load = async (signal?: AbortSignal) => {
    setLoading(true)
    setError('')
    try {
      const [productResponse, categoryResponse] = await Promise.all([
        api.get<Page<Product>>('/admin/products', { params: { page: 0, size: 100, sort: 'id', direction: 'desc' }, signal }),
        api.get<Category[]>('/categories', { signal }),
      ])
      setProducts(productResponse.data.content)
      setCategories(categoryResponse.data)
    } catch (requestError) {
      if (!signal?.aborted) setError(getErrorMessage(requestError))
    } finally {
      if (!signal?.aborted) setLoading(false)
    }
  }

  useEffect(() => {
    const controller = new AbortController()
    void load(controller.signal)
    return () => controller.abort()
  }, [])

  const beginEdit = (product: Product) => {
    setEditing(product)
    setNotice('')
    setError('')
    setForm({
      name: product.name,
      description: product.description ?? '',
      price: String(product.price),
      originalPrice: product.originalPrice == null ? '' : String(product.originalPrice),
      imageUrl: product.imageUrl ?? '',
      stock: String(product.stock ?? 0),
      categoryId: product.category?.id == null ? '' : String(product.category.id),
      brandId: product.brand?.id == null ? '' : String(product.brand.id),
      active: product.active,
    })
  }

  const resetForm = () => {
    setEditing(null)
    setForm(blankProduct)
  }

  const saveProduct = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSaving(true)
    setError('')
    setNotice('')
    const payload = {
      name: form.name.trim(),
      description: form.description,
      price: Number(form.price),
      originalPrice: form.originalPrice ? Number(form.originalPrice) : null,
      imageUrl: form.imageUrl.trim() || null,
      stock: Number(form.stock),
      active: form.active,
      category: form.categoryId ? { id: Number(form.categoryId) } : null,
      brand: form.brandId ? { id: Number(form.brandId) } : editing?.brand ?? null,
    }
    try {
      if (editing) await api.put(`/products/${editing.id}`, payload)
      else await api.post('/products', payload)
      setNotice(editing ? 'Product updated.' : 'Product created.')
      resetForm()
      await load()
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setSaving(false)
    }
  }

  const deleteProduct = async (product: Product) => {
    if (!window.confirm(`Delete “${product.name}”?`)) return
    setError('')
    setNotice('')
    try {
      await api.delete(`/products/${product.id}`)
      setNotice('Product deleted.')
      await load()
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    }
  }

  return (
    <section>
      <h2>Product management</h2>
      <ErrorMessage message={error} />
      {notice && <p className="success-message" role="status">{notice}</p>}
      <form className="panel form-grid" onSubmit={saveProduct}>
        <h3>{editing ? `Edit product #${editing.id}` : 'Create product'}</h3>
        <label>Name<input value={form.name} required maxLength={255}
          onChange={(event) => setForm({ ...form, name: event.target.value })} /></label>
        <label>Description<textarea value={form.description}
          onChange={(event) => setForm({ ...form, description: event.target.value })} /></label>
        <label>Price<input type="number" min="0.01" step="0.01" value={form.price} required
          onChange={(event) => setForm({ ...form, price: event.target.value })} /></label>
        <label>Original price<input type="number" min="0" step="0.01" value={form.originalPrice}
          onChange={(event) => setForm({ ...form, originalPrice: event.target.value })} /></label>
        <label>Stock<input type="number" min="0" step="1" value={form.stock} required
          onChange={(event) => setForm({ ...form, stock: event.target.value })} /></label>
        <label>Category
          <select required={form.active} value={form.categoryId} onChange={(event) => setForm({ ...form, categoryId: event.target.value })}>
            <option value="">No category</option>
            {categories.map((category) => <option value={category.id} key={category.id}>{category.name}</option>)}
          </select>
        </label>
        <label>Brand ID<input type="number" min="1" required={form.active} value={form.brandId}
          onChange={(event) => setForm({ ...form, brandId: event.target.value })} /></label>
        <label>Image URL<input type="url" required={form.active} value={form.imageUrl}
          onChange={(event) => setForm({ ...form, imageUrl: event.target.value })} /></label>
        <label className="checkbox-label"><input type="checkbox" checked={form.active}
          onChange={(event) => setForm({ ...form, active: event.target.checked })} /> Active</label>
        <div className="form-actions">
          <button className="primary" disabled={saving}>{saving ? 'Saving…' : editing ? 'Save changes' : 'Create product'}</button>
          {editing && <button type="button" className="secondary-button" onClick={resetForm}>Cancel edit</button>}
        </div>
      </form>
      {loading ? <p role="status">Loading products…</p> : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Product</th><th>Price</th><th>Stock</th><th>Category</th><th>Actions</th></tr></thead>
            <tbody>{products.map((product) => (
              <tr key={product.id}>
                <td>{product.name}<small className="table-subtext">{product.active ? 'Active' : 'Inactive'}</small></td>
                <td>{money(product.price)}</td><td>{product.stock ?? 0}</td><td>{product.category?.name ?? '—'}</td>
                <td className="table-actions">
                  <button className="secondary-button" onClick={() => beginEdit(product)}>Edit</button>
                  <button className="danger-button" onClick={() => void deleteProduct(product)}>Delete</button>
                </td>
              </tr>
            ))}</tbody>
          </table>
          {!products.length && <p className="empty">No products found.</p>}
        </div>
      )}
    </section>
  )
}

type CategoryForm = { name: string; slug: string; imageUrl: string }

function AdminCategories() {
  const [categories, setCategories] = useState<Category[]>([])
  const [form, setForm] = useState<CategoryForm>({ name: '', slug: '', imageUrl: '' })
  const [editing, setEditing] = useState<Category | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const load = async (signal?: AbortSignal) => {
    setLoading(true)
    setError('')
    try {
      const { data } = await api.get<Category[]>('/categories', { signal })
      setCategories(data)
    } catch (requestError) {
      if (!signal?.aborted) setError(getErrorMessage(requestError))
    } finally {
      if (!signal?.aborted) setLoading(false)
    }
  }

  useEffect(() => {
    const controller = new AbortController()
    void load(controller.signal)
    return () => controller.abort()
  }, [])

  const saveCategory = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSaving(true)
    setError('')
    setNotice('')
    const payload = { name: form.name.trim(), slug: form.slug.trim(), imageUrl: form.imageUrl.trim() || null }
    try {
      if (editing) await api.put(`/categories/${editing.id}`, payload)
      else await api.post('/categories', payload)
      setNotice(editing ? 'Category updated.' : 'Category created.')
      setEditing(null)
      setForm({ name: '', slug: '', imageUrl: '' })
      await load()
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setSaving(false)
    }
  }

  const deleteCategory = async (category: Category) => {
    if (!window.confirm(`Delete category “${category.name}”?`)) return
    setError('')
    setNotice('')
    try {
      await api.delete(`/categories/${category.id}`)
      setNotice('Category deleted.')
      await load()
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    }
  }

  return (
    <section>
      <h2>Category management</h2>
      <ErrorMessage message={error} />
      {notice && <p className="success-message" role="status">{notice}</p>}
      <form className="panel form-grid" onSubmit={saveCategory}>
        <h3>{editing ? `Edit category #${editing.id}` : 'Create category'}</h3>
        <label>Name<input value={form.name} required maxLength={255}
          onChange={(event) => setForm({ ...form, name: event.target.value })} /></label>
        <label>Slug<input value={form.slug}
          onChange={(event) => setForm({ ...form, slug: event.target.value })} /></label>
        <label>Image URL<input type="url" value={form.imageUrl}
          onChange={(event) => setForm({ ...form, imageUrl: event.target.value })} /></label>
        <div className="form-actions">
          <button className="primary" disabled={saving}>{saving ? 'Saving…' : editing ? 'Save changes' : 'Create category'}</button>
          {editing && <button type="button" className="secondary-button" onClick={() => {
            setEditing(null)
            setForm({ name: '', slug: '', imageUrl: '' })
          }}>Cancel edit</button>}
        </div>
      </form>
      {loading ? <p role="status">Loading categories…</p> : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Name</th><th>Slug</th><th>Actions</th></tr></thead>
            <tbody>{categories.map((category) => (
              <tr key={category.id}>
                <td>{category.name}</td><td>{category.slug ?? '—'}</td>
                <td className="table-actions">
                  <button className="secondary-button" onClick={() => {
                    setEditing(category)
                    setForm({ name: category.name, slug: category.slug ?? '', imageUrl: category.imageUrl ?? '' })
                  }}>Edit</button>
                  <button className="danger-button" onClick={() => void deleteCategory(category)}>Delete</button>
                </td>
              </tr>
            ))}</tbody>
          </table>
        </div>
      )}
    </section>
  )
}

const nextOrderStatuses: Record<Order['status'], Order['status'][]> = {
  PENDING: ['CONFIRMED', 'CANCELLED'],
  CONFIRMED: ['PROCESSING', 'CANCELLED'],
  PROCESSING: ['SHIPPED', 'CANCELLED'],
  SHIPPED: ['DELIVERED'],
  DELIVERED: [],
  CANCELLED: [],
}

function AdminOrders() {
  const [orders, setOrders] = useState<Order[]>([])
  const [statusFilter, setStatusFilter] = useState('')
  const [selectedStatuses, setSelectedStatuses] = useState<Record<number, Order['status']>>({})
  const [loading, setLoading] = useState(true)
  const [savingId, setSavingId] = useState<number | null>(null)
  const [error, setError] = useState('')

  const load = async (signal?: AbortSignal) => {
    setLoading(true)
    setError('')
    try {
      const params: Record<string, string | number> = { page: 0, size: 100 }
      if (statusFilter) params.status = statusFilter
      const { data } = await api.get<Page<Order>>('/admin/orders', { params, signal })
      setOrders(data.content)
      setSelectedStatuses((current) => {
        const next = { ...current }
        data.content.forEach((order) => {
          if (!next[order.id] || !nextOrderStatuses[order.status].includes(next[order.id])) {
            next[order.id] = nextOrderStatuses[order.status][0] ?? order.status
          }
        })
        return next
      })
    } catch (requestError) {
      if (!signal?.aborted) setError(getErrorMessage(requestError))
    } finally {
      if (!signal?.aborted) setLoading(false)
    }
  }

  useEffect(() => {
    const controller = new AbortController()
    void load(controller.signal)
    return () => controller.abort()
  }, [statusFilter])

  const updateStatus = async (orderId: number) => {
    const status = selectedStatuses[orderId]
    if (!status || savingId != null) return
    setSavingId(orderId)
    setError('')
    try {
      await api.put(`/orders/${orderId}/status`, { status })
      await load()
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setSavingId(null)
    }
  }

  return (
    <section>
      <h2>Order management</h2>
      <ErrorMessage message={error} />
      <label className="inline-filter">Filter status
        <select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
          <option value="">All statuses</option>
          {Object.keys(nextOrderStatuses).map((status) => <option key={status} value={status}>{status}</option>)}
        </select>
      </label>
      {loading ? <p role="status">Loading orders…</p> : orders.length === 0 ? <p className="empty">No orders found.</p> : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Order</th><th>Customer</th><th>Total</th><th>Payment</th><th>Status</th><th>Update status</th></tr></thead>
            <tbody>{orders.map((order) => (
              <tr key={order.id}>
                <td>
                  <details>
                    <summary>#{order.id}</summary>
                    <ul>{order.items.map((item) => <li key={item.id}>{item.productName} × {item.quantity}</li>)}</ul>
                  </details>
                </td>
                <td>{order.user?.email ?? order.user?.name ?? 'Customer'}</td>
                <td>{money(order.total)}</td><td>{order.payment?.status ?? '—'}</td><td>{order.status}</td>
                <td className="table-actions">
                  {nextOrderStatuses[order.status].length > 0 ? (
                    <>
                      <select aria-label={`Next status for order ${order.id}`} value={selectedStatuses[order.id] ?? ''}
                        onChange={(event) => setSelectedStatuses({ ...selectedStatuses, [order.id]: event.target.value as Order['status'] })}>
                        {nextOrderStatuses[order.status].map((status) => <option key={status} value={status}>{status}</option>)}
                      </select>
                      <button className="secondary-button" disabled={savingId != null} onClick={() => void updateStatus(order.id)}>
                        {savingId === order.id ? 'Saving…' : 'Update'}
                      </button>
                    </>
                  ) : <span>Final status</span>}
                </td>
              </tr>
            ))}</tbody>
          </table>
        </div>
      )}
    </section>
  )
}

function AdminCustomers() {
  const [customers, setCustomers] = useState<AdminCustomer[]>([])
  const [loading, setLoading] = useState(true)
  const [savingId, setSavingId] = useState<number | null>(null)
  const [error, setError] = useState('')

  const load = async (signal?: AbortSignal) => {
    setLoading(true)
    setError('')
    try {
      const { data } = await api.get<AdminCustomer[]>('/admin/customers', { signal })
      setCustomers(data.filter((customer) => !customer.roles.includes('ROLE_ADMIN')))
    } catch (requestError) {
      if (!signal?.aborted) setError(getErrorMessage(requestError))
    } finally {
      if (!signal?.aborted) setLoading(false)
    }
  }

  useEffect(() => {
    const controller = new AbortController()
    void load(controller.signal)
    return () => controller.abort()
  }, [])

  const toggleActive = async (customer: AdminCustomer) => {
    setSavingId(customer.id)
    setError('')
    try {
      await api.put(`/admin/customers/${customer.id}/status`, { active: !customer.active })
      await load()
    } catch (requestError) {
      setError(getErrorMessage(requestError))
    } finally {
      setSavingId(null)
    }
  }

  return (
    <section>
      <h2>Customer management</h2>
      <ErrorMessage message={error} />
      {loading ? <p role="status">Loading customers…</p> : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Name</th><th>Email</th><th>Status</th><th>Action</th></tr></thead>
            <tbody>{customers.map((customer) => (
              <tr key={customer.id}>
                <td>{customer.name}</td><td>{customer.email}</td><td>{customer.active ? 'Active' : 'Inactive'}</td>
                <td><button className="secondary-button" disabled={savingId != null}
                  onClick={() => void toggleActive(customer)}>{savingId === customer.id ? 'Saving…' : customer.active ? 'Deactivate' : 'Activate'}</button></td>
              </tr>
            ))}</tbody>
          </table>
        </div>
      )}
    </section>
  )
}

const sections: { id: AdminSection; label: string }[] = [
  { id: 'overview', label: 'Dashboard' },
  { id: 'products', label: 'Products' },
  { id: 'categories', label: 'Categories' },
  { id: 'orders', label: 'Orders' },
  { id: 'customers', label: 'Customers' },
]

export function AdminPage() {
  const [section, setSection] = useState<AdminSection>('overview')
  return (
    <main className="admin-page">
      <h1>Administrator dashboard</h1>
      <nav className="admin-tabs" aria-label="Admin sections">
        {sections.map((item) => (
          <button type="button" key={item.id} aria-pressed={section === item.id}
            className={section === item.id ? 'active' : ''} onClick={() => setSection(item.id)}>
            {item.label}
          </button>
        ))}
      </nav>
      <div className="admin-content">
        {section === 'overview' && <AdminOverview />}
        {section === 'products' && <AdminProducts />}
        {section === 'categories' && <AdminCategories />}
        {section === 'orders' && <AdminOrders />}
        {section === 'customers' && <AdminCustomers />}
      </div>
    </main>
  )
}
