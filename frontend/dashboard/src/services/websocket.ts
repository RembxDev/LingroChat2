import { Client, type IMessage } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import type { ChatMessageDTO, ChatNotificationDTO } from '../types'
import { api } from './api'

const WS_URL = import.meta.env.VITE_API_URL || 'http://localhost:8081'
const debugLog = (...args: unknown[]) => {
  if (import.meta.env.DEV) {
    console.debug(...args)
  }
}

type MessageHandler = (message: ChatMessageDTO) => void
type NotificationHandler = (notification: ChatNotificationDTO) => void

class WebSocketService {
  private client: Client | null = null
  private connected: boolean = false
  private organizationId: number | null = null
  private chatSubscriptions: Map<number, () => void> = new Map()
  private orgSubscription: (() => void) | null = null
  private heartbeatInterval: number | null = null

  private messageHandlers: Map<number, MessageHandler[]> = new Map()
  private notificationHandlers: NotificationHandler[] = []

  connect(organizationId: number): Promise<void> {
    return new Promise((resolve, reject) => {
      if (this.connected && this.client) {
        resolve()
        return
      }

      this.organizationId = organizationId
      const wsUrl = `${WS_URL}/ws`

      const token = localStorage.getItem('token')

      this.client = new Client({
        webSocketFactory: () => new SockJS(wsUrl),

        connectHeaders: token ? {
          'Authorization': `Bearer ${token}`
        } : {},
        reconnectDelay: 5000,
        heartbeatIncoming: 4000,
        heartbeatOutgoing: 4000,
        debug: (str) => debugLog('[WS]', str),
        onConnect: () => {
          this.connected = true
          debugLog('[Dashboard] WebSocket connected')
          this.subscribeToOrganization()
          this.registerAgentOnline()
          resolve()
        },
        onDisconnect: () => {
          this.connected = false
          debugLog('[Dashboard] WebSocket disconnected')
          this.stopHeartbeat()
        },
        onStompError: (frame) => {
          console.error('[Dashboard] WebSocket error:', frame)
          reject(new Error(frame.headers['message']))
        }
      })

      this.client.activate()
    })
  }

  private async registerAgentOnline() {
    try {
      await api.setAgentOnline()
      debugLog('[Dashboard] Agent registered as online')
      this.startHeartbeat()
    } catch (error) {
      console.warn('[Dashboard] Failed to register agent online:', error)
    }
  }

  private startHeartbeat() {
    if (this.heartbeatInterval) return
    this.heartbeatInterval = window.setInterval(async () => {
      try {
        await api.refreshAgentHeartbeat()
      } catch (error) {
        console.warn('[Dashboard] Heartbeat failed:', error)
      }
    }, 120000)
  }

  private stopHeartbeat() {
    if (this.heartbeatInterval) {
      clearInterval(this.heartbeatInterval)
      this.heartbeatInterval = null
    }
  }

  private typingSubscription: (() => void) | null = null
  private typingHandler: ((data: TypingStatusResponse) => void) | null = null

  private subscribeToOrganization() {
    if (!this.client || !this.connected || !this.organizationId) return

    const chatsDestination = `/topic/organization.${this.organizationId}.chats`
    debugLog('[Dashboard] Subscribing to organization chats:', chatsDestination)

    const chatsSubscription = this.client.subscribe(chatsDestination, (message: IMessage) => {
      try {
        const data: ChatNotificationDTO = JSON.parse(message.body)
        this.notificationHandlers.forEach(handler => handler(data))
      } catch (e) {
        console.error('[Dashboard] Error parsing notification:', e)
      }
    })

    this.orgSubscription = () => chatsSubscription.unsubscribe()

    const typingDestination = `/topic/organization.${this.organizationId}.typing`
    debugLog('[Dashboard] Subscribing to organization typing:', typingDestination)

    const typingSubscription = this.client.subscribe(typingDestination, (message: IMessage) => {
      debugLog('[Dashboard] Received typing message:', message.body)
      try {
        const data: TypingStatusResponse = JSON.parse(message.body)
        if (this.typingHandler) {
          this.typingHandler(data)
        }
      } catch (e) {
        console.error('[Dashboard] Error parsing typing status:', e)
      }
    })

    this.typingSubscription = () => typingSubscription.unsubscribe()
  }

  subscribeToChat(chatSessionId: number, handler: MessageHandler): () => void {
    if (!this.client || !this.connected) {
      console.error('[Dashboard] WebSocket not connected')
      return () => {}
    }

    if (!this.chatSubscriptions.has(chatSessionId)) {
      const destination = `/topic/chat.${chatSessionId}`

      const subscription = this.client.subscribe(destination, (message: IMessage) => {
        try {
          const data: ChatMessageDTO = JSON.parse(message.body)
          const handlers = this.messageHandlers.get(chatSessionId)
          handlers?.forEach(h => h(data))
        } catch (e) {
          console.error('[Dashboard] Error parsing message:', e)
        }
      })

      this.chatSubscriptions.set(chatSessionId, () => subscription.unsubscribe())
    }

    if (!this.messageHandlers.has(chatSessionId)) {
      this.messageHandlers.set(chatSessionId, [])
    }
    this.messageHandlers.get(chatSessionId)!.push(handler)

    return () => {
      const handlers = this.messageHandlers.get(chatSessionId)
      if (handlers) {
        const index = handlers.indexOf(handler)
        if (index > -1) {
          handlers.splice(index, 1)
        }
        if (handlers.length === 0) {
          const unsub = this.chatSubscriptions.get(chatSessionId)
          unsub?.()
          this.chatSubscriptions.delete(chatSessionId)
          this.messageHandlers.delete(chatSessionId)
        }
      }
    }
  }

  onNotification(handler: NotificationHandler): () => void {
    if (!this.notificationHandlers.includes(handler)) {
      this.notificationHandlers.push(handler)
    }
    return () => {
      const index = this.notificationHandlers.indexOf(handler)
      if (index > -1) {
        this.notificationHandlers.splice(index, 1)
      }
    }
  }

  sendTypingIndicator(chatSessionId: number, isTyping: boolean) {
    if (!this.client || !this.connected) {
      console.warn('[Dashboard] Cannot send typing - not connected')
      return
    }

    debugLog('[Dashboard] Sending agent typing:', { chatSessionId, isTyping })

    this.client.publish({
      destination: `/app/chat/${chatSessionId}/agent-typing`,
      body: JSON.stringify({
        chatSessionId,
        typing: isTyping
      })
    })
  }

  subscribeToOrganizationTyping(handler: (data: TypingStatusResponse) => void): () => void {
    debugLog('[Dashboard] Setting typing handler')
    this.typingHandler = handler

    return () => {
      this.typingHandler = null
    }
  }

  disconnect() {
    this.chatSubscriptions.forEach(unsub => unsub())
    this.chatSubscriptions.clear()
    this.messageHandlers.clear()

    this.orgSubscription?.()
    this.orgSubscription = null

    this.typingSubscription?.()
    this.typingSubscription = null
    this.typingHandler = null

    this.notificationHandlers = []

    if (this.client) {
      this.client.deactivate()
      this.client = null
      this.connected = false
    }
  }

  isConnected(): boolean {
    return this.connected
  }
}

export interface TypingStatusResponse {
  chatSessionId: number
  senderType: string
  senderId?: number
  senderName?: string
  isTyping: boolean
  typingPreview?: string
}

export const wsService = new WebSocketService()

