import { env } from './env.ts'

export const MCP_URL = `${env.shop}/mcp`

export interface JsonRpcError {
  code: number
  message: string
}

export interface ToolContent {
  type: string
  text: string
}

export interface JsonRpcMessage {
  jsonrpc: string
  id?: number
  result?: { tools?: { name: string }[]; content?: ToolContent[]; isError?: boolean }
  error?: JsonRpcError
  code?: number
  message?: string
}

export interface McpReply {
  status: number
  headers: Headers
  text: string
  message: JsonRpcMessage | null
}

function parseMessage(text: string): JsonRpcMessage | null {
  const candidates = text
    .split('\n')
    .map((line) => (line.startsWith('data:') ? line.slice(5).trim() : line.trim()))
    .filter((line) => line.startsWith('{'))
  const last = candidates.at(-1)
  if (!last) {
    return null
  }
  try {
    return JSON.parse(last) as JsonRpcMessage
  } catch {
    return null
  }
}

export async function mcpPost(
  body: unknown,
  options: { token?: string; session?: string } = {},
): Promise<McpReply> {
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    Accept: 'application/json, text/event-stream',
  }
  if (options.token) {
    headers['Authorization'] = `Bearer ${options.token}`
  }
  if (options.session) {
    headers['Mcp-Session-Id'] = options.session
  }
  const response = await fetch(MCP_URL, {
    method: 'POST',
    headers,
    body: typeof body === 'string' ? body : JSON.stringify(body),
    signal: AbortSignal.timeout(30_000),
  })
  const text = await response.text()
  return { status: response.status, headers: response.headers, text, message: parseMessage(text) }
}

export class McpSession {
  private nextId = 2

  private constructor(
    readonly token: string,
    readonly sessionId: string,
  ) {}

  static async open(token: string): Promise<McpSession> {
    const reply = await mcpPost(
      {
        jsonrpc: '2.0',
        id: 1,
        method: 'initialize',
        params: {
          protocolVersion: '2025-06-18',
          capabilities: {},
          clientInfo: { name: 'online-shop-e2e', version: '0.0.0' },
        },
      },
      { token },
    )
    const sessionId = reply.headers.get('mcp-session-id')
    if (reply.status !== 200 || !sessionId) {
      throw new Error(`MCP initialize failed: ${reply.status} ${reply.text.slice(0, 200)}`)
    }
    await mcpPost({ jsonrpc: '2.0', method: 'notifications/initialized' }, { token, session: sessionId })
    return new McpSession(token, sessionId)
  }

  request(method: string, params: unknown = {}): Promise<McpReply> {
    return mcpPost(
      { jsonrpc: '2.0', id: this.nextId++, method, params },
      { token: this.token, session: this.sessionId },
    )
  }

  async tools(): Promise<string[]> {
    const reply = await this.request('tools/list')
    return (reply.message?.result?.tools ?? []).map((tool) => tool.name).sort()
  }

  callTool(name: string, args: Record<string, unknown> = {}): Promise<McpReply> {
    return this.request('tools/call', { name, arguments: args })
  }
}

export function protocolError(reply: McpReply): JsonRpcError | null {
  const message = reply.message
  if (message?.error) {
    return message.error
  }
  if (typeof message?.code === 'number' && typeof message.message === 'string') {
    return { code: message.code, message: message.message }
  }
  return null
}

export function toolText(reply: McpReply): string {
  return (reply.message?.result?.content ?? []).map((part) => part.text).join('\n')
}
