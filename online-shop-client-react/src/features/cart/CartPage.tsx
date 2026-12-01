import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { errorMessage } from '@/lib/api'
import { formatPrice } from '@/lib/format'
import { placeOrder } from '@/features/orders/api'
import { getCart, removeCartItem, updateCartItem } from './api'
import type { Cart } from './types'

export function CartPage() {
  const navigate = useNavigate()
  const [cart, setCart] = useState<Cart | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [ordering, setOrdering] = useState(false)

  useEffect(() => {
    getCart()
      .then(setCart)
      .catch((e) => setError(errorMessage(e)))
      .finally(() => setLoading(false))
  }, [])

  async function handleQuantity(productId: number, value: string) {
    const quantity = Number(value)
    if (!Number.isInteger(quantity) || quantity < 1) return
    setError(null)
    try {
      setCart(await updateCartItem(productId, quantity))
    } catch (e) {
      setError(errorMessage(e))
    }
  }

  async function handleRemove(productId: number) {
    setError(null)
    try {
      await removeCartItem(productId)
      setCart(await getCart())
    } catch (e) {
      setError(errorMessage(e))
    }
  }

  async function handlePlaceOrder() {
    setOrdering(true)
    setError(null)
    try {
      await placeOrder()
      navigate('/orders')
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setOrdering(false)
    }
  }

  const items = cart?.items ?? []

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-2xl font-semibold">Coșul meu</h1>

      {error && (
        <Alert variant="destructive" data-testid="cart-error">
          {error}
        </Alert>
      )}

      {loading && <p className="text-muted-foreground">Se încarcă coșul...</p>}

      {!loading && cart && items.length === 0 && (
        <p className="text-muted-foreground" data-testid="cart-empty">
          Coșul este gol.
        </p>
      )}

      {cart && items.length > 0 && (
        <>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Produs</TableHead>
                <TableHead className="hidden sm:table-cell">Preț</TableHead>
                <TableHead>Cantitate</TableHead>
                <TableHead>Subtotal</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {items.map((item) => (
                <TableRow key={item.productId} data-testid="cart-row">
                  <TableCell className="font-medium">{item.name}</TableCell>
                  <TableCell className="hidden sm:table-cell">{formatPrice(item.unitPrice)}</TableCell>
                  <TableCell>
                    <Input
                      type="number"
                      min={1}
                      aria-label={`Cantitate ${item.name}`}
                      className="w-16"
                      defaultValue={item.quantity}
                      key={item.quantity}
                      onBlur={(e) => handleQuantity(item.productId, e.target.value)}
                      data-testid={`quantity-${item.productId}`}
                    />
                  </TableCell>
                  <TableCell className="whitespace-nowrap">{formatPrice(item.lineTotal)}</TableCell>
                  <TableCell>
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => handleRemove(item.productId)}
                      data-testid={`remove-${item.productId}`}
                    >
                      Șterge
                    </Button>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <p className="text-lg font-semibold" data-testid="cart-total">
              Total: {formatPrice(cart.total)}
            </p>
            <Button onClick={handlePlaceOrder} disabled={ordering} data-testid="place-order">
              {ordering ? 'Se plasează...' : 'Plasează comanda'}
            </Button>
          </div>
        </>
      )}
    </div>
  )
}
