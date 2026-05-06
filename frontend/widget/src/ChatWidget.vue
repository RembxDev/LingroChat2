<template>
  <div class="lingro-chat-widget" :style="cssVars">
    <!-- Przycisk otwierający czat -->
    <button
      v-if="!isOpen"
      class="lingro-chat-button"
      @click="openChat"
      :aria-label="'Otwórz czat'"
    >
      <svg xmlns="http://www.w3.org/2000/svg" width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
        <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"></path>
      </svg>
      <span v-if="unreadCount > 0" class="lingro-unread-badge">{{ unreadCount }}</span>
    </button>

    <!-- Okno czatu -->
    <div v-if="isOpen" class="lingro-chat-window">
      <!-- Nagłówek -->
      <div class="lingro-chat-header">
        <div class="lingro-chat-header-info">
          <h3>{{ config?.organizationName || 'Czat' }}</h3>
          <span v-if="agentName" class="lingro-agent-name">{{ agentName }}</span>
          <span v-else-if="config?.agentsAvailable" class="lingro-status online">Online</span>
          <span v-else class="lingro-status offline">Offline</span>
        </div>
        <button class="lingro-close-button" @click="closeChat" aria-label="Zamknij czat">
          <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <line x1="18" y1="6" x2="6" y2="18"></line>
            <line x1="6" y1="6" x2="18" y2="18"></line>
          </svg>
        </button>
      </div>

      <!-- Wiadomości -->
      <div class="lingro-chat-messages" ref="messagesContainer">
        <!-- Wiadomość powitalna -->
        <div v-if="!chatSessionId && config?.welcomeMessage" class="lingro-message system">
          <div class="lingro-message-content">
            {{ config.welcomeMessage }}
          </div>
        </div>

        <!-- Lista wiadomości -->
        <div
          v-for="message in messages"
          :key="message.id"
          :class="['lingro-message', message.senderType.toLowerCase()]"
        >
          <div class="lingro-message-content">
            {{ message.content }}
          </div>
          <div class="lingro-message-time">
            {{ formatTime(message.createdAt) }}
          </div>
        </div>

        <!-- Wskaźnik pisania -->
        <div v-if="isAgentTyping" class="lingro-message agent typing">
          <div class="lingro-typing-indicator">
            <span></span>
            <span></span>
            <span></span>
          </div>
          <div class="lingro-typing-text">{{ agentName || 'Agent' }} pisze...</div>
        </div>
      </div>

      <!-- Input -->
      <div class="lingro-chat-input" v-if="!isChatClosed">
        <textarea
          v-model="inputMessage"
          @keydown.enter.exact.prevent="sendMessage"
          @input="handleTyping"
          placeholder="Napisz wiadomość..."
          rows="1"
          :disabled="isSending"
        ></textarea>
        <button
          @click="sendMessage"
          :disabled="!inputMessage.trim() || isSending"
          class="lingro-send-button"
          aria-label="Wyślij"
        >
          <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <line x1="22" y1="2" x2="11" y2="13"></line>
            <polygon points="22 2 15 22 11 13 2 9 22 2"></polygon>
          </svg>
        </button>
      </div>

      <!-- Informacja o zakończonym czacie -->
      <div class="lingro-chat-closed-info" v-if="isChatClosed && !showRatingPopup && hasRated">
        <p>Czat został zakończony</p>
        <button class="lingro-new-chat-btn" @click="startNewChat">Rozpocznij nowy czat</button>
      </div>

      <!-- Popup oceny -->
      <div class="lingro-rating-popup" v-if="showRatingPopup">
        <div class="lingro-rating-content">
          <h4>Jak oceniasz naszą obsługę?</h4>
          <p>Twoja opinia jest dla nas ważna</p>

          <div class="lingro-stars">
            <button
              v-for="star in 5"
              :key="star"
              @click="selectedRating = star"
              :class="['lingro-star', { active: star <= selectedRating }]"
              :aria-label="'Oceń na ' + star + ' gwiazdek'"
            >
              <svg xmlns="http://www.w3.org/2000/svg" width="32" height="32" viewBox="0 0 24 24" :fill="star <= selectedRating ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="2">
                <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"></polygon>
              </svg>
            </button>
          </div>

          <textarea
            v-model="ratingComment"
            placeholder="Dodaj komentarz (opcjonalnie)..."
            rows="2"
            class="lingro-rating-comment"
          ></textarea>

          <div class="lingro-rating-buttons">
            <button @click="skipRating" class="lingro-skip-btn">Pomiń</button>
            <button
              @click="submitRating"
              :disabled="selectedRating === 0 || isSubmittingRating"
              class="lingro-submit-rating-btn"
            >
              {{ isSubmittingRating ? 'Wysyłanie...' : 'Wyślij ocenę' }}
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { apiService } from './services/api'
import { wsService } from './services/websocket'
import type { WidgetConfig, Message, ChatMessageDTO } from './types'

