import { ai } from '@/core/api/http';
import type { AskResponse } from './assistant.types';

export function ask(question: string): Promise<AskResponse> {
  return ai.post<AskResponse>('/api/assistant/ask', { question });
}
