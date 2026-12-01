import { env } from './env.ts'
import { http, type HttpResult, type RequestOptions, TokenSource } from './http.ts'
import type {
  Cart,
  Category,
  Order,
  PageResponse,
  Product,
  ProductRequest,
} from './types.ts'

export class ShopApi {
  constructor(readonly tokens: TokenSource | null) {}

  async call<T>(
    method: string,
    path: string,
    options: Omit<RequestOptions, 'token'> = {},
  ): Promise<HttpResult<T>> {
    const token = this.tokens ? await this.tokens.get() : undefined
    return http<T>(method, `${env.shop}${path}`, { ...options, token })
  }

  async expect<T>(result: Promise<HttpResult<T>>, status: number): Promise<T> {
    const response = await result
    if (response.status !== status || response.json === null) {
      throw new Error(`expected ${status} with a JSON body, got ${response.status}: ${response.text.slice(0, 300)}`)
    }
    return response.json
  }

  categories(): Promise<Category[]> {
    return this.expect(this.call<Category[]>('GET', '/api/categories'), 200)
  }

  createProduct(request: ProductRequest): Promise<HttpResult<Product>> {
    return this.call<Product>('POST', '/api/products', { body: request })
  }

  async deleteProduct(id: number): Promise<number> {
    return (await this.call<null>('DELETE', `/api/products/${id}`)).status
  }

  searchProducts(search: string, size = 50): Promise<PageResponse<Product>> {
    return this.expect(
      this.call<PageResponse<Product>>('GET', `/api/products?search=${encodeURIComponent(search)}&size=${size}`),
      200,
    )
  }

  cart(): Promise<Cart> {
    return this.expect(this.call<Cart>('GET', '/api/cart'), 200)
  }

  async emptyCart(): Promise<void> {
    const cart = await this.cart()
    for (const item of cart.items) {
      await this.call('DELETE', `/api/cart/items/${item.productId}`)
    }
  }

  addToCart(productId: number, quantity: number): Promise<HttpResult<Cart>> {
    return this.call<Cart>('POST', '/api/cart/items', { body: { productId, quantity } })
  }

  placeOrder(): Promise<HttpResult<Order>> {
    return this.call<Order>('POST', '/api/orders')
  }
}
