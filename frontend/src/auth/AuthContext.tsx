import { createContext, useContext, useEffect, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import axios from 'axios'
import { api } from '../api'
import type { AuthResponse, AuthUser } from '../types'

type AuthContextValue = {
  user: AuthUser | null
  loading: boolean
  isAdmin: boolean
  login: (email: string, password: string) => Promise<void>
  register: (name: string, email: string, password: string) => Promise<void>
  logout: () => Promise<void>
}

const AuthContext = createContext<AuthContextValue | null>(null)

function storedUser(): AuthUser | null {
  const raw = localStorage.getItem('shopsphere_user')
  if (!raw) return null
  try {
    return JSON.parse(raw) as AuthUser
  } catch {
    localStorage.removeItem('shopsphere_user')
    return null
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const hasToken = Boolean(localStorage.getItem('shopsphere_token'))
  const [user, setUser] = useState<AuthUser | null>(hasToken ? storedUser() : null)
  const [loading, setLoading] = useState(hasToken)

  const clearSession = () => {
    localStorage.removeItem('shopsphere_token')
    localStorage.removeItem('shopsphere_user')
    setUser(null)
    setLoading(false)
  }

  useEffect(() => {
    const onUnauthorized = () => clearSession()
    window.addEventListener('shopsphere:unauthorized', onUnauthorized)
    return () => window.removeEventListener('shopsphere:unauthorized', onUnauthorized)
  }, [])

  useEffect(() => {
    const token = localStorage.getItem('shopsphere_token')
    if (!token) {
      setLoading(false)
      return
    }

    const controller = new AbortController()
    let active = true
    api.get<AuthUser>('/users/profile', { signal: controller.signal })
      .then(({ data }) => {
        if (!active) return
        setUser(data)
        localStorage.setItem('shopsphere_user', JSON.stringify(data))
      })
      .catch((error: unknown) => {
        if (active && !axios.isCancel(error)) clearSession()
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
      controller.abort()
    }
  }, [])

  const saveAuth = (response: AuthResponse) => {
    const { accessToken, ...authUser } = response
    localStorage.setItem('shopsphere_token', accessToken)
    localStorage.setItem('shopsphere_user', JSON.stringify(authUser))
    setUser(authUser)
  }

  const login = async (email: string, password: string) => {
    const { data } = await api.post<AuthResponse>('/auth/login', { email, password })
    saveAuth(data)
  }

  const register = async (name: string, email: string, password: string) => {
    const { data } = await api.post<AuthResponse>('/auth/register', { name, email, password })
    saveAuth(data)
  }

  const logout = async () => {
    try {
      await api.post('/auth/logout')
    } finally {
      clearSession()
    }
  }

  const value = useMemo<AuthContextValue>(() => ({
    user,
    loading,
    isAdmin: user?.roles.includes('ROLE_ADMIN') ?? false,
    login,
    register,
    logout,
  }), [user, loading])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const value = useContext(AuthContext)
  if (!value) throw new Error('useAuth must be used within AuthProvider')
  return value
}
