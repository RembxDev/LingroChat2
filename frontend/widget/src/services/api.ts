import axios, { type AxiosInstance } from 'axios'
import type { WidgetInitResponse, ChatSessionResponse, Message, SendMessageRequest } from '../types'

class ApiService {
  private client: AxiosInstance
  private apiKey: string = ''
  private customerSessionId: string = ''
  private baseUrl: string = ''

  constructor() {
    this.client = axios.create({
      timeout: 10000,
      headers: {
        'Content-Type': 'application/json'
      }
    })
  }

  init(apiKey: string, baseUrl: string = '') {
    this.apiKey = apiKey
    this.baseUrl = baseUrl || window.location.origin
    this.client.defaults.baseURL = this.baseUrl

    // Załaduj istniejący sessionId z localStorage
    const storedSessionId = this.getStoredSessionId()
    if (storedSessionId) {
      this.customerSessionId = storedSessionId
    }

    // Dodaj interceptor dla nagłówków
    this.client.interceptors.request.use((config) => {
      config.headers['X-API-Key'] = this.apiKey
      if (this.customerSessionId) {
        config.headers['X-Customer-Session'] = this.customerSessionId
      }
      return config
    })
  }

  setCustomerSessionId(sessionId: string) {
    this.customerSessionId = sessionId
    // Zapisz w localStorage
    localStorage.setItem('lingro_customer_session', sessionId)
  }

  getStoredSessionId(): string | null {
    return localStorage.getItem('lingro_customer_session')
  }

  async initWidget(): Promise<WidgetInitResponse> {
    const storedSessionId = this.getStoredSessionId()

    const response = await this.client.post<WidgetInitResponse>('/api/widget/init', {
      pageUrl: window.location.href,
      userAgent: navigator.userAgent
    }, {
      headers: storedSessionId ? { 'X-Customer-Session': storedSessionId } : {}
    })

    this.setCustomerSessionId(response.data.customerSessionId)
    return response.data
  }

  async startChat(firstMessage: string): Promise<ChatSessionResponse> {
    const response = await this.client.post<ChatSessionResponse>('/api/widget/chat/start', {
      content: firstMessage,
      messageType: 'TEXT'
    } as SendMessageRequest)

    return response.data
  }

  async sendMessage(chatSessionId: number, content: string): Promise<Message> {
    const response = await this.client.post<Message>(
      `/api/widget/chat/${chatSessionId}/messages`,
      {
        content,
        messageType: 'TEXT'
      } as SendMessageRequest
    )

    return response.data
  }

  async getMessages(chatSessionId: number): Promise<Message[]> {
    const response = await this.client.get<Message[]>(
      `/api/widget/chat/${chatSessionId}/messages`
    )

    return response.data
  }

  async rateChat(chatSessionId: number, rating: number, comment?: string): Promise<void> {
    await this.client.post(`/api/widget/chat/${chatSessionId}/rate`, {
      rating,
      comment: comment || null
    })
  }

  getBaseUrl(): string {
    return this.baseUrl
  }
}

export const apiService = new ApiService()

