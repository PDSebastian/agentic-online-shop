import { request } from '@/lib/api'
import type { Cart } from './types'

export function getCart() {
  return request<Cart>('/api/cart')
}

export function addToCart(productId: number, quantity: number) {
  return request<Cart>('/api/cart/items', { method: 'POST', body: { productId, quantity } })
}

export function updateCartItem(productId: number, quantity: number) {
  return request<Cart>(`/api/cart/items/${productId}`, { method: 'PUT', body: { quantity } })
}

export function removeCartItem(productId: number) {
  return request<void>(`/api/cart/items/${productId}`, { method: 'DELETE' })
}
