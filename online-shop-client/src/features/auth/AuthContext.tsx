import { useEffect, useState, type ReactNode } from 'react'
import { clearToken, getToken, setToken } from '@/lib/api'
import * as authApi from './api'
import { AuthContext } from './useAuth'
import type { AuthResponse, LoginRequest, RegisterRequest, User } from './types'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(getToken() !== null)

  useEffect(() => {
    if (getToken() === null) {
      return
    }
    authApi
      .getMe()
      .then(setUser)
      .catch(clearToken)
      .finally(() => setLoading(false))
  }, [])

  function saveSession(response: AuthResponse) {
    setToken(response.token)
    setUser(response.user)
  }

  async function login(body: LoginRequest) {
    saveSession(await authApi.login(body))
  }

  async function register(body: RegisterRequest) {
    saveSession(await authApi.register(body))
  }

  function logout() {
    clearToken()
    setUser(null)
  }

  function can(authority: string) {
    return user?.authorities.includes(authority) ?? false
  }

  return (
    <AuthContext.Provider value={{ user, loading, login, register, logout, can }}>
      {children}
    </AuthContext.Provider>
  )
}
