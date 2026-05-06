import axios, { type AxiosInstance } from 'axios'

export interface AuthResponse {
  token: string
  tokenType: string
  userId: number
  email: string
  fullName: string
  role: 'ADMIN' | 'AGENT'
  organizationId: number
  organizationName: string
}

export interface LoginRequest {
  email: string
  password: string
}

export interface RegisterRequest {
  organizationName: string
  email: string
  password: string
  firstName?: string
  lastName?: string
  domain?: string
}

const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8081'

class ApiService {
  private client: AxiosInstance

  constructor() {
    this.client = axios.create({
      baseURL: API_URL,
      timeout: 10000,
      headers: {
        'Content-Type': 'application/json'
      }
    })
  }

  async login(data: LoginRequest): Promise<AuthResponse> {
    const response = await this.client.post<AuthResponse>('/api/auth/login', data)
    return response.data
  }

  async register(data: RegisterRequest): Promise<AuthResponse> {
    const response = await this.client.post<AuthResponse>('/api/auth/register', data)
    return response.data
  }
}

export const api = new ApiService()

