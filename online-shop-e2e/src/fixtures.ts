import { test as base, expect } from '@playwright/test'
import { type Account, registerCustomer } from './accounts.ts'
import { ShopApi } from './api.ts'
import { env, requiredCredentials } from './env.ts'
import { PageGuard } from './guard.ts'
import { TokenSource, originOf } from './http.ts'
import type { Category, Product, ProductRequest, UserResponse } from './types.ts'

export interface ProductFactory {
  prefix: string
  create(slug: string, overrides?: Partial<ProductRequest>): Promise<Product>
}

interface WorkerFixtures {
  admin: ShopApi
  adminAccount: Pick<Account, 'email' | 'password' | 'fullName'>
  customer: Account
  otherCustomer: Account
  categories: Category[]
  products: ProductFactory
}

interface BrowserFixtures {
  guard: PageGuard
  clientUrl: string
}

export const test = base.extend<object, WorkerFixtures>({
  admin: [
    async ({}, use) => {
      const { email, password } = requiredCredentials()
      await use(new ShopApi(new TokenSource(email, password, 'mcp')))
    },
    { scope: 'worker' },
  ],

  adminAccount: [
    async ({ admin }, use) => {
      const { email, password } = requiredCredentials()
      const me = await admin.expect(admin.call<UserResponse>('GET', '/api/users/me'), 200)
      await use({ email, password, fullName: me.fullName })
    },
    { scope: 'worker' },
  ],

  customer: [
    async ({}, use, workerInfo) => {
      await use(await registerCustomer(`${workerInfo.project.name}-w${workerInfo.workerIndex}`))
    },
    { scope: 'worker' },
  ],

  otherCustomer: [
    async ({}, use, workerInfo) => {
      await use(await registerCustomer(`${workerInfo.project.name}-w${workerInfo.workerIndex}-b`))
    },
    { scope: 'worker' },
  ],

  categories: [
    async ({ admin }, use) => {
      await use(await admin.categories())
    },
    { scope: 'worker' },
  ],

  products: [
    async ({ admin, categories }, use, workerInfo) => {
      const prefix = `e2e-${env.runId}-${workerInfo.project.name}-w${workerInfo.workerIndex}-`
      const first = categories[0]
      if (!first) {
        throw new Error('the catalog has no categories')
      }
      await use({
        prefix,
        async create(slug, overrides = {}) {
          const response = await admin.createProduct({
            name: `${prefix}${slug}`,
            description: 'created by online-shop-e2e',
            price: 10,
            stock: 5,
            categoryId: first.id,
            ...overrides,
          })
          if (response.status !== 201 || !response.json) {
            throw new Error(`product ${prefix}${slug} not created: ${response.status} ${response.text.slice(0, 200)}`)
          }
          return response.json
        },
      })
      const leftovers = await admin.searchProducts(prefix)
      for (const product of leftovers.content) {
        await admin.deleteProduct(product.id)
      }
    },
    { scope: 'worker' },
  ],

})

export const browserTest = test.extend<BrowserFixtures>({
  clientUrl: async ({ baseURL }, use) => {
    if (!baseURL) {
      throw new Error('this test needs a project with a baseURL')
    }
    await use(baseURL)
  },

  guard: [
    async ({ page, baseURL }, use) => {
      const origins = [originOf(env.shop)]
      if (baseURL) {
        origins.push(originOf(baseURL))
      }
      const guard = new PageGuard(origins)
      guard.watch(page)
      await use(guard)
      guard.assertClean()
    },
    { auto: true },
  ],
})

export { expect }
