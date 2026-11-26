import { AI_URL, request } from '@/lib/api'
import type { AskResponse } from './types'

export function ask(question: string) {
  return request<AskResponse>('/api/assistant/ask', {
    method: 'POST',
    body: { question },
    baseUrl: AI_URL,
  })
}
