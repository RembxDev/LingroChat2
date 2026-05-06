import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { ChatSession, Message, ChatMessageDTO, ChatNotificationDTO, ChatAccessInfo } from '../types'
import { api } from '../services/api'
import { wsService, type TypingStatusResponse } from '../services/websocket'
import { useSettingsStore } from './settings'

const debugLog = (...args: unknown[]) => {
  if (import.meta.env.DEV) {
    console.debug(...args)
  }
}

export const useChatsStore = defineStore('chats', () => {
  const chats = ref<ChatSession[]>([])
  const currentChatId = ref<number | null>(null)
  const messages = ref<Message[]>([])
  const isLoading = ref(false)
  const isCustomerTyping = ref(false)
  const customerTypingPreview = ref<string | null>(null)

  const currentChatAccess = ref<ChatAccessInfo | null>(null)
  const canWriteToCurrentChat = computed(() => currentChatAccess.value?.canWrite ?? false)
  const isReadOnlyMode = computed(() => {
    if (!currentChatAccess.value) return false
    return currentChatAccess.value.isReadOnly && !currentChatAccess.value.canWrite
  })

  const typingPreviews = ref<Map<number, string>>(new Map())

  const currentChat = computed(() =>
    chats.value.find(c => c.id === currentChatId.value) || null
  )

  const pendingChats = computed(() =>
    chats.value.filter(c => c.status === 'PENDING')
  )

  const activeChats = computed(() =>
    chats.value.filter(c => c.status === 'ACTIVE')
  )

  const sortedChats = computed(() => {
    return [...chats.value].sort((a, b) => {
      // Najpierw pending, potem active
      if (a.status === 'PENDING' && b.status !== 'PENDING') return -1
      if (a.status !== 'PENDING' && b.status === 'PENDING') return 1

      // Potem po ostatniej wiadomości
      const aTime = a.lastMessage?.createdAt || a.startedAt
      const bTime = b.lastMessage?.createdAt || b.startedAt
      return new Date(bTime).getTime() - new Date(aTime).getTime()
    })
  })

  async function loadChats() {
    isLoading.value = true
    try {
      chats.value = await api.getChats()
    } finally {
      isLoading.value = false
    }
  }

  async function selectChat(chatId: number) {
    currentChatId.value = chatId
    isLoading.value = true

    try {
      messages.value = await api.getChatMessages(chatId)

      try {
        currentChatAccess.value = await api.getChatAccess(chatId)
      } catch (accessError) {
        console.warn('[Chats] Could not get access info, defaulting to write access:', accessError)
        currentChatAccess.value = {
          chatSessionId: chatId,
          canWrite: true,
          isReadOnly: false,
          assignedAgentId: null,
          assignedAgentName: null,
          status: 'ACTIVE'
        }
      }

      wsService.subscribeToChat(chatId, handleChatMessage)
    } finally {
      isLoading.value = false
    }
  }

  function deselectChat() {
    currentChatId.value = null
    messages.value = []
    isCustomerTyping.value = false
    customerTypingPreview.value = null
    currentChatAccess.value = null
  }

  async function sendMessage(content: string) {
    if (!currentChatId.value) return

    const message = await api.sendMessage(currentChatId.value, content)

    if (!messages.value.find(m => m.id === message.id)) {
      messages.value.push(message)
    }

    const chat = chats.value.find(c => c.id === currentChatId.value)
    if (chat) {
      chat.lastMessage = message
    }
  }

  async function assignToChat(chatId: number) {
    try {
      const updatedChat = await api.assignToChat(chatId)

      const index = chats.value.findIndex(c => c.id === chatId)
      if (index !== -1) {
        chats.value[index] = updatedChat
      }

      return updatedChat
    } catch (error: any) {

      if (error.response?.status === 403) {
        const message = error.response?.data?.message || 'Ten czat jest już obsługiwany przez innego agenta'
        alert(message)
        await loadChats()
        throw new Error(message)
      }
      throw error
    }
  }

  async function closeChat(chatId: number) {
    try {
      await api.closeChat(chatId)

      const index = chats.value.findIndex(c => c.id === chatId)
      if (index !== -1) {
        const chat = chats.value[index]
        if (chat) {
          chat.status = 'CLOSED'
        }
        chats.value.splice(index, 1)
      }

      if (currentChatId.value === chatId) {
        deselectChat()
      }
    } catch (error: any) {

      if (error.response?.status === 403) {
        const message = error.response?.data?.message || 'Nie możesz zamknąć tego czatu - nie jesteś do niego przypisany'
        alert(message)

        await loadChats()
        throw new Error(message)
      }
      throw error
    }
  }

  function handleChatMessage(data: ChatMessageDTO) {
    debugLog('[Chats] Received WebSocket message:', data.action, data)

    switch (data.action) {
      case 'NEW_MESSAGE':
        if (data.id && data.chatSessionId === currentChatId.value) {
          const isDuplicate = messages.value.some(m =>
            m.id === data.id ||
            (m.content === data.content && m.senderType === data.senderType &&
             Math.abs(new Date(m.createdAt).getTime() - new Date(data.createdAt || '').getTime()) < 5000)
          )

          if (!isDuplicate) {
            const newMessage: Message = {
              id: data.id,
              chatSessionId: data.chatSessionId,
              senderType: data.senderType,
              senderId: data.senderId || null,
              senderName: data.senderName,
              content: data.content,
              messageType: data.messageType,
              createdAt: data.createdAt || new Date().toISOString(),
              readAt: null
            }
            messages.value.push(newMessage)
          }
        }

        const chat = chats.value.find(c => c.id === data.chatSessionId)
        if (chat && data.id) {
          chat.lastMessage = {
            id: data.id,
            chatSessionId: data.chatSessionId,
            senderType: data.senderType,
            senderId: data.senderId || null,
            senderName: data.senderName,
            content: data.content,
            messageType: data.messageType,
            createdAt: data.createdAt || new Date().toISOString(),
            readAt: null
          }
          if (data.senderType === 'CUSTOMER') {
            chat.unreadCount++

            const settingsStore = useSettingsStore()
            settingsStore.playNotificationSound()
            settingsStore.showPushNotification(
              `Nowa wiadomość od ${data.senderName}`,
              data.content
            )
          }
        }
        break

      case 'TYPING':
        if (data.senderType === 'CUSTOMER' && data.chatSessionId === currentChatId.value) {
          isCustomerTyping.value = true
        }
        break

      case 'STOPPED_TYPING':
        if (data.senderType === 'CUSTOMER' && data.chatSessionId === currentChatId.value) {
          isCustomerTyping.value = false
          customerTypingPreview.value = null
        }
        break

      case 'CHAT_CLOSED':
        const closedIndex = chats.value.findIndex(c => c.id === data.chatSessionId)
        if (closedIndex !== -1) {
          chats.value.splice(closedIndex, 1)
        }
        if (currentChatId.value === data.chatSessionId) {
          deselectChat()
        }
        break
    }
  }

  function handleNotification(notification: ChatNotificationDTO) {
    debugLog('[Chats] Received notification:', notification.action, notification)

    if (notification.action === 'NEW_CHAT') {

      if (chats.value.find(c => c.id === notification.chatSessionId)) {
        debugLog('[Chats] Chat already exists, skipping:', notification.chatSessionId)
        return
      }

      const newChat: ChatSession = {
        id: notification.chatSessionId,
        status: 'PENDING',
        startedAt: new Date().toISOString(),
        endedAt: null,
        customer: {
          id: 0,
          displayName: notification.customerDisplayName,
          pageUrl: notification.pageUrl
        },
        assignedAgent: null,
        lastMessage: notification.firstMessage ? {
          id: 0,
          chatSessionId: notification.chatSessionId,
          senderType: 'CUSTOMER',
          senderId: null,
          senderName: notification.customerDisplayName,
          content: notification.firstMessage,
          messageType: 'TEXT',
          createdAt: new Date().toISOString(),
          readAt: null
        } : null,
        unreadCount: 1
      }

      chats.value.unshift(newChat)

      const settingsStore = useSettingsStore()
      settingsStore.playNotificationSound()
      settingsStore.showPushNotification(
        'Nowy czat oczekuje',
        `${notification.customerDisplayName}: ${notification.firstMessage || 'Rozpoczął czat'}`
      )
    } else if (notification.action === 'CHAT_CLOSED') {
      const index = chats.value.findIndex(c => c.id === notification.chatSessionId)
      if (index !== -1) {
        chats.value.splice(index, 1)
      }
    }
  }

  function initNotifications() {
    wsService.onNotification(handleNotification)
  }

  function handleTypingPreview(data: TypingStatusResponse) {
    debugLog('[Chats] Received typing preview:', data)

    if (data.senderType === 'CUSTOMER') {

      const isTyping = data.isTyping ?? false

      const newMap = new Map(typingPreviews.value)
      if (data.typingPreview) {
        newMap.set(data.chatSessionId, data.typingPreview)
      } else {
        newMap.delete(data.chatSessionId)
      }
      typingPreviews.value = newMap

      if (data.chatSessionId === currentChatId.value) {
        isCustomerTyping.value = isTyping
        customerTypingPreview.value = data.typingPreview || null
        debugLog('[Chats] Updated typing state:', { isTyping, preview: data.typingPreview })
      }
    }
  }

  function initTypingSubscription() {
    wsService.subscribeToOrganizationTyping(handleTypingPreview)
  }

  function getTypingPreview(chatSessionId: number): string | undefined {
    return typingPreviews.value.get(chatSessionId)
  }

  return {
    chats,
    currentChatId,
    currentChat,
    currentChatAccess,
    canWriteToCurrentChat,
    isReadOnlyMode,
    messages,
    isLoading,
    isCustomerTyping,
    customerTypingPreview,
    typingPreviews,
    pendingChats,
    activeChats,
    sortedChats,
    loadChats,
    selectChat,
    deselectChat,
    sendMessage,
    assignToChat,
    closeChat,
    initNotifications,
    initTypingSubscription,
    getTypingPreview
  }
})

