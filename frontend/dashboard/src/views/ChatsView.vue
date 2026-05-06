<template>
  <div class="chats-view">
    <!-- Lista czatów -->
    <div class="chats-list" :class="{ compact: settingsStore.compactView }">
      <div class="chats-list-header">
        <h2>Czaty</h2>
        <div class="chats-stats">
          <span class="stat pending">{{ chatsStore.pendingChats.length }} oczekujących</span>
          <span class="stat active">{{ chatsStore.activeChats.length }} aktywnych</span>
        </div>
        <!-- Statystyki z Redis -->
        <div v-if="queueStats" class="queue-stats">
          <span class="stat-item" title="Średni czas oczekiwania">
            <svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
            {{ formatWaitTime(queueStats.averageWaitTimeSeconds) }}
          </span>
          <span class="stat-item online" title="Agenci online">
            <svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/></svg>
            {{ queueStats.onlineAgentsCount }}
          </span>
        </div>
      </div>

      <div v-if="chatsStore.isLoading && chatsStore.chats.length === 0" class="loading">
        Ładowanie czatów...
      </div>

      <div v-else-if="chatsStore.chats.length === 0" class="empty-state">
        <p>Brak aktywnych czatów</p>
        <small>Nowe czaty pojawią się automatycznie</small>
      </div>

      <div v-else class="chats-items">
        <TransitionGroup name="chat-list" tag="div">
        <div
          v-for="(chat, index) in chatsStore.sortedChats"
          :key="chat.id"
          :class="['chat-item', { active: chat.id === chatsStore.currentChatId, pending: chat.status === 'PENDING' }]"
          :style="{ animationDelay: `${index * 0.05}s` }"
          @click="selectChat(chat.id)"
        >
          <div class="chat-avatar">
            {{ chat.customer.displayName.charAt(0).toUpperCase() }}
          </div>
          <div class="chat-info">
            <div class="chat-header">
              <span class="chat-name">{{ chat.customer.displayName }}</span>
              <span class="chat-time">{{ formatTime(chat.lastMessage?.createdAt || chat.startedAt) }}</span>
            </div>
            <div class="chat-preview">
              <!-- Podgląd tekstu pisanego przez klienta na żywo -->
              <span v-if="chatsStore.getTypingPreview(chat.id)" class="chat-message typing-live">
                <span class="typing-dots"><span></span><span></span><span></span></span>
                {{ truncate(chatsStore.getTypingPreview(chat.id) || '', 40) }}
              </span>
              <span v-else-if="chat.lastMessage" class="chat-message">
                {{ chat.lastMessage.senderType === 'CUSTOMER' ? '' : 'Ty: ' }}{{ truncate(chat.lastMessage.content, 40) }}
              </span>
              <span v-else class="chat-message empty">Nowy czat</span>
            </div>
            <div v-if="chat.status === 'PENDING'" class="chat-badge">
              Oczekuje
            </div>
          </div>
          <div v-if="chat.unreadCount > 0" class="unread-badge badge-pulse">
            {{ chat.unreadCount }}
          </div>
        </div>
        </TransitionGroup>
      </div>
    </div>

    <!-- Okno czatu -->
    <div class="chat-window">
      <template v-if="chatsStore.currentChat">
        <!-- Header czatu -->
        <div class="chat-window-header">
          <div class="chat-customer-info">
            <h3>{{ chatsStore.currentChat.customer.displayName }}</h3>
            <span v-if="chatsStore.currentChat.customer.pageUrl" class="customer-page">
              {{ chatsStore.currentChat.customer.pageUrl }}
            </span>
          </div>
          <div class="chat-actions">
            <button
              v-if="chatsStore.currentChat.status === 'PENDING'"
              @click="assignChat"
              class="btn btn-primary"
            >
              Przyjmij czat
            </button>
            <button
              v-if="chatsStore.currentChat.status === 'ACTIVE' && chatsStore.canWriteToCurrentChat"
              @click="closeChat"
              class="btn btn-danger"
            >
              Zamknij czat
            </button>
          </div>
        </div>

        <!-- Wiadomości -->
        <div class="chat-messages" ref="messagesContainer">
          <TransitionGroup name="message">
          <div
            v-for="message in chatsStore.messages"
            :key="message.id"
            :class="['message', message.senderType.toLowerCase(), 'message-animated']"
          >
            <div class="message-content">
              {{ message.content }}
            </div>
            <div class="message-meta">
              <span class="message-sender">{{ message.senderName }}</span>
              <span class="message-time">{{ formatTime(message.createdAt) }}</span>
            </div>
          </div>
          </TransitionGroup>

          <Transition name="fade-slide">
          <div v-if="chatsStore.isCustomerTyping" class="message customer typing">
            <div class="typing-header">
              <div class="typing-indicator">
                <span></span><span></span><span></span>
              </div>
              <span class="typing-label">Klient pisze...</span>
            </div>
            <div v-if="chatsStore.customerTypingPreview" class="typing-preview">
              {{ chatsStore.customerTypingPreview }}
            </div>
          </div>
          </Transition>
        </div>

        <!-- Input -->
        <div class="chat-input" :class="{ 'read-only': chatsStore.isReadOnlyMode }">
          <div v-if="chatsStore.isReadOnlyMode && !chatsStore.canWriteToCurrentChat && chatsStore.currentChatAccess?.assignedAgentName" class="read-only-notice">
            <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="12" cy="12" r="10"></circle>
              <line x1="12" y1="8" x2="12" y2="12"></line>
              <line x1="12" y1="16" x2="12.01" y2="16"></line>
            </svg>
            <span>Czat obsługuje: <strong>{{ chatsStore.currentChatAccess.assignedAgentName }}</strong> (tryb podglądu)</span>
          </div>

          <template v-if="chatsStore.canWriteToCurrentChat">
            <textarea
              v-model="messageInput"
              @keydown.enter.exact.prevent="sendMessage"
              @input="handleAgentTyping"
              placeholder="Napisz wiadomość..."
              rows="1"
              :disabled="chatsStore.currentChat.status === 'PENDING'"
            ></textarea>
            <button
              @click="sendMessage"
              :disabled="!messageInput.trim() || chatsStore.currentChat.status === 'PENDING'"
              class="send-btn"
            >
              <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <line x1="22" y1="2" x2="11" y2="13"></line>
                <polygon points="22 2 15 22 11 13 2 9 22 2"></polygon>
              </svg>
            </button>
          </template>
        </div>
      </template>

      <div v-else class="no-chat-selected">
        <svg xmlns="http://www.w3.org/2000/svg" width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"></path>
        </svg>
        <h3>Wybierz czat</h3>
        <p>Kliknij na czat z listy aby rozpocząć rozmowę</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, nextTick, onUnmounted, onMounted } from 'vue'
