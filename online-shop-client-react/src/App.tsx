import { Navigate, Route, Routes } from 'react-router-dom'
import { AppLayout } from '@/components/layout/AppLayout'
import { ForbiddenPage } from '@/features/auth/ForbiddenPage'
import { RequireAuth } from '@/features/auth/RequireAuth'
import { AssistantPage } from '@/features/assistant/AssistantPage'
import { CartPage } from '@/features/cart/CartPage'
import { OrdersPage } from '@/features/orders/OrdersPage'
import { ProductFormPage } from '@/features/products/ProductFormPage'
import { ProductListPage } from '@/features/products/ProductListPage'

export function App() {
  return (
    <Routes>
      <Route element={<AppLayout />}>
        <Route index element={<ProductListPage />} />
        <Route
          path="cart"
          element={
            <RequireAuth>
              <CartPage />
            </RequireAuth>
          }
        />
        <Route
          path="orders"
          element={
            <RequireAuth>
              <OrdersPage />
            </RequireAuth>
          }
        />
        <Route
          path="assistant"
          element={
            <RequireAuth>
              <AssistantPage />
            </RequireAuth>
          }
        />
        <Route
          path="admin/products/new"
          element={
            <RequireAuth authority="PRODUCT_WRITE">
              <ProductFormPage />
            </RequireAuth>
          }
        />
        <Route
          path="admin/products/:id/edit"
          element={
            <RequireAuth authority="PRODUCT_WRITE">
              <ProductFormPage />
            </RequireAuth>
          }
        />
        <Route path="forbidden" element={<ForbiddenPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  )
}
