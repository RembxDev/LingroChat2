import { Client, type IMessage } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import type { ChatMessageDTO } from '../types'

type MessageHandler = (message: ChatMessageDTO) => void
const debugLog = (...args: unknown[]) => {
  if (import.meta.env.DEV) {
    console.debug(...args)
  }
}

class WebSocketService {
  private client: Client | null = null
  private connected: boolean = false
  private messageHandlers: Map<number, MessageHandler[]> = new Map()
  private baseUrl: string = ''

  init(baseUrl: string) {
    this.baseUrl = baseUrl
  }

  connect(): Promise<void> {
    return new Promise((resolve, reject) => {
      if (this.connected && this.client) {
        resolve()
        return
      }

      const wsUrl = `${this.baseUrl}/ws`

      this.client = new Client({
        webSocketFactory: () => new SockJS(wsUrl),
        reconnectDelay: 5000,
        heartbeatIncoming: 4000,
        heartbeatOutgoing: 4000,
        debug: (str) => debugLog('[WS]', str),
        onConnect: () => {
          this.connected = true
          debugLog('[LingroChat] WebSocket connected')
          resolve()
        },
        onDisconnect: () => {
          this.connected = false
          debugLog('[LingroChat] WebSocket disconnected')
        },
        onStompError: (frame) => {
          console.error('[LingroChat] WebSocket error:', frame)
          reject(new Error(frame.headers['message']))
        }
      })

      this.client.activate()
    })
  }

  subscribeToChat(chatSessionId: number, handler: MessageHandler): () => void {
    if (!this.client || !this.connected) {
      console.error('[LingroChat] WebSocket not connected')
      return () => {}
    }

    const destination = `/topic/chat.${chatSessionId}`

    const subscription = this.client.subscribe(destination, (message: IMessage) => {
      try {
        const data: ChatMessageDTO = JSON.parse(message.body)
        handler(data)
      } catch (e) {
        console.error('[LingroChat] Error parsing message:', e)
      }
    })

    if (!this.messageHandlers.has(chatSessionId)) {
      this.messageHandlers.set(chatSessionId, [])
    }
    this.messageHandlers.get(chatSessionId)!.push(handler)

    return () => {
      subscription.unsubscribe()
      const handlers = this.messageHandlers.get(chatSessionId)
      if (handlers) {
        const index = handlers.indexOf(handler)
        if (index > -1) {
          handlers.splice(index, 1)
        }
      }
    }
  }

  sendCustomerTypingPreview(chatSessionId: number, text: string) {
    if (!this.client || !this.connected) {
      console.warn('[LingroChat] Cannot send typing - not connected')
      return
    }

    debugLog('[LingroChat] Sending customer typing preview:', { chatSessionId, text: text?.substring(0, 20) })

    this.client.publish({
      destination: `/app/chat/${chatSessionId}/customer-typing`,
      body: JSON.stringify({
        chatSessionId,
        text
      })
    })
  }

  subscribeToTyping(chatSessionId: number, handler: (data: TypingStatusResponse) => void): () => void {
    if (!this.client || !this.connected) {
      console.error('[LingroChat] WebSocket not connected')
      return () => {}
    }

    const destination = `/topic/chat.${chatSessionId}.typing`
    debugLog('[LingroChat] Subscribing to typing channel:', destination)

    const subscription = this.client.subscribe(destination, (message: IMessage) => {
      debugLog('[LingroChat] Received typing status:', message.body)
      try {
        const data: TypingStatusResponse = JSON.parse(message.body)
        handler(data)
      } catch (e) {
        console.error('[LingroChat] Error parsing typing status:', e)
      }
    })

    return () => {
      subscription.unsubscribe()
    }
  }

  disconnect() {
    if (this.client) {
      this.client.deactivate()
      this.client = null
      this.connected = false
      this.messageHandlers.clear()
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

