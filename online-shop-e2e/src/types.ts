export interface Category {
  id: number
  name: string
}

export interface Product {
  id: number
  name: string
  description: string
  price: number
  stock: number
  createdAt: string
  category: Category
}

export interface ProductRequest {
  name: string
  description: string
  price: number
  stock: number
  categoryId: number
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface CartItem {
  productId: number
  name: string
  unitPrice: number
  quantity: number
  lineTotal: number
}

export interface Cart {
  items: CartItem[]
  total: number
}

export interface OrderItem {
  productId: number | null
  productName: string
  unitPrice: number
  quantity: number
  lineTotal: number
}

export interface Order {
  id: number
  status: string
  total: number
  createdAt: string
  customerEmail: string
  items: OrderItem[]
}

export interface ProblemDetail {
  status: number
  title: string
  detail: string
  errors?: Record<string, string>
}

export interface UserResponse {
  id: string
  email: string
  fullName: string
  roles: string[]
  authorities: string[]
}