import { useChatsStore } from '../stores/chats'
import { useSettingsStore } from '../stores/settings'
import { wsService } from '../services/websocket'
import { api } from '../services/api'
import type { QueueStats } from '../types'

const chatsStore = useChatsStore()
const settingsStore = useSettingsStore()
const messageInput = ref('')
const messagesContainer = ref<HTMLElement | null>(null)
let typingTimeout: number | null = null

// Statystyki kolejki z Redis
const queueStats = ref<QueueStats | null>(null)
let queueStatsInterval: number | null = null

// Pobieranie statystyk kolejki co 10 sekund
async function loadQueueStats() {
  if (!localStorage.getItem('token')) {
    if (queueStatsInterval) {
      clearInterval(queueStatsInterval)
      queueStatsInterval = null
    }
    return
  }

  try {
    queueStats.value = await api.getQueueStats()
  } catch (error) {
    console.warn('Could not load queue stats:', error)
  }
}

// Formatowanie czasu oczekiwania
function formatWaitTime(seconds: number): string {
  if (seconds < 60) return `${seconds}s`
  if (seconds < 3600) return `${Math.floor(seconds / 60)}m`
  return `${Math.floor(seconds / 3600)}h ${Math.floor((seconds % 3600) / 60)}m`
}

onMounted(() => {
  loadQueueStats()
  queueStatsInterval = window.setInterval(loadQueueStats, 5000) // Odświeżanie co 5 sekund
})

