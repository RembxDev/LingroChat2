<template>
  <div class="api-keys-view">
    <MeshBackground :opacity="0.45" color="#f59e0b" :interactive="true" />
    <div class="page-header">
      <div>
        <h1>Klucze API</h1>
        <p>Zarządzaj kluczami API do osadzania widgetu na stronach.</p>
      </div>
      <button @click="showCreateModal = true" class="btn btn-primary">
        + Nowy klucz
      </button>
    </div>

    <div v-if="isLoading" class="loading">Ładowanie...</div>

    <div v-else-if="apiKeys.length === 0" class="empty-state">
      <svg xmlns="http://www.w3.org/2000/svg" width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1">
        <path d="M21 2l-2 2m-7.61 7.61a5.5 5.5 0 1 1-7.778 7.778 5.5 5.5 0 0 1 7.777-7.777zm0 0L15.5 7.5m0 0l3 3L22 7l-3-3m-3.5 3.5L19 4"></path>
      </svg>
      <h3>Brak kluczy API</h3>
      <p>Utwórz klucz API aby osadzić widget na swojej stronie.</p>
      <button @click="showCreateModal = true" class="btn btn-primary">
        Utwórz pierwszy klucz
      </button>
    </div>

    <div v-else class="api-keys-list">
      <div v-for="key in apiKeys" :key="key.id" class="api-key-card">
        <div class="key-info">
          <div class="key-header">
            <h3>{{ key.name }}</h3>
            <span :class="['status-badge', key.isActive ? 'active' : 'inactive']">
              {{ key.isActive ? 'Aktywny' : 'Nieaktywny' }}
            </span>
          </div>
          <div class="key-value">
            <code>{{ key.keyPreview }}</code>
            <button v-if="key.keyValue" @click="copyKey(key.keyValue)" class="copy-btn" title="Kopiuj">
              📋
            </button>
          </div>
          <div class="key-meta">
            <span v-if="key.allowedDomain">🌐 {{ key.allowedDomain }}</span>
            <span>📅 Utworzony: {{ formatDate(key.createdAt) }}</span>
            <span v-if="key.lastUsedAt">⏱️ Ostatnio użyty: {{ formatDate(key.lastUsedAt) }}</span>
          </div>
        </div>
        <div class="key-actions">
          <button @click="deleteKey(key.id)" class="btn btn-danger-outline" :disabled="!key.isActive">
            Dezaktywuj
          </button>
        </div>
      </div>
    </div>

    <!-- Nowo utworzony klucz -->
    <div v-if="newlyCreatedKey" class="new-key-banner">
      <div class="new-key-content">
        <h3>🎉 Klucz API został utworzony!</h3>
        <p>Skopiuj poniższy klucz - nie będzie on ponownie wyświetlany w całości.</p>
        <div class="new-key-value">
          <code>{{ newlyCreatedKey }}</code>
          <button @click="copyKey(newlyCreatedKey)" class="copy-btn">📋 Kopiuj</button>
        </div>
      </div>
      <button @click="newlyCreatedKey = null" class="close-banner">✕</button>
    </div>

    <!-- Modal tworzenia klucza -->
    <div v-if="showCreateModal" class="modal-overlay" @click.self="showCreateModal = false">
      <div class="modal">
        <h2>Nowy klucz API</h2>
        <form @submit.prevent="createKey">
          <div class="form-group">
            <label for="keyName">Nazwa klucza *</label>
            <input
              id="keyName"
              v-model="newKeyForm.name"
              type="text"
              required
              placeholder="np. Widget produkcyjny"
            />
          </div>
          <div class="form-group">
            <label for="allowedDomain">Dozwolona domena (opcjonalnie)</label>
            <input
              id="allowedDomain"
              v-model="newKeyForm.allowedDomain"
              type="text"
              placeholder="https://mojsklep.pl"
            />
            <small>Pozostaw puste aby zezwolić na wszystkie domeny</small>
          </div>
          <div class="modal-actions">
            <button type="button" @click="showCreateModal = false" class="btn btn-secondary">
              Anuluj
            </button>
            <button type="submit" class="btn btn-primary" :disabled="isCreating">
              {{ isCreating ? 'Tworzenie...' : 'Utwórz klucz' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { api } from '../services/api'
import type { ApiKey } from '../types'
import MeshBackground from '../components/MeshBackground.vue'

const apiKeys = ref<ApiKey[]>([])
const isLoading = ref(false)
const isCreating = ref(false)
const showCreateModal = ref(false)
const newlyCreatedKey = ref<string | null>(null)

const newKeyForm = reactive({
  name: '',
  allowedDomain: ''
})

async function loadApiKeys() {
  isLoading.value = true
  try {
    apiKeys.value = await api.getApiKeys()
  } finally {
    isLoading.value = false
  }
}

async function createKey() {
  isCreating.value = true
  try {
    const newKey = await api.createApiKey({
      name: newKeyForm.name,
      allowedDomain: newKeyForm.allowedDomain || undefined
    })

    apiKeys.value.unshift(newKey)
    newlyCreatedKey.value = newKey.keyValue
    showCreateModal.value = false
    newKeyForm.name = ''
    newKeyForm.allowedDomain = ''
  } catch (error) {
    console.error('Error creating API key:', error)
    alert('Błąd tworzenia klucza API')
  } finally {
    isCreating.value = false
  }
}

async function deleteKey(keyId: number) {
  if (!confirm('Czy na pewno chcesz dezaktywować ten klucz? Widget przestanie działać na stronach używających tego klucza.')) {
    return
  }

  try {
    await api.deleteApiKey(keyId)
    const key = apiKeys.value.find(k => k.id === keyId)
    if (key) {
      key.isActive = false
    }
  } catch (error) {
    console.error('Error deleting API key:', error)
    alert('Błąd dezaktywacji klucza')
  }
}

function copyKey(key: string) {
  navigator.clipboard.writeText(key)
  alert('Klucz skopiowany do schowka!')
}

function formatDate(dateString: string): string {
  return new Date(dateString).toLocaleDateString('pl-PL', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

onMounted(loadApiKeys)
</script>

<style scoped>
.api-keys-view {
  position: relative;
  padding: 32px;
  height: 100%;
  overflow-y: auto;
  overflow-x: hidden;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 32px;
}

.page-header h1 {
  margin: 0 0 8px;
  font-size: 28px;
  color: var(--text-primary, #1f2937);
}

.page-header p {
  margin: 0;
  color: var(--text-secondary, #6b7280);
}

.btn {
  padding: 10px 20px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  border: none;
  transition: all 0.2s;
}

.btn-primary {
  background: var(--primary-color, #4F46E5);
  color: white;
}

.btn-primary:hover {
  background: var(--primary-hover, #4338ca);
}

.btn-secondary {
  background: var(--border-color, #e5e7eb);
  color: var(--text-primary, #374151);
}

.btn-secondary:hover {
  background: var(--bg-color, #d1d5db);
}

.btn-danger-outline {
  background: var(--card-bg, white);
  color: var(--danger-color, #dc2626);
  border: 1px solid var(--danger-color, #dc2626);
}

.btn-danger-outline:hover:not(:disabled) {
  background: rgba(239, 68, 68, 0.1);
}

.btn-danger-outline:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.loading, .empty-state {
  text-align: center;
  padding: 60px 20px;
  color: var(--text-secondary, #6b7280);
}

.empty-state svg {
  margin-bottom: 16px;
  opacity: 0.5;
}

.empty-state h3 {
  margin: 0 0 8px;
  color: var(--text-primary, #374151);
}

.empty-state p {
  margin: 0 0 24px;
}

.api-keys-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 900px;
}

.api-key-card {
  background: var(--card-bg, white);
  border: 1px solid var(--border-color, #e5e7eb);
  border-radius: 12px;
  padding: 20px;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  transition: all 0.2s;
}

.api-key-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.key-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.key-header h3 {
  margin: 0;
  font-size: 16px;
  color: var(--text-primary, #1f2937);
}

.status-badge {
  font-size: 12px;
  padding: 4px 10px;
  border-radius: 20px;
}

.status-badge.active {
  background: #d1fae5;
  color: #065f46;
}

.status-badge.inactive {
  background: #fee2e2;
  color: #991b1b;
}

.key-value {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.key-value code {
  background: var(--bg-color, #f3f4f6);
  padding: 8px 12px;
  border-radius: 6px;
  font-size: 14px;
  color: var(--text-primary, #374151);
}

.copy-btn {
  background: none;
  border: none;
  cursor: pointer;
  font-size: 16px;
  padding: 4px;
}

.key-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 13px;
  color: var(--text-secondary, #6b7280);
}

.new-key-banner {
  position: fixed;
  bottom: 24px;
  right: 24px;
  background: #065f46;
  color: white;
  padding: 20px;
  border-radius: 12px;
  max-width: 500px;
  display: flex;
  gap: 16px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.3);
}

.new-key-content h3 {
  margin: 0 0 8px;
}

.new-key-content p {
  margin: 0 0 12px;
  font-size: 14px;
  opacity: 0.9;
}

.new-key-value {
  display: flex;
  align-items: center;
  gap: 8px;
}

.new-key-value code {
  background: rgba(255, 255, 255, 0.2);
  padding: 8px 12px;
  border-radius: 6px;
  font-size: 12px;
  word-break: break-all;
}

.new-key-value .copy-btn {
  color: white;
  background: rgba(255, 255, 255, 0.2);
  padding: 8px 12px;
  border-radius: 6px;
}

.close-banner {
  background: none;
  border: none;
  color: white;
  font-size: 20px;
  cursor: pointer;
  opacity: 0.7;
  align-self: flex-start;
}

.close-banner:hover {
  opacity: 1;
}

.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal {
  background: var(--card-bg, white);
  border-radius: 16px;
  padding: 32px;
  width: 100%;
  max-width: 460px;
}

.modal h2 {
  margin: 0 0 24px;
  color: var(--text-primary, #1f2937);
}

.form-group {
  margin-bottom: 20px;
}

.form-group label {
  display: block;
  margin-bottom: 6px;
  font-size: 14px;
  font-weight: 500;
  color: var(--text-primary, #374151);
}

.form-group input {
  width: 100%;
  padding: 12px 16px;
  border: 1px solid var(--border-color, #d1d5db);
  border-radius: 8px;
  font-size: 16px;
  background: var(--input-bg, white);
  color: var(--text-primary, #1f2937);
}

.form-group input:focus {
  outline: none;
  border-color: var(--primary-color, #4F46E5);
}

.form-group small {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  color: var(--text-secondary, #6b7280);
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 24px;
}

/* ============ ANIMACJE ============ */

/* Header animation */
.page-header {
  animation: headerSlide 0.4s ease;
}

@keyframes headerSlide {
  from {
    opacity: 0;
    transform: translateY(-20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* API Key cards - staggered */
.api-key-card {
  animation: keyCardIn 0.4s ease forwards;
  opacity: 0;
}

.api-key-card:nth-child(1) { animation-delay: 0.1s; }
.api-key-card:nth-child(2) { animation-delay: 0.15s; }
.api-key-card:nth-child(3) { animation-delay: 0.2s; }
.api-key-card:nth-child(4) { animation-delay: 0.25s; }
.api-key-card:nth-child(5) { animation-delay: 0.3s; }

@keyframes keyCardIn {
  from {
    opacity: 0;
    transform: translateX(-20px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

/* Card hover */
.api-key-card {
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.api-key-card:hover {
  transform: translateX(8px);
  border-color: var(--primary-color);
}

/* Copy button animation */
.copy-btn {
  transition: transform 0.2s ease;
}

.copy-btn:hover {
  transform: scale(1.3);
}

.copy-btn:active {
  animation: copyPop 0.3s ease;
}

@keyframes copyPop {
  0% { transform: scale(1); }
  50% { transform: scale(1.5); }
  100% { transform: scale(1.3); }
}

/* Status badge active pulse */
.status-badge.active {
  animation: activePulse 3s ease-in-out infinite;
}

@keyframes activePulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.7; }
}

/* Modal animations */
.modal-overlay {
  animation: fadeIn 0.2s ease;
}

.modal {
  animation: modalPop 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
}

@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

@keyframes modalPop {
  from {
    opacity: 0;
    transform: scale(0.85) translateY(-30px);
  }
  to {
    opacity: 1;
    transform: scale(1) translateY(0);
  }
}

/* New key reveal */
.new-key-display {
  animation: keyReveal 0.5s ease;
}

@keyframes keyReveal {
  from {
    opacity: 0;
    transform: scale(0.9);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

/* Button disabled state */
.btn:disabled {
  transition: opacity 0.2s ease;
}

/* Key value hover */
.key-value code {
  transition: background-color 0.2s ease;
}

.key-value:hover code {
  background: var(--border-color);
}

/* Empty state */
.empty-state {
  animation: emptyFadeIn 0.5s ease;
}

@keyframes emptyFadeIn {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
</style>

