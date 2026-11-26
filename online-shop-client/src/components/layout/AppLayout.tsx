import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { Button } from '@/components/ui/button'
import { useAuth } from '@/features/auth/useAuth'
import { cn } from '@/lib/utils'

function navClass({ isActive }: { isActive: boolean }) {
  return cn(
    'rounded-md px-3 py-1.5 text-sm font-medium hover:bg-muted',
    isActive && 'bg-muted text-primary',
  )
}

export function AppLayout() {
  const { user, can, logout } = useAuth()
  const navigate = useNavigate()

  function handleLogout() {
    logout()
    navigate('/')
  }

  return (
    <div className="min-h-screen">
      <header className="border-b border-border">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-4 gap-y-2 px-4 py-3">
          <span className="text-lg font-bold text-primary">Online Shop</span>
          <nav className="order-last flex w-full flex-wrap gap-1 sm:order-none sm:w-auto sm:flex-1" aria-label="Principal">
            <NavLink to="/" end className={navClass}>
              Catalog
            </NavLink>
            <NavLink to="/cart" className={navClass}>
              Coș
            </NavLink>
            <NavLink to="/orders" className={navClass}>
              Comenzi
            </NavLink>
            <NavLink to="/assistant" className={navClass}>
              Asistent
            </NavLink>
            {can('PRODUCT_WRITE') && (
              <NavLink to="/admin/products/new" className={navClass}>
                Admin
              </NavLink>
            )}
          </nav>
          <div className="ml-auto flex items-center gap-2 sm:ml-0">
            {user ? (
              <>
                <span className="text-sm text-muted-foreground" data-testid="user-name">
                  {user.fullName}
                </span>
                <Button variant="outline" size="sm" onClick={handleLogout} data-testid="logout">
                  Ieși din cont
                </Button>
              </>
            ) : (
              <Button size="sm" asChild>
                <NavLink to="/login" data-testid="login-link">
                  Autentificare
                </NavLink>
              </Button>
            )}
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-4 py-6">
        <Outlet />
      </main>
    </div>
  )
}