// Props
const props = defineProps<{
  apiKey: string
  serverUrl?: string
}>()

// State
const isOpen = ref(false)
const config = ref<WidgetConfig | null>(null)
const chatSessionId = ref<number | null>(null)
const messages = ref<Message[]>([])
const inputMessage = ref('')
const isSending = ref(false)
const isAgentTyping = ref(false)
const agentName = ref<string | null>(null)
const unreadCount = ref(0)
const messagesContainer = ref<HTMLElement | null>(null)

// Rating state
const isChatClosed = ref(false)
const showRatingPopup = ref(false)
const selectedRating = ref(0)
const ratingComment = ref('')
const isSubmittingRating = ref(false)
const hasRated = ref(false)

let typingTimeout: number | null = null
let unsubscribe: (() => void) | null = null
let unsubscribeTyping: (() => void) | null = null


const cssVars = computed(() => ({
  '--lingro-primary-color': config.value?.widgetColor || '#4F46E5'
}))

// Methods
const initWidget = async () => {
  try {
    apiService.init(props.apiKey, props.serverUrl || '')
    wsService.init(apiService.getBaseUrl())

    const response = await apiService.initWidget()
    config.value = response.config

    if (response.chatSessionId) {
      chatSessionId.value = response.chatSessionId
      await loadMessages()
      await connectWebSocket()
    }
  } catch (error) {
    console.error('[LingroChat] Init error:', error)
  }
}

const openChat = () => {
  isOpen.value = true
  unreadCount.value = 0
}

const closeChat = () => {
  isOpen.value = false
}

const loadMessages = async () => {
  if (!chatSessionId.value) return

  try {
    messages.value = await apiService.getMessages(chatSessionId.value)
    scrollToBottom()
  } catch (error) {
    console.error('[LingroChat] Load messages error:', error)
  }
}

const connectWebSocket = async () => {
  if (!chatSessionId.value) return

  try {
    await wsService.connect()
    unsubscribe = wsService.subscribeToChat(chatSessionId.value, handleWebSocketMessage)
    unsubscribeTyping = wsService.subscribeToTyping(chatSessionId.value, handleTypingStatus)
  } catch (error) {
    console.error('[LingroChat] WebSocket connection error:', error)
  }
}

const handleTypingStatus = (data: { senderType: string; isTyping?: boolean; typing?: boolean; senderName?: string }) => {
  if (data.senderType === 'AGENT') {
    const isTyping = data.isTyping ?? data.typing ?? false
    isAgentTyping.value = isTyping
    if (data.senderName && isTyping) {
      agentName.value = data.senderName
    }
  }
}

const handleWebSocketMessage = (data: ChatMessageDTO) => {
  switch (data.action) {
    case 'NEW_MESSAGE':
      if (data.id) {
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

        // Sprawdź czy wiadomość już istnieje
        if (!messages.value.find(m => m.id === newMessage.id)) {
          messages.value.push(newMessage)
          scrollToBottom()

          if (!isOpen.value && data.senderType !== 'CUSTOMER') {
            unreadCount.value++
          }
        }
      }
      break

    case 'TYPING':
      if (data.senderType === 'AGENT') {
        isAgentTyping.value = true
      }
      break

    case 'STOPPED_TYPING':
      if (data.senderType === 'AGENT') {
        isAgentTyping.value = false
      }
      break

    case 'AGENT_JOINED':
      agentName.value = data.senderName
      messages.value.push({
        id: Date.now(),
        chatSessionId: data.chatSessionId,
        senderType: 'SYSTEM',
        senderId: null,
        senderName: 'System',
        content: data.content,
        messageType: 'SYSTEM',
        createdAt: new Date().toISOString(),
        readAt: null
      })
      scrollToBottom()
      break

    case 'CHAT_CLOSED':
      isChatClosed.value = true
      showRatingPopup.value = true
      messages.value.push({
        id: Date.now(),
        chatSessionId: data.chatSessionId,
        senderType: 'SYSTEM',
        senderId: null,
        senderName: 'System',
        content: 'Czat został zakończony',
        messageType: 'SYSTEM',
        createdAt: new Date().toISOString(),
        readAt: null
      })
      scrollToBottom()
      break
  }
}

