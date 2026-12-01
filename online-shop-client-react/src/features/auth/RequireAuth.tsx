import { useEffect, useRef, type ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router-dom'
import { useAuth } from './useAuth'

interface RequireAuthProps {
  authority?: string
  children: ReactNode
}

export function RequireAuth({ authority, children }: RequireAuthProps) {
  const { user, authenticated, authFailed, login, can } = useAuth()
  const location = useLocation()
  const redirecting = useRef(false)
  const path = location.pathname + location.search

  useEffect(() => {
    if (authenticated || authFailed || redirecting.current) {
      return
    }
    redirecting.current = true
    login(path).finally(() => {
      redirecting.current = false
    })
  }, [authenticated, authFailed, path, login])

  if (!authenticated) {
    return null
  }
  if (!user) {
    return <Navigate to="/" replace />
  }
  if (authority && !can(authority)) {
    return <Navigate to="/forbidden" replace />
  }
  return children
}
