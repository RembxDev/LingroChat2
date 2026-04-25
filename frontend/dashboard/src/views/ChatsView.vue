<template>
  <div class="chats-view">
    <!-- Lista czatów -->
    <div class="chats-list">
      <div class="chats-list-header">
        <h2>Czaty</h2>
        <div class="chats-stats">
          <span class="stat pending">{{ chatsStore.pendingChats.length }} oczekujących</span>
          <span class="stat active">{{ chatsStore.activeChats.length }} aktywnych</span>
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
        <div
          v-for="chat in chatsStore.sortedChats"
          :key="chat.id"
          :class="['chat-item', { active: chat.id === chatsStore.currentChatId, pending: chat.status === 'PENDING' }]"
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
              <span v-if="chat.lastMessage" class="chat-message">
                {{ chat.lastMessage.senderType === 'CUSTOMER' ? '' : 'Ty: ' }}{{ truncate(chat.lastMessage.content, 40) }}
              </span>
              <span v-else class="chat-message empty">Nowy czat</span>
            </div>
            <div v-if="chat.status === 'PENDING'" class="chat-badge">
              Oczekuje
            </div>
          </div>
          <div v-if="chat.unreadCount > 0" class="unread-badge">
            {{ chat.unreadCount }}
          </div>
        </div>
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
              v-if="chatsStore.currentChat.status === 'ACTIVE'"
              @click="closeChat"
              class="btn btn-danger"
            >
              Zamknij czat
            </button>
          </div>
        </div>

        <!-- Wiadomości -->
        <div class="chat-messages" ref="messagesContainer">
          <div
            v-for="message in chatsStore.messages"
            :key="message.id"
            :class="['message', message.senderType.toLowerCase()]"
          >
            <div class="message-content">
              {{ message.content }}
            </div>
            <div class="message-meta">
              <span class="message-sender">{{ message.senderName }}</span>
              <span class="message-time">{{ formatTime(message.createdAt) }}</span>
            </div>
          </div>

          <div v-if="chatsStore.isAgentTyping" class="message customer typing">
            <div class="typing-indicator">
              <span></span><span></span><span></span>
            </div>
          </div>
        </div>

        <!-- Input -->
        <div class="chat-input">
          <textarea
            v-model="messageInput"
            @keydown.enter.exact.prevent="sendMessage"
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
import { ref, watch, nextTick } from 'vue'
import { useChatsStore } from '../stores/chats'

const chatsStore = useChatsStore()
const messageInput = ref('')
const messagesContainer = ref<HTMLElement | null>(null)

function selectChat(chatId: number) {
  chatsStore.selectChat(chatId)
}

async function assignChat() {
  if (!chatsStore.currentChatId) return
  await chatsStore.assignToChat(chatsStore.currentChatId)
}

async function closeChat() {
  if (!chatsStore.currentChatId) return
  await chatsStore.closeChat(chatsStore.currentChatId)
}

async function sendMessage() {
  const content = messageInput.value.trim()
  if (!content) return

  messageInput.value = ''
  await chatsStore.sendMessage(content)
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

watch(() => chatsStore.messages.length, scrollToBottom)
</script>

<style scoped>
.chats-view {
  display: flex;
  height: 100%;
}

.chats-list {
  width: 360px;
  background: white;
  border-right: 1px solid #e5e7eb;
  display: flex;
  flex-direction: column;
}

.chats-list-header {
  padding: 20px;
  border-bottom: 1px solid #e5e7eb;
}

.chats-list-header h2 {
  margin: 0 0 8px;
  font-size: 20px;
  color: #1f2937;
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
  color: #6b7280;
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
  border-bottom: 1px solid #f3f4f6;
  transition: background 0.2s;
  position: relative;
}

.chat-item:hover {
  background: #f9fafb;
}

.chat-item.active {
  background: #eff6ff;
  border-left: 3px solid #4F46E5;
}

.chat-item.pending {
  background: #fffbeb;
}

.chat-avatar {
  width: 44px;
  height: 44px;
  background: #e5e7eb;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  color: #6b7280;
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
  color: #1f2937;
}

.chat-time {
  font-size: 12px;
  color: #9ca3af;
}

.chat-preview {
  margin-bottom: 4px;
}

.chat-message {
  font-size: 14px;
  color: #6b7280;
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
  background: white;
}

.chat-window-header {
  padding: 16px 24px;
  border-bottom: 1px solid #e5e7eb;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.chat-customer-info h3 {
  margin: 0 0 4px;
  font-size: 18px;
  color: #1f2937;
}

.customer-page {
  font-size: 12px;
  color: #6b7280;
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
}

.message.agent {
  align-self: flex-end;
}

.message.system {
  align-self: center;
  max-width: 90%;
}

.message-content {
  padding: 12px 16px;
  border-radius: 16px;
  word-wrap: break-word;
}

.message.customer .message-content {
  background: #f3f4f6;
  color: #1f2937;
  border-bottom-left-radius: 4px;
}

.message.agent .message-content {
  background: #4F46E5;
  color: white;
  border-bottom-right-radius: 4px;
}

.message.system .message-content {
  background: #fef3c7;
  color: #92400e;
  text-align: center;
  font-size: 13px;
}

.message-meta {
  display: flex;
  gap: 8px;
  margin-top: 4px;
  padding: 0 4px;
  font-size: 11px;
  color: #9ca3af;
}

.message.agent .message-meta {
  justify-content: flex-end;
}

.typing-indicator {
  display: flex;
  gap: 4px;
  padding: 12px 16px;
  background: #f3f4f6;
  border-radius: 16px;
  border-bottom-left-radius: 4px;
}

.typing-indicator span {
  width: 8px;
  height: 8px;
  background: #9ca3af;
  border-radius: 50%;
  animation: typing 1.4s infinite ease-in-out;
}

.typing-indicator span:nth-child(2) { animation-delay: 0.2s; }
.typing-indicator span:nth-child(3) { animation-delay: 0.4s; }

@keyframes typing {
  0%, 60%, 100% { transform: translateY(0); }
  30% { transform: translateY(-4px); }
}

.chat-input {
  padding: 16px 24px;
  border-top: 1px solid #e5e7eb;
  display: flex;
  gap: 12px;
  align-items: flex-end;
}

.chat-input textarea {
  flex: 1;
  padding: 12px 16px;
  border: 1px solid #d1d5db;
  border-radius: 24px;
  resize: none;
  font-size: 14px;
  font-family: inherit;
  max-height: 120px;
  outline: none;
}

.chat-input textarea:focus {
  border-color: #4F46E5;
}

.chat-input textarea:disabled {
  background: #f3f4f6;
}

.send-btn {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: #4F46E5;
  color: white;
  border: none;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.2s;
}

.send-btn:hover:not(:disabled) {
  background: #4338ca;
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
  color: #9ca3af;
}

.no-chat-selected svg {
  margin-bottom: 16px;
  opacity: 0.5;
}

.no-chat-selected h3 {
  margin: 0 0 8px;
  color: #6b7280;
}

.no-chat-selected p {
  margin: 0;
}
</style>

