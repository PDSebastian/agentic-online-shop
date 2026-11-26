import { request } from '@/lib/api'
import type { Order } from './types'

export function placeOrder() {
  return request<Order>('/api/orders', { method: 'POST' })
}

export function getOrders() {
  return request<Order[]>('/api/orders')
}
