import axios, { type AxiosInstance } from 'axios'
import type {
  AuthResponse,
  LoginRequest,
  RegisterRequest,
  ChatSession,
  Message,
  ApiKey,
  CreateApiKeyRequest,
  ChatAccessInfo,
  QueueStats,
  Note,
  CreateNoteRequest,
  UpdateNoteRequest,
  Announcement,
  CreateAnnouncementRequest,
  UpdateAnnouncementRequest
} from '../types'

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

    // Interceptor do dodawania tokena
    this.client.interceptors.request.use((config) => {
      const token = localStorage.getItem('token')
      if (token) {
        config.headers.Authorization = `Bearer ${token}`
      }
      return config
    })


    this.client.interceptors.response.use(
      (response) => response,
      (error) => {
        if (error.response?.status === 401 || error.response?.status === 403) {
          const token = localStorage.getItem('token')
          if (!token) {
            return Promise.reject(error)
          }

          // Token istnieje ale jest 401/403 - sesja wygasła
          if (error.response?.status === 401) {
            localStorage.removeItem('token')
            localStorage.removeItem('user')
            window.location.href = '/login'
          }
        }
        return Promise.reject(error)
      }
    )
  }

  // ===== AUTH =====
  async login(data: LoginRequest): Promise<AuthResponse> {
    const response = await this.client.post<AuthResponse>('/api/auth/login', data)
    return response.data
  }

  async register(data: RegisterRequest): Promise<AuthResponse> {
    const response = await this.client.post<AuthResponse>('/api/auth/register', data)
    return response.data
  }

  // ===== CHATS =====
  async getChats(): Promise<ChatSession[]> {
    const response = await this.client.get<ChatSession[]>('/api/chats')
    return response.data
  }

  async getChatMessages(chatSessionId: number): Promise<Message[]> {
    const response = await this.client.get<Message[]>(`/api/chats/${chatSessionId}/messages`)
    return response.data
  }

  async sendMessage(chatSessionId: number, content: string): Promise<Message> {
    const response = await this.client.post<Message>(`/api/chats/${chatSessionId}/messages`, {
      content,
      messageType: 'TEXT'
    })
    return response.data
  }

  async assignToChat(chatSessionId: number): Promise<ChatSession> {
    const response = await this.client.post<ChatSession>(`/api/chats/${chatSessionId}/assign`)
    return response.data
  }

  async closeChat(chatSessionId: number): Promise<void> {
    await this.client.post(`/api/chats/${chatSessionId}/close`)
  }

  async getChatAccess(chatSessionId: number): Promise<ChatAccessInfo> {
    const response = await this.client.get<ChatAccessInfo>(`/api/chats/${chatSessionId}/access`)
    return response.data
  }

  // ===== QUEUE STATS (Redis) =====
  async getQueueStats(): Promise<QueueStats> {
    const response = await this.client.get<QueueStats>('/api/analytics/queue')
    return response.data
  }

  // ===== PRESENCE (Redis) =====
  async setAgentOnline(): Promise<void> {
    await this.client.post('/api/presence/agent/online')
  }

  async setAgentOffline(): Promise<void> {
    await this.client.post('/api/presence/agent/offline')
  }

  async refreshAgentHeartbeat(): Promise<void> {
    await this.client.post('/api/presence/agent/heartbeat')
  }

  // ===== API KEYS =====
  async getApiKeys(): Promise<ApiKey[]> {
    const response = await this.client.get<ApiKey[]>('/api/api-keys')
    return response.data
  }

  async createApiKey(data: CreateApiKeyRequest): Promise<ApiKey> {
    const response = await this.client.post<ApiKey>('/api/api-keys', data)
    return response.data
  }

  async deleteApiKey(keyId: number): Promise<void> {
    await this.client.delete(`/api/api-keys/${keyId}`)
  }

  // ===== TEAM =====
  async getTeamMembers(): Promise<any[]> {
    const response = await this.client.get<any[]>('/api/team')
    return response.data
  }

  async addTeamMember(data: {
    firstName: string
    lastName: string
    email: string
    password: string
    role: 'ADMIN' | 'AGENT'
  }): Promise<any> {
    const response = await this.client.post('/api/team', data)
    return response.data
  }

  async updateTeamMember(memberId: number, data: {
    firstName?: string
    lastName?: string
    role?: 'ADMIN' | 'AGENT'
  }): Promise<any> {
    const response = await this.client.put(`/api/team/${memberId}`, data)
    return response.data
  }

  async removeTeamMember(memberId: number): Promise<void> {
    await this.client.delete(`/api/team/${memberId}`)
  }

  // ===== ANALYTICS =====
  async getAnalytics(days: number = 30): Promise<AnalyticsResponse> {
    const response = await this.client.get<AnalyticsResponse>('/api/analytics', {
      params: { days }
    })
    return response.data
  }

  // ===== SETTINGS =====
  async getSettings(): Promise<SettingsResponse> {
    const response = await this.client.get<SettingsResponse>('/api/settings')
    return response.data
  }

  async updateSettings(data: UpdateSettingsRequest): Promise<SettingsResponse> {
    const response = await this.client.put<SettingsResponse>('/api/settings', data)
    return response.data
  }

  // ===== NOTES =====
  async getNotes(): Promise<Note[]> {
    const response = await this.client.get<Note[]>('/api/notes')
    return response.data
  }

  async getNote(id: number): Promise<Note> {
    const response = await this.client.get<Note>(`/api/notes/${id}`)
    return response.data
  }

  async createNote(data: CreateNoteRequest): Promise<Note> {
    const response = await this.client.post<Note>('/api/notes', data)
    return response.data
  }

  async updateNote(id: number, data: UpdateNoteRequest): Promise<Note> {
    const response = await this.client.put<Note>(`/api/notes/${id}`, data)
    return response.data
  }

  async toggleNotePin(id: number): Promise<Note> {
    const response = await this.client.post<Note>(`/api/notes/${id}/toggle-pin`)
    return response.data
  }

  async deleteNote(id: number): Promise<void> {
    await this.client.delete(`/api/notes/${id}`)
  }

  // ===== ANNOUNCEMENTS =====
  async getActiveAnnouncements(): Promise<Announcement[]> {
    const response = await this.client.get<Announcement[]>('/api/announcements')
    return response.data
  }

  async getAllAnnouncements(): Promise<Announcement[]> {
    const response = await this.client.get<Announcement[]>('/api/announcements/all')
    return response.data
  }

  async getAnnouncement(id: number): Promise<Announcement> {
    const response = await this.client.get<Announcement>(`/api/announcements/${id}`)
    return response.data
  }

  async createAnnouncement(data: CreateAnnouncementRequest): Promise<Announcement> {
    const response = await this.client.post<Announcement>('/api/announcements', data)
    return response.data
  }

  async updateAnnouncement(id: number, data: UpdateAnnouncementRequest): Promise<Announcement> {
    const response = await this.client.put<Announcement>(`/api/announcements/${id}`, data)
    return response.data
  }

  async deactivateAnnouncement(id: number): Promise<Announcement> {
    const response = await this.client.post<Announcement>(`/api/announcements/${id}/deactivate`)
    return response.data
  }

  async deleteAnnouncement(id: number): Promise<void> {
    await this.client.delete(`/api/announcements/${id}`)
  }

  async getAnnouncementCount(): Promise<number> {
    const response = await this.client.get<{ count: number }>('/api/announcements/count')
    return response.data.count
  }
}