onUnmounted(() => {
  if (queueStatsInterval) {
    clearInterval(queueStatsInterval)
  }
})

function selectChat(chatId: number) {
  chatsStore.selectChat(chatId)
}

async function assignChat() {
  if (!chatsStore.currentChatId) return
  try {
    await chatsStore.assignToChat(chatsStore.currentChatId)
  } catch (error) {
    // Błąd jest już obsłużony w store (alert)
    console.warn('[ChatsView] Failed to assign chat:', error)
  }
}

async function closeChat() {
  if (!chatsStore.currentChatId) return
  await chatsStore.closeChat(chatsStore.currentChatId)
}

async function sendMessage() {
  const content = messageInput.value.trim()
  if (!content) return

  // Zatrzymaj wskaźnik pisania
  if (chatsStore.currentChatId) {
    wsService.sendTypingIndicator(chatsStore.currentChatId, false)
  }

  messageInput.value = ''
  await chatsStore.sendMessage(content)
}

// Wysyłaj wskaźnik pisania gdy agent pisze
function handleAgentTyping() {
  if (!chatsStore.currentChatId) return

  wsService.sendTypingIndicator(chatsStore.currentChatId, true)

  if (typingTimeout) {
    clearTimeout(typingTimeout)
  }

  typingTimeout = window.setTimeout(() => {
    if (chatsStore.currentChatId) {
      wsService.sendTypingIndicator(chatsStore.currentChatId, false)
    }
  }, 2000)
}

function formatTime(dateString: string | undefined): string {
  if (!dateString) return ''
  const date = new Date(dateString)
  const now = new Date()
  const isToday = date.toDateString() === now.toDateString()

  if (isToday) {
    return date.toLocaleTimeString('pl-PL', { hour: '2-digit', minute: '2-digit' })
  }
  return date.toLocaleDateString('pl-PL', { day: '2-digit', month: '2-digit' })
}

function truncate(text: string, maxLength: number): string {
  if (text.length <= maxLength) return text
  return text.substring(0, maxLength) + '...'
}

function scrollToBottom() {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}


onUnmounted(() => {
  if (typingTimeout) {
    clearTimeout(typingTimeout)
  }
})

watch(() => chatsStore.messages.length, scrollToBottom)
</script>

<style scoped>
.chats-view {
  display: flex;
  height: 100%;
}

