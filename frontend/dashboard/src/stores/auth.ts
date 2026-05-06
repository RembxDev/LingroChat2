import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { AuthResponse } from '../types'
import { api } from '../services/api'
import { wsService } from '../services/websocket'
import { useChatsStore } from './chats'

export const useAuthStore = defineStore('auth', () => {
  const user = ref<AuthResponse | null>(null)
  const token = ref<string | null>(null)


  const isAuthenticated = computed(() => !!token.value)
  const isAdmin = computed(() => user.value?.role === 'ADMIN')
  const fullName = computed(() => user.value?.fullName || user.value?.email || '')
  const organizationId = computed(() => user.value?.organizationId)

  // Inicjalizacja WebSocket i subskrypcji
  async function initWebSocketAndSubscriptions(orgId: number) {
    await wsService.connect(orgId)

    const chatsStore = useChatsStore()
    chatsStore.initTypingSubscription()
    chatsStore.initNotifications()
  }

  // Inicjalizacja z localStorage
  function init() {
    const storedToken = localStorage.getItem('token')
    const storedUser = localStorage.getItem('user')

    if (storedToken && storedUser) {
      token.value = storedToken
      user.value = JSON.parse(storedUser)

      if (user.value?.organizationId) {
        initWebSocketAndSubscriptions(user.value.organizationId).catch(console.error)
      }
    }
  }

  // Logowanie
  async function login(email: string, password: string) {
    const response = await api.login({ email, password })

    token.value = response.token
    user.value = response

    localStorage.setItem('token', response.token)
    localStorage.setItem('user', JSON.stringify(response))

    await initWebSocketAndSubscriptions(response.organizationId)

    return response
  }

  // Rejestracja
  async function register(data: {
    organizationName: string
    email: string
    password: string
    firstName?: string
    lastName?: string
  }) {
    const response = await api.register(data)

    token.value = response.token
    user.value = response

    localStorage.setItem('token', response.token)
    localStorage.setItem('user', JSON.stringify(response))

    await initWebSocketAndSubscriptions(response.organizationId)

    return response
  }

  // Wylogowanie
  async function logout() {
    try {
      await api.setAgentOffline()
    } catch (error) {
      console.warn('Failed to set agent offline:', error)
    }

    wsService.disconnect()

    token.value = null
    user.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('user')
  }

  return {
    user,
    token,
    isAuthenticated,
    isAdmin,
    fullName,
    organizationId,
    init,
    login,
    register,
    logout
  }
})

