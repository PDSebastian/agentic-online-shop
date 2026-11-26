import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router-dom'
import { Alert } from '@/components/ui/alert'
import { useAuth } from './useAuth'

interface RequireAuthProps {
  authority?: string
  children: ReactNode
}

export function RequireAuth({ authority, children }: RequireAuthProps) {
  const { user, loading, can } = useAuth()
  const location = useLocation()

  if (loading) {
    return <p className="text-muted-foreground">Se încarcă...</p>
  }
  if (!user) {
    return <Navigate to="/login" state={{ from: location.pathname }} replace />
  }
  if (authority && !can(authority)) {
    return <Alert variant="destructive">Nu ai permisiunea să vezi această pagină.</Alert>
  }
  return children
}
