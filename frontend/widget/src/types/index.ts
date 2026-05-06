// Konfiguracja widgetu
export interface WidgetConfig {
  organizationName: string
  widgetColor: string
  welcomeMessage: string
  agentsAvailable: boolean
}

// Odpowiedź z inicjalizacji widgetu
export interface WidgetInitResponse {
  customerSessionId: string
  chatSessionId: number | null
  config: WidgetConfig
}

// Sesja czatu
export interface ChatSession {
  id: number
  status: 'PENDING' | 'ACTIVE' | 'CLOSED'
  startedAt: string
  endedAt: string | null
}

// Wiadomość
export interface Message {
  id: number
  chatSessionId: number
  senderType: 'CUSTOMER' | 'AGENT' | 'SYSTEM'
  senderId: number | null
  senderName: string
  content: string
  messageType: 'TEXT' | 'IMAGE' | 'FILE' | 'SYSTEM'
  createdAt: string
  readAt: string | null
}

// Wiadomość WebSocket
export interface ChatMessageDTO {
  id?: number
  chatSessionId: number
  senderType: 'CUSTOMER' | 'AGENT' | 'SYSTEM'
  senderId?: number
  senderName: string
  content: string
  messageType: 'TEXT' | 'IMAGE' | 'FILE' | 'SYSTEM'
  createdAt?: string
  action: 'NEW_MESSAGE' | 'TYPING' | 'STOPPED_TYPING' | 'AGENT_JOINED' | 'CHAT_CLOSED'
}

// Request do wysyłania wiadomości
export interface SendMessageRequest {
  content: string
  messageType?: string
}

// Odpowiedź z utworzenia sesji czatu
export interface ChatSessionResponse {
  id: number
  status: 'PENDING' | 'ACTIVE' | 'CLOSED'
  startedAt: string
  endedAt: string | null
  customer: {
    id: number
    displayName: string
    pageUrl: string | null
  }
  assignedAgent: {
    id: number
    fullName: string
    avatarUrl: string | null
  } | null
  lastMessage: Message | null
  unreadCount: number
}