// Typy dla ustawień
export interface SettingsResponse {
  widgetColor: string
  welcomeMessage: string
  organizationName: string
  domain: string | null
}

export interface UpdateSettingsRequest {
  widgetColor?: string
  welcomeMessage?: string
}

// Typy dla analityki
export interface AnalyticsResponse {
  totalConversations: number
  totalMessages: number
  averageResponseTime: number
  customerSatisfactionScore: number
  resolutionRate: number
  conversationsChange: number
  messagesChange: number
  responseTimeChange: number
  satisfactionChange: number
  dailyStats: DailyStats[]
  hourlyStats: HourlyStats[]
  agentPerformance: AgentPerformance[]
  conversationsByChannel: Record<string, number>
  topTopics: TopicStats[]
  responseTimeStats: ResponseTimeStats
}

export interface DailyStats {
  date: string
  conversations: number
  messages: number
  resolvedChats: number
  avgResponseTime: number
}

export interface HourlyStats {
  hour: number
  conversations: number
  avgWaitTime: number
}

export interface AgentPerformance {
  agentId: number
  agentName: string
  avatarUrl: string | null
  handledChats: number
  avgResponseTime: number
  satisfactionScore: number
  totalMessages: number
}

export interface TopicStats {
  topic: string
  count: number
  percentage: number
}

export interface ResponseTimeStats {
  average: number
  median: number
  percentile90: number
  min: number
  max: number
}


export const api = new ApiService()

