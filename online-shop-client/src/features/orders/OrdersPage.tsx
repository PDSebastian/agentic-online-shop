import { useEffect, useState } from 'react'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { errorMessage } from '@/lib/api'
import { formatDate, formatPrice } from '@/lib/format'
import { getOrders } from './api'
import type { Order } from './types'

const statusLabels: Record<string, string> = {
  NEW: 'Nouă',
  PAID: 'Plătită',
  SHIPPED: 'Expediată',
  CANCELLED: 'Anulată',
}

export function OrdersPage() {
  const [orders, setOrders] = useState<Order[] | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    getOrders()
      .then(setOrders)
      .catch((e) => setError(errorMessage(e)))
  }, [])

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-2xl font-semibold">Comenzile mele</h1>

      {error && (
        <Alert variant="destructive" data-testid="orders-error">
          {error}
        </Alert>
      )}

      {!orders && !error && <p className="text-muted-foreground">Se încarcă comenzile...</p>}

      {orders && orders.length === 0 && (
        <p className="text-muted-foreground" data-testid="orders-empty">
          Nu ai nicio comandă.
        </p>
      )}

      {orders?.map((order) => (
        <Card key={order.id} data-testid="order-card">
          <CardHeader className="flex-row flex-wrap items-center justify-between">
            <CardTitle>
              Comanda #{order.id} · {formatDate(order.createdAt)}
            </CardTitle>
            <Badge data-testid="order-status">{statusLabels[order.status] ?? order.status}</Badge>
          </CardHeader>
          <CardContent>
            <ul className="flex flex-col gap-1 text-sm">
              {order.items.map((item) => (
                <li key={`${item.productName}-${item.unitPrice}`} className="flex justify-between gap-2">
                  <span>
                    {item.productName} × {item.quantity}
                  </span>
                  <span>{formatPrice(item.lineTotal)}</span>
                </li>
              ))}
            </ul>
            <p className="mt-3 font-semibold">Total: {formatPrice(order.total)}</p>
          </CardContent>
        </Card>
      ))}
    </div>
  )
}
