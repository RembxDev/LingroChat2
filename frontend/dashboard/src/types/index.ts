// Typy użytkownika i autentykacji
export interface User {
  id: number
  email: string
  firstName: string | null
  lastName: string | null
  avatarUrl: string | null
  role: 'ADMIN' | 'AGENT'
  status: 'ONLINE' | 'AWAY' | 'OFFLINE'
}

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

// Typy czatu
export interface ChatSession {
  id: number
  status: 'PENDING' | 'ACTIVE' | 'CLOSED'
  startedAt: string
  endedAt: string | null
  customer: CustomerInfo
  assignedAgent: AgentInfo | null
  lastMessage: Message | null
  unreadCount: number
}

export interface CustomerInfo {
  id: number
  displayName: string
  pageUrl: string | null
}

export interface AgentInfo {
  id: number
  fullName: string
  avatarUrl: string | null
}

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

// Typy WebSocket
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

export interface ChatNotificationDTO {
  chatSessionId: number
  organizationId: number
  customerDisplayName: string
  pageUrl: string | null
  firstMessage: string | null
  action: 'NEW_CHAT' | 'CHAT_CLOSED'
}

// Typy API Key
export interface ApiKey {
  id: number
  name: string
  keyValue: string | null
  keyPreview: string
  allowedDomain: string | null
  isActive: boolean
  createdAt: string
  expiresAt: string | null
  lastUsedAt: string | null
}

export interface CreateApiKeyRequest {
  name: string
  allowedDomain?: string
}

// Typ informacji o dostępie do czatu
export interface ChatAccessInfo {
  chatSessionId: number
  canWrite: boolean
  isReadOnly: boolean
  assignedAgentId: number | null
  assignedAgentName: string | null
  status: 'PENDING' | 'ACTIVE' | 'CLOSED'
}

// Statystyki kolejki w czasie rzeczywistym z Redis
export interface QueueStats {
  waitingCount: number
  averageWaitTimeSeconds: number
  onlineAgentsCount: number
  onlineCustomersCount: number
}

// Typy notatek
export interface Note {
  id: number
  title: string
  content: string | null
  color: 'blue' | 'green' | 'yellow' | 'red' | 'purple'
  pinned: boolean
  createdAt: string
  updatedAt: string
}

export interface CreateNoteRequest {
  title: string
  content?: string
  color?: string
}

export interface UpdateNoteRequest {
  title?: string
  content?: string
  color?: string
  pinned?: boolean
}

// Typy ogłoszeń
export type AnnouncementPriority = 'LOW' | 'NORMAL' | 'HIGH' | 'URGENT'

export interface Announcement {
  id: number
  title: string
  content: string
  priority: AnnouncementPriority
  active: boolean
  expiresAt: string | null
  createdAt: string
  updatedAt: string
  authorName: string
}

export interface CreateAnnouncementRequest {
  title: string
  content: string
  priority?: AnnouncementPriority
  expiresAt?: string
}

export interface UpdateAnnouncementRequest {
  title?: string
  content?: string
  priority?: AnnouncementPriority
  expiresAt?: string
  active?: boolean
}