const sendMessage = async () => {
  const content = inputMessage.value.trim()
  if (!content || isSending.value) return

  isSending.value = true
  inputMessage.value = ''

  try {
    if (!chatSessionId.value) {

      const session = await apiService.startChat(content)
      chatSessionId.value = session.id

      // Dodaj wiadomość lokalnie
      messages.value.push({
        id: Date.now(),
        chatSessionId: session.id,
        senderType: 'CUSTOMER',
        senderId: null,
        senderName: 'Ty',
        content: content,
        messageType: 'TEXT',
        createdAt: new Date().toISOString(),
        readAt: null
      })

      await connectWebSocket()
    } else {
      // Wyślij wiadomość do istniejącej sesji
      const message = await apiService.sendMessage(chatSessionId.value, content)

      // Wiadomość przyjdzie przez WebSocket, ale dodajemy lokalnie dla natychmiastowej odpowiedzi
      if (!messages.value.find(m => m.id === message.id)) {
        messages.value.push(message)
      }
    }

    scrollToBottom()
  } catch (error) {
    console.error('[LingroChat] Send message error:', error)
    // Przywróć wiadomość w input
    inputMessage.value = content
  } finally {
    isSending.value = false
  }
}

const handleTyping = () => {
  if (!chatSessionId.value) return

  // Wyślij podgląd tekstu do agenta - agent widzi na żywo co klient pisze
  wsService.sendCustomerTypingPreview(chatSessionId.value, inputMessage.value)

  // Zatrzymaj wskaźnik po 2 sekundach bez aktywności
  if (typingTimeout) {
    clearTimeout(typingTimeout)
  }

  typingTimeout = window.setTimeout(() => {
    // Wyślij pusty tekst = przestał pisać
    wsService.sendCustomerTypingPreview(chatSessionId.value!, '')
  }, 2000)
}

const scrollToBottom = () => {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

const formatTime = (dateString: string): string => {
  const date = new Date(dateString)
  return date.toLocaleTimeString('pl-PL', { hour: '2-digit', minute: '2-digit' })
}

// Rating functions
const submitRating = async () => {
  if (selectedRating.value === 0 || !chatSessionId.value) return

  isSubmittingRating.value = true
  try {
    await apiService.rateChat(chatSessionId.value, selectedRating.value, ratingComment.value || undefined)
    hasRated.value = true
    showRatingPopup.value = false

    // Dodaj wiadomość z podziękowaniem
    messages.value.push({
      id: Date.now(),
      chatSessionId: chatSessionId.value,
      senderType: 'SYSTEM',
      senderId: null,
      senderName: 'System',
      content: 'Dziękujemy za ocenę! 🙏',
      messageType: 'SYSTEM',
      createdAt: new Date().toISOString(),
      readAt: null
    })
    scrollToBottom()
  } catch (error) {
    console.error('[LingroChat] Rating error:', error)
  } finally {
    isSubmittingRating.value = false
  }
}

const skipRating = () => {
  showRatingPopup.value = false
  hasRated.value = true
}

const startNewChat = () => {
  // Reset stanu
  chatSessionId.value = null
  messages.value = []
  isChatClosed.value = false
  showRatingPopup.value = false
  hasRated.value = false
  selectedRating.value = 0
  ratingComment.value = ''
  agentName.value = null
  isAgentTyping.value = false

  // Odłącz WebSocket od poprzedniego czatu
  if (unsubscribe) {
    unsubscribe()
    unsubscribe = null
  }
  if (unsubscribeTyping) {
    unsubscribeTyping()
    unsubscribeTyping = null
  }
}

// Lifecycle
onMounted(() => {
  initWidget()
})

onUnmounted(() => {
  if (unsubscribe) {
    unsubscribe()
  }
  wsService.disconnect()
  if (typingTimeout) {
    clearTimeout(typingTimeout)
  }
})

// Watch messages to scroll
watch(messages, () => {
  scrollToBottom()
}, { deep: true })
</script>

<style>
.lingro-chat-widget {
  --lingro-primary-color: #4F46E5;
  --lingro-text-color: #1f2937;
  --lingro-bg-color: #ffffff;
  --lingro-border-color: #e5e7eb;
  --lingro-message-customer-bg: var(--lingro-primary-color);
  --lingro-message-customer-text: #ffffff;
  --lingro-message-agent-bg: #f3f4f6;
  --lingro-message-agent-text: #1f2937;

  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Oxygen, Ubuntu, sans-serif;
  font-size: 14px;
  line-height: 1.5;
  position: fixed;
  bottom: 20px;
  right: 20px;
  z-index: 999999;
}

.lingro-chat-button {
  width: 60px;
  height: 60px;
  border-radius: 50%;
  background-color: var(--lingro-primary-color);
  color: white;
  border: none;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  transition: transform 0.2s, box-shadow 0.2s;
  position: relative;
}

.lingro-chat-button:hover {
  transform: scale(1.05);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.2);
}

