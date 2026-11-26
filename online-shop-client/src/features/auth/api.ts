import { request } from '@/lib/api'
import type { AuthResponse, LoginRequest, RegisterRequest, User } from './types'

export function login(body: LoginRequest) {
  return request<AuthResponse>('/api/auth/login', { method: 'POST', body })
}

export function register(body: RegisterRequest) {
  return request<AuthResponse>('/api/auth/register', { method: 'POST', body })
}

export function getMe() {
  return request<User>('/api/users/me')
}
