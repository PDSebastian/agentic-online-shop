import { randomUUID } from 'node:crypto'
import { test, expect } from '../../src/fixtures.ts'
import { env } from '../../src/env.ts'
import { http, passwordGrant } from '../../src/http.ts'
import { MCP_URL, McpSession, mcpPost, protocolError, toolText } from '../../src/mcp.ts'
import type { Order } from '../../src/types.ts'

const PROTOCOL_LEAK = /stackTrace|\bat [\w.$]+\([\w$]+\.java:\d+\)|Exception in thread|java\.lang\./

const ALL_TOOLS = ['get_order', 'get_product', 'list_categories', 'list_my_orders', 'search_products']
const CUSTOMER_TOOLS = ['get_product', 'list_categories', 'list_my_orders', 'search_products']

test('fără token: 401 cu WWW-Authenticate către metadatele resursei', async () => {
  const reply = await mcpPost({ jsonrpc: '2.0', id: 1, method: 'tools/list' })

  expect(reply.status).toBe(401)
  expect(reply.headers.get('www-authenticate')).toContain(
    `resource_metadata="${env.shop}/.well-known/oauth-protected-resource/mcp"`,
  )
})

test('token invalid: 401 cu error="invalid_token"', async () => {
  const reply = await mcpPost({ jsonrpc: '2.0', id: 1, method: 'tools/list' }, { token: 'not.a.token' })

  expect(reply.status).toBe(401)
  expect(reply.headers.get('www-authenticate')).toContain('error="invalid_token"')
})

test('token fără scope-ul mcp este refuzat', async ({ customer }) => {
  const { accessToken } = await passwordGrant(customer.email, customer.password, 'openid')

  const reply = await mcpPost({ jsonrpc: '2.0', id: 1, method: 'tools/list' }, { token: accessToken })

  expect(reply.status).toBe(401)
})

test('clientul vede 4 unelte și get_order îi este refuzat cu mesaj', async ({ customer }) => {
  const { accessToken } = await passwordGrant(customer.email, customer.password, 'mcp')
  const session = await McpSession.open(accessToken)

  expect(await session.tools()).toEqual(CUSTOMER_TOOLS)
  const denied = await session.callTool('get_order', { id: 1 })

  expect(denied.message?.result?.isError).toBe(true)
  const text = toolText(denied)
  expect(text).toContain('Access denied: missing permission orders.read')
  expect(text).toContain('Ask an administrator to grant this permission in Keycloak')
  expect(text).not.toMatch(PROTOCOL_LEAK)
})

test('adminul vede 5 unelte și citește comanda clientului', async ({ customer, adminAccount, products }) => {
  const product = await products.create('mcp-order', { price: 7, stock: 5 })
  await customer.api.emptyCart()
  expect((await customer.api.addToCart(product.id, 1)).status).toBe(200)
  const placed = await customer.api.placeOrder()
  expect(placed.status).toBe(201)
  const order = placed.json as Order
  const { accessToken } = await passwordGrant(adminAccount.email, adminAccount.password, 'mcp')
  const session = await McpSession.open(accessToken)

  expect(await session.tools()).toEqual(ALL_TOOLS)
  const reply = await session.callTool('get_order', { id: order.id })

  expect(reply.message?.result?.isError).not.toBe(true)
  const text = toolText(reply)
  expect(text).toContain(customer.email)
  expect(text).toContain(product.name)
  const own = await session.callTool('list_my_orders')
  expect(toolText(own)).not.toContain(customer.email)
})

test('clientul își vede doar comenzile lui prin list_my_orders', async ({ customer, otherCustomer, products }) => {
  const product = await products.create('mcp-own', { price: 3, stock: 5 })
  await customer.api.emptyCart()
  expect((await customer.api.addToCart(product.id, 1)).status).toBe(200)
  expect((await customer.api.placeOrder()).status).toBe(201)
  const mine = await McpSession.open((await passwordGrant(customer.email, customer.password, 'mcp')).accessToken)
  const theirs = await McpSession.open((await passwordGrant(otherCustomer.email, otherCustomer.password, 'mcp')).accessToken)

  const mineText = toolText(await mine.callTool('list_my_orders'))
  const theirsText = toolText(await theirs.callTool('list_my_orders'))

  expect(mineText).toContain(product.name)
  expect(theirsText).not.toContain(product.name)
})

test('argumentul necunoscut este refuzat, nu ignorat', async ({ customer }) => {
  const session = await McpSession.open((await passwordGrant(customer.email, customer.password, 'mcp')).accessToken)

  const reply = await session.callTool('search_products', { query: 'monitor' })

  expect(reply.message?.result?.isError).toBe(true)
  expect(toolText(reply)).toContain('query')
  expect(toolText(reply)).not.toMatch(PROTOCOL_LEAK)
})

test('erorile de protocol sunt JSON-RPC fără stackTrace', async ({ customer }) => {
  const { accessToken } = await passwordGrant(customer.email, customer.password, 'mcp')
  const session = await McpSession.open(accessToken)
  const replies = [
    await session.callTool('nu_exista'),
    await session.request('metoda/necunoscuta'),
    await mcpPost({ jsonrpc: '2.0', id: 9, method: 'tools/list' }, { token: accessToken }),
    await mcpPost({ jsonrpc: '2.0', id: 9, method: 'tools/list' }, { token: accessToken, session: randomUUID() }),
    await mcpPost('{not json', { token: accessToken, session: session.sessionId }),
  ]

  for (const reply of replies) {
    expect(reply.text).not.toMatch(PROTOCOL_LEAK)
  }
  expect(replies[2]?.status).toBe(400)
  expect(replies[3]?.status).toBe(404)
  for (const reply of [replies[2], replies[3]]) {
    const error = reply ? protocolError(reply) : null
    expect(error?.message).toBeTruthy()
    expect(typeof error?.code).toBe('number')
  }
})

for (const path of ['/.well-known/oauth-protected-resource', '/.well-known/oauth-protected-resource/mcp']) {
  test(`${path} publică adresele țintei`, async () => {
    const response = await http<{
      resource: string
      authorization_servers: string[]
      scopes_supported: string[]
    }>('GET', `${env.shop}${path}`)

    expect(response.status).toBe(200)
    expect(response.json?.resource).toBe(MCP_URL)
    expect(response.json?.authorization_servers).toContain(`${env.shop}/realms/online-shop`)
    expect(response.json?.scopes_supported).toContain('mcp')
  })
}
