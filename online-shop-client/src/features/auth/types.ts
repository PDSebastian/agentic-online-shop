export interface User {
  id: number
  email: string
  fullName: string
  role: string
  authorities: string[]
}

export interface AuthResponse {
  token: string
  user: User
}

export interface LoginRequest {
  email: string
  password: string
}

export interface RegisterRequest {
  email: string
  password: string
  fullName: string
}
