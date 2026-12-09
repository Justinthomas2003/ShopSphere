export type AuthUser = {
  id?: number
  name: string
  email: string
  roles: string[]
  active?: boolean
}

export type AuthResponse = AuthUser & {
  accessToken: string
}

export type Category = {
  id: number
  name: string
  slug?: string
  imageUrl?: string | null
}

export type Brand = {
  id: number
  name: string
}

export type Product = {
  id: number
  name: string
  description?: string | null
  price: number
  originalPrice?: number | null
  imageUrl?: string | null
  stock: number | null
  rating?: number | null
  reviewCount?: number | null
  active: boolean
  category?: Category | null
  brand?: Brand | null
}

export type Page<T> = {
  content: T[]
  number: number
  size: number
  totalElements: number
  totalPages: number
}

export type CartItem = {
  id: number
  productId: number
  name: string
  price: number
  imageUrl?: string | null
  quantity: number
}

export type Cart = {
  items: CartItem[]
  subtotal: number
  delivery: number
  total: number
}

export type Payment = {
  id: number
  amount: number
  status: 'PENDING' | 'SUCCESS' | 'FAILED' | 'REFUNDED'
  transactionReference?: string
}

export type OrderItem = {
  id: number
  productName: string
  product?: Product
  quantity: number
  unitPrice: number
}

export type Order = {
  id: number
  total: number
  status: 'PENDING' | 'CONFIRMED' | 'PROCESSING' | 'SHIPPED' | 'DELIVERED' | 'CANCELLED'
  createdAt: string
  items: OrderItem[]
  payment?: Payment | null
  user?: AuthUser
}

export type AdminDashboard = {
  totalProducts: number
  totalCategories: number
  totalCustomers: number
  totalOrders: number
  revenue: number
  lowStockProducts: number
}

export type AdminCustomer = {
  id: number
  name: string
  email: string
  active: boolean
  roles: string[]
}
