import { api } from '@/core/api/http';
import type { Cart } from './cart.types';

export function getCart(): Promise<Cart> {
  return api.get<Cart>('/api/cart');
}

export function addToCart(productId: number, quantity: number): Promise<Cart> {
  return api.post<Cart>('/api/cart/items', { productId, quantity });
}

export function updateItem(productId: number, quantity: number): Promise<Cart> {
  return api.put<Cart>(`/api/cart/items/${productId}`, { quantity });
}

export function removeItem(productId: number): Promise<void> {
  return api.delete<void>(`/api/cart/items/${productId}`);
}