.lingro-unread-badge {
  position: absolute;
  top: -5px;
  right: -5px;
  background-color: #ef4444;
  color: white;
  font-size: 12px;
  font-weight: bold;
  min-width: 20px;
  height: 20px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 6px;
}

.lingro-chat-window {
  width: 380px;
  height: 520px;
  background-color: var(--lingro-bg-color);
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.lingro-chat-header {
  background-color: var(--lingro-primary-color);
  color: white;
  padding: 16px 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.lingro-chat-header-info h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
}

.lingro-agent-name {
  font-size: 12px;
  opacity: 0.9;
}

.lingro-status {
  font-size: 12px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.lingro-status::before {
  content: '';
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.lingro-status.online::before {
  background-color: #22c55e;
}

.lingro-status.offline::before {
  background-color: #9ca3af;
}

.lingro-close-button {
  background: none;
  border: none;
  color: white;
  cursor: pointer;
  padding: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0.8;
  transition: opacity 0.2s;
}

.lingro-close-button:hover {
  opacity: 1;
}

.lingro-chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.lingro-message {
  max-width: 80%;
  display: flex;
  flex-direction: column;
}

.lingro-message.customer {
  align-self: flex-end;
}

.lingro-message.agent,
.lingro-message.system {
  align-self: flex-start;
}

.lingro-message-content {
  padding: 10px 14px;
  border-radius: 16px;
  word-wrap: break-word;
}

.lingro-message.customer .lingro-message-content {
  background-color: var(--lingro-message-customer-bg);
  color: var(--lingro-message-customer-text);
  border-bottom-right-radius: 4px;
}

.lingro-message.agent .lingro-message-content {
  background-color: var(--lingro-message-agent-bg);
  color: var(--lingro-message-agent-text);
  border-bottom-left-radius: 4px;
}

.lingro-message.system .lingro-message-content {
  background-color: #fef3c7;
  color: #92400e;
  font-size: 13px;
  text-align: center;
  align-self: center;
  max-width: 90%;
}

.lingro-message-time {
  font-size: 11px;
  color: #9ca3af;
  margin-top: 4px;
  padding: 0 4px;
}

.lingro-message.customer .lingro-message-time {
  text-align: right;
}

.lingro-typing-indicator {
  display: flex;
  gap: 4px;
  padding: 12px 14px;
  background-color: var(--lingro-message-agent-bg);
  border-radius: 16px;
  border-bottom-left-radius: 4px;
}

.lingro-typing-indicator span {
  width: 8px;
  height: 8px;
  background-color: #9ca3af;
  border-radius: 50%;
  animation: lingro-typing 1.4s infinite ease-in-out;
}

.lingro-typing-indicator span:nth-child(2) {
  animation-delay: 0.2s;
}

.lingro-typing-indicator span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes lingro-typing {
  0%, 60%, 100% {
    transform: translateY(0);
  }
  30% {
    transform: translateY(-4px);
  }
}

.lingro-typing-text {
  font-size: 12px;
  color: #6b7280;
  margin-top: 4px;
  font-style: italic;
}

.lingro-message.typing {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.lingro-chat-input {
  padding: 12px 16px;
  border-top: 1px solid var(--lingro-border-color);
  display: flex;
  gap: 8px;
  align-items: flex-end;
}

.lingro-chat-input textarea {
  flex: 1;
  border: 1px solid var(--lingro-border-color);
  border-radius: 20px;
  padding: 10px 16px;
  resize: none;
  font-family: inherit;
  font-size: 14px;
  max-height: 100px;
  outline: none;
  transition: border-color 0.2s;
}

.lingro-chat-input textarea:focus {
  border-color: var(--lingro-primary-color);
}

.lingro-send-button {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background-color: var(--lingro-primary-color);
  color: white;
  border: none;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: opacity 0.2s;
}

.lingro-send-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.lingro-send-button:not(:disabled):hover {
  opacity: 0.9;
}

/* Rating popup */
.lingro-rating-popup {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  background: white;
  border-top: 1px solid var(--lingro-border-color);
  padding: 20px;
  animation: lingro-slide-up 0.3s ease;
}

@keyframes lingro-slide-up {
  from {
    transform: translateY(100%);
    opacity: 0;
  }
  to {
    transform: translateY(0);
    opacity: 1;
  }
}

.lingro-rating-content {
  text-align: center;
}

.lingro-rating-content h4 {
  margin: 0 0 4px;
  font-size: 16px;
  color: var(--lingro-text-color);
}

.lingro-rating-content p {
  margin: 0 0 16px;
  font-size: 13px;
  color: #6b7280;
}

.lingro-stars {
  display: flex;
  justify-content: center;
  gap: 8px;
  margin-bottom: 16px;
}

.lingro-star {
  background: none;
  border: none;
  padding: 4px;
  cursor: pointer;
  color: #d1d5db;
  transition: color 0.2s, transform 0.2s;
}

.lingro-star:hover,
.lingro-star.active {
  color: #fbbf24;
}

.lingro-star:hover {
  transform: scale(1.1);
}

.lingro-rating-comment {
  width: 100%;
  border: 1px solid var(--lingro-border-color);
  border-radius: 8px;
  padding: 10px 12px;
  font-family: inherit;
  font-size: 14px;
  resize: none;
  outline: none;
  margin-bottom: 16px;
  box-sizing: border-box;
}

.lingro-rating-comment:focus {
  border-color: var(--lingro-primary-color);
}

.lingro-rating-buttons {
  display: flex;
  gap: 12px;
  justify-content: center;
}

.lingro-skip-btn {
  padding: 10px 20px;
  background: none;
  border: 1px solid var(--lingro-border-color);
  border-radius: 8px;
  color: #6b7280;
  cursor: pointer;
  font-size: 14px;
  transition: background 0.2s;
}

.lingro-skip-btn:hover {
  background: #f9fafb;
}

.lingro-submit-rating-btn {
  padding: 10px 24px;
  background: var(--lingro-primary-color);
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: opacity 0.2s;
}

.lingro-submit-rating-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.lingro-submit-rating-btn:not(:disabled):hover {
  opacity: 0.9;
}

/* Chat closed info */
.lingro-chat-closed-info {
  padding: 20px;
  text-align: center;
  border-top: 1px solid var(--lingro-border-color);
}

.lingro-chat-closed-info p {
  margin: 0 0 12px;
  color: #6b7280;
  font-size: 14px;
}

.lingro-new-chat-btn {
  padding: 10px 24px;
  background: var(--lingro-primary-color);
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: opacity 0.2s;
}

.lingro-new-chat-btn:hover {
  opacity: 0.9;
}

/* Responsywność */
@media (max-width: 480px) {
  .lingro-chat-widget {
    bottom: 0;
    right: 0;
    left: 0;
  }

  .lingro-chat-window {
    width: 100%;
    height: 100vh;
    border-radius: 0;
  }

  .lingro-chat-button {
    bottom: 20px;
    right: 20px;
    position: fixed;
  }
}

/* ============ ANIMACJE ============ */

/* Przycisk czatu - pulsowanie i bounce */
.lingro-chat-button {
  animation: buttonPulse 2s ease-in-out infinite, buttonBounce 0.5s ease;
}

.lingro-chat-button:hover {
  animation: buttonWiggle 0.3s ease;
  transform: scale(1.1);
}

@keyframes buttonPulse {
  0%, 100% { box-shadow: 0 4px 20px rgba(79, 70, 229, 0.4); }
  50% { box-shadow: 0 4px 30px rgba(79, 70, 229, 0.6), 0 0 0 8px rgba(79, 70, 229, 0.1); }
}

@keyframes buttonBounce {
  0% { transform: scale(0); opacity: 0; }
  50% { transform: scale(1.1); }
  100% { transform: scale(1); opacity: 1; }
}

@keyframes buttonWiggle {
  0%, 100% { transform: scale(1.1) rotate(0deg); }
  25% { transform: scale(1.1) rotate(-5deg); }
  75% { transform: scale(1.1) rotate(5deg); }
}

/* Badge nieodczytanych wiadomości */
.lingro-unread-badge {
  animation: badgePopIn 0.4s ease;
}

@keyframes badgePopIn {
  0% { transform: translate(50%, -50%) scale(0); }
  50% { transform: translate(50%, -50%) scale(1.3); }
  100% { transform: translate(50%, -50%) scale(1); }
}

/* Okno czatu - wejście */
.lingro-chat-window {
  animation: windowSlideIn 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
}

@keyframes windowSlideIn {
  0% {
    opacity: 0;
    transform: translateY(30px) scale(0.9);
  }
  100% {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

/* Wiadomości - animacja wejścia */
.lingro-message {
  animation: messageSlideIn 0.3s ease forwards;
}

.lingro-message.customer {
  animation: messageFromRight 0.3s ease forwards;
}

.lingro-message.agent {
  animation: messageFromLeft 0.3s ease forwards;
}

.lingro-message.system {
  animation: messageFade 0.5s ease forwards;
}

@keyframes messageSlideIn {
  from {
    opacity: 0;
    transform: translateY(15px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes messageFromRight {
  from {
    opacity: 0;
    transform: translateX(20px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

@keyframes messageFromLeft {
  from {
    opacity: 0;
    transform: translateX(-20px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

@keyframes messageFade {
  from { opacity: 0; }
  to { opacity: 1; }
}

/* Wskaźnik pisania - animacja */
.lingro-typing-indicator span {
  animation: typingDot 1.4s ease-in-out infinite;
}

.lingro-typing-indicator span:nth-child(2) {
  animation-delay: 0.2s;
}

.lingro-typing-indicator span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes typingDot {
  0%, 60%, 100% {
    transform: translateY(0);
    opacity: 0.4;
  }
  30% {
    transform: translateY(-6px);
    opacity: 1;
  }
}

/* Przycisk wyślij - efekty */
.lingro-send-button {
  transition: all 0.2s ease;
}

.lingro-send-button:not(:disabled):hover {
  transform: scale(1.1);
}

.lingro-send-button:not(:disabled):active {
  transform: scale(0.9);
}

.lingro-send-button svg {
  transition: transform 0.2s ease;
}

.lingro-send-button:not(:disabled):hover svg {
  transform: translateX(2px) translateY(-2px);
}

/* Rating popup */
.lingro-rating-popup {
  animation: ratingSlideUp 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}

@keyframes ratingSlideUp {
  from {
    opacity: 0;
    transform: translateY(100%);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Rating stars hover */
.lingro-rating-stars button {
  transition: transform 0.15s ease;
}

.lingro-rating-stars button:hover {
  transform: scale(1.3);
}

/* New chat button */
.lingro-new-chat-btn {
  transition: all 0.2s ease;
}

.lingro-new-chat-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(79, 70, 229, 0.3);
}

/* Header status animacja */
.lingro-status.online::before {
  content: '';
  display: inline-block;
  width: 8px;
  height: 8px;
  background: #22c55e;
  border-radius: 50%;
  margin-right: 6px;
  animation: statusPulse 2s ease-in-out infinite;
}

@keyframes statusPulse {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.7; transform: scale(1.2); }
}

/* Close button hover */
.lingro-close-button {
  transition: all 0.2s ease;
}

.lingro-close-button:hover {
  transform: rotate(90deg);
  background: rgba(255,255,255,0.2);
}

/* Input focus animation */
.lingro-chat-input textarea {
  transition: box-shadow 0.2s ease;
}

.lingro-chat-input textarea:focus {
  box-shadow: inset 0 0 0 2px var(--lingro-primary-color);
}
</style>

