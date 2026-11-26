import { request } from '@/lib/api'
import type { Category, PageResponse, Product, ProductQuery, ProductRequest } from './types'

export function getCategories() {
  return request<Category[]>('/api/categories')
}

export function getProducts(query: ProductQuery) {
  const params = new URLSearchParams({
    page: String(query.page),
    size: '12',
    sort: query.sort,
    direction: query.direction,
  })
  if (query.categoryId) {
    params.set('categoryId', query.categoryId)
  }
  if (query.search) {
    params.set('search', query.search)
  }
  return request<PageResponse<Product>>(`/api/products?${params}`)
}

export function getProduct(id: string) {
  return request<Product>(`/api/products/${id}`)
}

export function createProduct(body: ProductRequest) {
  return request<Product>('/api/products', { method: 'POST', body })
}

export function updateProduct(id: string, body: ProductRequest) {
  return request<Product>(`/api/products/${id}`, { method: 'PUT', body })
}

export function deleteProduct(id: number) {
  return request<void>(`/api/products/${id}`, { method: 'DELETE' })
}
