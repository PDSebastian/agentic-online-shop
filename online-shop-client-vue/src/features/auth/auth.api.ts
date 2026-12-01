import { api } from '@/core/api/http';
import type { User } from './auth.types';

export function getMe(): Promise<User> {
  return api.get<User>('/api/users/me');
}