.chats-list {
  width: 360px;
  background: var(--card-bg, white);
  border-right: 1px solid var(--border-color, #e5e7eb);
  display: flex;
  flex-direction: column;
}

.chats-list-header {
  padding: 20px;
  border-bottom: 1px solid var(--border-color, #e5e7eb);
}

.chats-list-header h2 {
  margin: 0 0 8px;
  font-size: 20px;
  color: var(--text-primary, #1f2937);
}

.chats-stats {
  display: flex;
  gap: 12px;
}

.stat {
  font-size: 12px;
  padding: 4px 8px;
  border-radius: 4px;
}

.stat.pending {
  background: #fef3c7;
  color: #92400e;
}

.stat.active {
  background: #d1fae5;
  color: #065f46;
}

.loading, .empty-state {
  padding: 40px 20px;
  text-align: center;
  color: var(--text-secondary, #6b7280);
}

.chats-items {
  flex: 1;
  overflow-y: auto;
}

.chat-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 16px 20px;
  cursor: pointer;
  border-bottom: 1px solid var(--border-color, #f3f4f6);
  transition: background 0.2s;
  position: relative;
}

.chat-item:hover {
  background: var(--bg-color, #f9fafb);
}

.chat-item.active {
  background: rgba(79, 70, 229, 0.1);
  border-left: 3px solid var(--primary-color, #4F46E5);
}

.chat-item.pending {
  background: rgba(245, 158, 11, 0.1);
}

.chat-avatar {
  width: 44px;
  height: 44px;
  background: var(--border-color, #e5e7eb);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  color: var(--text-secondary, #6b7280);
  flex-shrink: 0;
}

.chat-info {
  flex: 1;
  min-width: 0;
}

.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.chat-name {
  font-weight: 500;
  color: var(--text-primary, #1f2937);
}

.chat-time {
  font-size: 12px;
  color: var(--text-secondary, #9ca3af);
}

.chat-preview {
  margin-bottom: 4px;
}

.chat-message {
  font-size: 14px;
  color: var(--text-secondary, #6b7280);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  display: block;
}

.chat-message.empty {
  font-style: italic;
}

.chat-badge {
  display: inline-block;
  font-size: 11px;
  padding: 2px 8px;
  background: #f59e0b;
  color: white;
  border-radius: 4px;
}

.unread-badge {
  background: #4F46E5;
  color: white;
  font-size: 12px;
  font-weight: 600;
  min-width: 22px;
  height: 22px;
  border-radius: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.chat-window {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: var(--card-bg, white);
}

.chat-window-header {
  padding: 16px 24px;
  border-bottom: 1px solid var(--border-color, #e5e7eb);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.chat-customer-info h3 {
  margin: 0 0 4px;
  font-size: 18px;
  color: var(--text-primary, #1f2937);
}

.customer-page {
  font-size: 12px;
  color: var(--text-secondary, #6b7280);
}

.chat-actions {
  display: flex;
  gap: 8px;
}

.btn {
  padding: 8px 16px;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  border: none;
  transition: background 0.2s;
}

.btn-primary {
  background: #4F46E5;
  color: white;
}

.btn-primary:hover {
  background: #4338ca;
}

.btn-danger {
  background: #ef4444;
  color: white;
}

.btn-danger:hover {
  background: #dc2626;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.message {
  max-width: 70%;
}

.message.customer {
  align-self: flex-start;
  flex-direction: row;
}

.message.agent {
  align-self: flex-end;
  flex-direction: row-reverse;
}

.message.system {
  align-self: center;
  max-width: 90%;
}

.message-avatar {
  width: 32px;
  height: 32px;
  min-width: 32px;
  background: var(--border-color, #e5e7eb);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary, #6b7280);
}

.message.agent .message-avatar {
  background: var(--primary-color, #4F46E5);
  color: white;
}

.message-bubble {
  display: flex;
  flex-direction: column;
}

.message-content {
  padding: 12px 16px;
  border-radius: 16px;
  word-wrap: break-word;
}

.message.customer .message-content {
  background: var(--bg-color, #f3f4f6);
  color: var(--text-primary, #1f2937);
  border-bottom-left-radius: 4px;
}

.message.agent .message-content {
  background: var(--primary-color, #4F46E5);
  color: white;
  border-bottom-right-radius: 4px;
}

.message.system .message-content {
  background: rgba(245, 158, 11, 0.2);
  color: var(--warning-color, #92400e);
  text-align: center;
  font-size: 13px;
}

.message-meta {
  display: flex;
  gap: 8px;
  margin-top: 4px;
  padding: 0 4px;
  font-size: 11px;
  color: var(--text-secondary, #9ca3af);
}

.message.agent .message-meta {
  justify-content: flex-end;
}

.typing-indicator {
  display: flex;
  gap: 4px;
  padding: 8px 12px;
  background: var(--bg-color, #f3f4f6);
  border-radius: 12px;
}

.typing-indicator span {
  width: 8px;
  height: 8px;
  background: var(--text-secondary, #9ca3af);
  border-radius: 50%;
  animation: typing 1.4s infinite ease-in-out;
}

.typing-indicator span:nth-child(2) { animation-delay: 0.2s; }
.typing-indicator span:nth-child(3) { animation-delay: 0.4s; }

.typing-header {
  display: flex;
  align-items: center;
  gap: 10px;
}

.typing-label {
  font-size: 13px;
  color: var(--text-secondary, #6b7280);
  font-style: italic;
}

.message.typing {
  padding: 12px 16px;
  background: var(--bg-color, #f9fafb);
  border-radius: 12px;
  border-left: 3px solid var(--primary-color, #4F46E5);
}

@keyframes typing {
  0%, 60%, 100% { transform: translateY(0); }
  30% { transform: translateY(-4px); }
}
/* Podgląd tekstu pisanego przez klienta w oknie czatu */
.typing-preview {
  margin-top: 10px;
  padding: 10px 14px;
  background: rgba(79, 70, 229, 0.08);
  border-radius: 12px;
  font-size: 14px;
  color: var(--text-color, #374151);
  font-style: italic;
  border-left: 4px solid var(--primary-color, #4F46E5);
  max-width: 100%;
  word-wrap: break-word;
  white-space: pre-wrap;
}

/* Podgląd na liście czatów */
.chat-message.typing-live {
  color: var(--primary-color, #4F46E5);
  font-style: italic;
  display: flex;
  align-items: center;
  gap: 6px;
}

.typing-dots {
  display: inline-flex;
  gap: 2px;
}

.typing-dots span {
  width: 4px;
  height: 4px;
  background: var(--primary-color, #4F46E5);
  border-radius: 50%;
  animation: typing 1.4s infinite ease-in-out;
}

.typing-dots span:nth-child(2) { animation-delay: 0.2s; }
.typing-dots span:nth-child(3) { animation-delay: 0.4s; }

.chat-input {
  padding: 16px 24px;
  border-top: 1px solid var(--border-color, #e5e7eb);
  display: flex;
  gap: 12px;
  align-items: flex-end;
}

.chat-input textarea {
  flex: 1;
  padding: 12px 16px;
  border: 1px solid var(--border-color, #d1d5db);
  border-radius: 24px;
  resize: none;
  font-size: 14px;
  font-family: inherit;
  max-height: 120px;
  outline: none;
  background: var(--input-bg, white);
  color: var(--text-primary, #1f2937);
}

.chat-input textarea:focus {
  border-color: var(--primary-color, #4F46E5);
}

.chat-input textarea:disabled {
  background: var(--bg-color, #f3f4f6);
}

.send-btn {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: var(--primary-color, #4F46E5);
  color: white;
  border: none;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.2s;
}

.send-btn:hover:not(:disabled) {
  background: var(--primary-hover, #4338ca);
}

.send-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.no-chat-selected {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: var(--text-secondary, #9ca3af);
  background: var(--card-bg, white);
}

.no-chat-selected svg {
  margin-bottom: 16px;
  opacity: 0.5;
}

.no-chat-selected h3 {
  margin: 0 0 8px;
  color: var(--text-secondary, #6b7280);
}

.no-chat-selected p {
  margin: 0;
}


.chat-input.read-only {
  background: var(--bg-color, #f9fafb);
  border-top: 1px solid var(--border-color, #e5e7eb);
}

.read-only-notice {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  background: rgba(245, 158, 11, 0.1);
  border-radius: 8px;
  margin: 12px;
  color: #b45309;
  font-size: 13px;
}

.read-only-notice svg {
  flex-shrink: 0;
  color: #f59e0b;
}

.read-only-notice strong {
  color: #92400e;
}

/* Statystyki kolejki z Redis */
.queue-stats {
  display: flex;
  gap: 12px;
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px solid var(--border-color, #e5e7eb);
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--text-secondary, #6b7280);
}

.stat-item svg {
  opacity: 0.7;
}

.stat-item.online {
  color: #059669;
}

.stat-item.online svg {
  color: #10b981;
}

/* Kompaktowy widok listy czatów */
.chats-list.compact .chat-item {
  padding: 8px 12px;
}

.chats-list.compact .chat-avatar {
  width: 32px;
  height: 32px;
  font-size: 12px;
}

.chats-list.compact .chat-name {
  font-size: 13px;
}

.chats-list.compact .chat-message {
  font-size: 12px;
}

.chats-list.compact .chat-preview {
  margin-bottom: 2px;
}

.chats-list.compact .chat-badge {
  font-size: 10px;
  padding: 1px 6px;
}

.chats-list.compact .unread-badge {
  width: 18px;
  height: 18px;
  min-width: 18px;
  font-size: 10px;
}

/* ============ ANIMACJE ============ */

/* Lista czatów - animacje wejścia/wyjścia */
.chat-list-enter-active {
  animation: slideInLeft 0.3s ease forwards;
}

.chat-list-leave-active {
  animation: slideOutRight 0.2s ease forwards;
}

.chat-list-move {
  transition: transform 0.3s ease;
}

@keyframes slideOutRight {
  to {
    opacity: 0;
    transform: translateX(30px);
  }
}

/* Wiadomości - animacje */
.message-enter-active {
  animation: messageSlideIn 0.3s ease forwards;
}

.message-leave-active {
  animation: messageSlideOut 0.2s ease forwards;
}

.message-animated {
  animation: fadeInUp 0.3s ease forwards;
}

.message.customer.message-animated {
  animation: slideFromLeft 0.3s ease forwards;
}

.message.agent.message-animated {
  animation: slideFromRight 0.3s ease forwards;
}

@keyframes slideFromLeft {
  from {
    opacity: 0;
    transform: translateX(-20px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

@keyframes slideFromRight {
  from {
    opacity: 0;
    transform: translateX(20px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

@keyframes messageSlideIn {
  from {
    opacity: 0;
    transform: translateY(20px) scale(0.95);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

@keyframes messageSlideOut {
  to {
    opacity: 0;
    transform: scale(0.9);
  }
}

/* Fade slide dla typing indicator */
.fade-slide-enter-active {
  animation: fadeSlideIn 0.3s ease forwards;
}

.fade-slide-leave-active {
  animation: fadeSlideOut 0.2s ease forwards;
}

@keyframes fadeSlideIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes fadeSlideOut {
  to {
    opacity: 0;
    transform: translateY(-10px);
  }
}

/* Chat item hover z animacją */
.chat-item {
  transition: all 0.2s ease;
}

.chat-item:hover {
  transform: translateX(4px);
}

.chat-item.active {
  animation: selectPulse 0.3s ease;
}

@keyframes selectPulse {
  0% { transform: scale(1); }
  50% { transform: scale(0.98); }
  100% { transform: scale(1); }
}

/* Unread badge bounce */
.unread-badge {
  animation: badgeBounce 0.5s ease;
}

@keyframes badgeBounce {
  0%, 100% { transform: scale(1); }
  30% { transform: scale(1.3); }
  60% { transform: scale(0.9); }
}

/* Przycisk wysyłania - efekt przy hover */
.send-btn {
  transition: all 0.2s ease;
}

.send-btn:hover:not(:disabled) {
  transform: translateY(-2px) scale(1.05);
  box-shadow: 0 4px 12px rgba(79, 70, 229, 0.4);
}

.send-btn:active:not(:disabled) {
  transform: scale(0.95);
}

/* Empty state animation */
.empty-state {
  animation: fadeIn 0.5s ease forwards;
}

.empty-state p {
  animation: float 3s ease-in-out infinite;
}
</style>

