import { api } from '@/core/api/http';
import type { Category, PageResponse, Product, ProductQuery, ProductRequest } from './products.types';

export const PAGE_SIZE = 12;

export function getCategories(): Promise<Category[]> {
  return api.get<Category[]>('/api/categories');
}

export function getProducts(query: ProductQuery): Promise<PageResponse<Product>> {
  return api.get<PageResponse<Product>>('/api/products', {
    page: query.page,
    size: PAGE_SIZE,
    sort: query.sort,
    direction: query.direction,
    categoryId: query.categoryId || undefined,
    search: query.search || undefined,
  });
}

export function getProduct(id: string): Promise<Product> {
  return api.get<Product>(`/api/products/${id}`);
}

export function createProduct(body: ProductRequest): Promise<Product> {
  return api.post<Product>('/api/products', body);
}

export function updateProduct(id: string, body: ProductRequest): Promise<Product> {
  return api.put<Product>(`/api/products/${id}`, body);
}

export function deleteProduct(id: number): Promise<void> {
  return api.delete<void>(`/api/products/${id}`);
}
