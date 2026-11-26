import { Route, Routes } from 'react-router-dom'
import { AppLayout } from '@/components/layout/AppLayout'
import { LoginPage } from '@/features/auth/LoginPage'
import { RegisterPage } from '@/features/auth/RegisterPage'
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
        <Route path="login" element={<LoginPage />} />
        <Route path="register" element={<RegisterPage />} />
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
      </Route>
    </Routes>
  )
}
