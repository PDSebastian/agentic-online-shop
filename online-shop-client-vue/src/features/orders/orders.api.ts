import { api } from '@/core/api/http';
import type { Order } from './orders.types';

export function placeOrder(): Promise<Order> {
  return api.post<Order>('/api/orders');
}

export function getOrders(): Promise<Order[]> {
  return api.get<Order[]>('/api/orders');
}
