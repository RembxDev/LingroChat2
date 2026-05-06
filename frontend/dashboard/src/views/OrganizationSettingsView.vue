<template>
  <div class="settings-view">
    <div class="page-header">
      <h1>🏢 Ustawienia organizacji</h1>
      <p>Konfiguracja widgetu i integracji (tylko administrator)</p>
    </div>

    <!-- Wygląd widgetu -->
    <div class="settings-section animate-fade-in">
      <h2>🎨 Wygląd widgetu</h2>
      <div class="settings-card">
        <div v-if="isLoading" class="loading-state">
          <div class="spinner-small"></div>
          <span>Ładowanie ustawień...</span>
        </div>

        <template v-else>
          <div class="form-group">
            <label for="widgetColor">Kolor główny</label>
            <div class="color-input">
              <input
                id="widgetColor"
                v-model="settings.widgetColor"
                type="color"
                class="color-picker"
              />
              <input
                v-model="settings.widgetColor"
                type="text"
                placeholder="#4F46E5"
                class="color-text"
              />
              <div class="color-presets">
                <button
                  v-for="color in colorPresets"
                  :key="color"
                  :style="{ background: color }"
                  :class="{ active: settings.widgetColor === color }"
                  @click="settings.widgetColor = color"
                  class="color-preset-btn"
                ></button>
              </div>
            </div>
          </div>

          <div class="form-group">
            <label for="welcomeMessage">Wiadomość powitalna</label>
            <textarea
              id="welcomeMessage"
              v-model="settings.welcomeMessage"
              rows="3"
              placeholder="Cześć! Jak możemy Ci pomóc?"
            ></textarea>
          </div>

          <div class="widget-preview">
            <h4>Podgląd widgetu</h4>
            <div class="preview-container">
              <div class="preview-widget animate-scale-in" :style="{ '--preview-color': settings.widgetColor }">
                <div class="preview-header">
                  <span>{{ organizationName }}</span>
                  <span class="preview-status">● Online</span>
                </div>
                <div class="preview-body">
                  <div class="preview-message system">
                    {{ settings.welcomeMessage }}
                  </div>
                  <div class="preview-message customer">
                    Przykładowa wiadomość klienta
                  </div>
                  <div class="preview-message agent">
                    Odpowiedź agenta
                  </div>
                </div>
                <div class="preview-input">
                  <span>Napisz wiadomość...</span>
                  <div class="preview-send-btn" :style="{ background: settings.widgetColor }">➤</div>
                </div>
              </div>
            </div>
          </div>
        </template>
      </div>
    </div>

    <!-- Kod osadzenia -->
    <div class="settings-section animate-fade-in" style="animation-delay: 0.1s">
      <h2>📋 Kod osadzenia</h2>
      <div class="settings-card">
        <p>Skopiuj poniższy kod i wklej go przed zamykającym tagiem <code>&lt;/body&gt;</code> na swojej stronie:</p>
        <div class="code-block">
          <pre><code>{{ embedCode }}</code></pre>
          <button @click="copyCode" class="copy-btn" :class="{ copied: isCopied }">
            {{ isCopied ? '✓ Skopiowano!' : '📋 Kopiuj' }}
          </button>
        </div>
      </div>
    </div>

    <!-- Akcje -->
    <div class="settings-actions animate-fade-in" style="animation-delay: 0.2s">
      <button @click="saveSettings" class="btn btn-primary" :disabled="isSaving">
        <span v-if="isSaving" class="btn-spinner"></span>
        {{ isSaving ? 'Zapisywanie...' : '💾 Zapisz zmiany' }}
      </button>
      <span v-if="saveSuccess" class="save-success animate-fade-in">✓ Zmiany zapisane!</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useAuthStore } from '../stores/auth'
import { api } from '../services/api'

const authStore = useAuthStore()

const organizationName = computed(() => authStore.user?.organizationName || 'Moja Firma')

const settings = reactive({
  widgetColor: '#4F46E5',
  welcomeMessage: 'Cześć! Jak możemy Ci pomóc?'
})

const colorPresets = [
  '#4F46E5', '#6366f1', '#8b5cf6', '#a855f7',
  '#ec4899', '#ef4444', '#f59e0b', '#10b981',
  '#14b8a6', '#06b6d4', '#3b82f6', '#1f2937'
]

const isLoading = ref(true)
const isSaving = ref(false)
const saveSuccess = ref(false)
const isCopied = ref(false)

const embedCode = computed(() => {
  return `<!-- LingroChat Widget -->
<script>
  window.LingroChatConfig = {
    apiKey: 'TWÓJ_KLUCZ_API',
    serverUrl: '${window.location.origin}'
  };
<\/script>
<link rel="stylesheet" href="${window.location.origin}/widget/lingro-chat-widget.css">
<script src="${window.location.origin}/widget/lingro-chat-widget.js"><\/script>`
})

onMounted(async () => {
  await loadSettings()
})

async function loadSettings() {
  isLoading.value = true
  try {
    const data = await api.getSettings()
    settings.widgetColor = data.widgetColor || '#4F46E5'
    settings.welcomeMessage = data.welcomeMessage || 'Cześć! Jak możemy Ci pomóc?'
  } catch (error) {
    console.error('Error loading settings:', error)
  } finally {
    isLoading.value = false
  }
}

async function saveSettings() {
  isSaving.value = true
  saveSuccess.value = false
  try {
    await api.updateSettings({
      widgetColor: settings.widgetColor,
      welcomeMessage: settings.welcomeMessage
    })
    saveSuccess.value = true
    setTimeout(() => {
      saveSuccess.value = false
    }, 3000)
  } catch (error) {
    console.error('Error saving settings:', error)
    alert('Nie udało się zapisać ustawień')
  } finally {
    isSaving.value = false
  }
}

function copyCode() {
  navigator.clipboard.writeText(embedCode.value)
  isCopied.value = true
  setTimeout(() => {
    isCopied.value = false
  }, 2000)
}
</script>

<style scoped>
.settings-view {
  padding: 32px;
  max-width: 900px;
  margin: 0 auto;
}

.page-header {
  margin-bottom: 32px;
}

.page-header h1 {
  font-size: 28px;
  margin: 0 0 8px;
}

.page-header p {
  color: var(--text-secondary);
  margin: 0;
}

.settings-section {
  margin-bottom: 32px;
}

.settings-section h2 {
  font-size: 18px;
  margin: 0 0 16px;
}

.settings-card {
  background: var(--bg-color);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  padding: 24px;
}

.form-group {
  margin-bottom: 20px;
}

.form-group label {
  display: block;
  font-weight: 500;
  margin-bottom: 8px;
  color: var(--text-primary);
}

.form-group input,
.form-group textarea {
  width: 100%;
  padding: 10px 14px;
  border: 1px solid var(--border-color);
  border-radius: 8px;
  font-size: 14px;
  background: var(--bg-color);
  color: var(--text-primary);
}

.form-group textarea {
  resize: vertical;
  min-height: 80px;
}

.color-input {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
}

.color-picker {
  width: 50px !important;
  height: 40px;
  padding: 2px !important;
  cursor: pointer;
}

.color-text {
  width: 120px !important;
  font-family: monospace;
}

.color-presets {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.color-preset-btn {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  border: 2px solid transparent;
  cursor: pointer;
  transition: all 0.2s;
}

.color-preset-btn:hover {
  transform: scale(1.1);
}

.color-preset-btn.active {
  border-color: var(--text-primary);
}

.widget-preview {
  margin-top: 24px;
  padding-top: 24px;
  border-top: 1px solid var(--border-color);
}

.widget-preview h4 {
  margin: 0 0 16px;
  font-size: 14px;
  color: var(--text-secondary);
}

.preview-container {
  display: flex;
  justify-content: center;
  padding: 20px;
  background: #f3f4f6;
  border-radius: 12px;
}

.preview-widget {
  width: 320px;
  background: white;
  border-radius: 16px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.15);
  overflow: hidden;
}

.preview-header {
  background: var(--preview-color);
  color: white;
  padding: 16px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 500;
}

.preview-status {
  font-size: 12px;
  opacity: 0.9;
}

.preview-body {
  padding: 16px;
  min-height: 150px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.preview-message {
  padding: 10px 14px;
  border-radius: 12px;
  font-size: 13px;
  max-width: 85%;
}

.preview-message.system {
  background: #f3f4f6;
  color: #6b7280;
  align-self: flex-start;
}

.preview-message.customer {
  background: #e5e7eb;
  color: #374151;
  align-self: flex-end;
}

.preview-message.agent {
  background: var(--preview-color);
  color: white;
  align-self: flex-start;
}

.preview-input {
  padding: 12px 16px;
  border-top: 1px solid #e5e7eb;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #9ca3af;
  font-size: 13px;
}

.preview-send-btn {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 14px;
}

.code-block {
  position: relative;
  margin-top: 16px;
}

.code-block pre {
  background: #1f2937;
  color: #e5e7eb;
  padding: 16px;
  border-radius: 8px;
  overflow-x: auto;
  font-size: 12px;
  line-height: 1.6;
}

.copy-btn {
  position: absolute;
  top: 8px;
  right: 8px;
  padding: 6px 12px;
  background: #374151;
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 12px;
  transition: all 0.2s;
}

.copy-btn:hover {
  background: #4b5563;
}

.copy-btn.copied {
  background: #10b981;
}

.settings-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}

.btn {
  padding: 12px 24px;
  border-radius: 8px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  border: none;
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.btn-primary {
  background: var(--primary-color, #4F46E5);
  color: white;
}

.btn-primary:hover:not(:disabled) {
  filter: brightness(1.1);
}

.btn-primary:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.save-success {
  color: #10b981;
  font-weight: 500;
}

.loading-state {
  display: flex;
  align-items: center;
  gap: 12px;
  color: var(--text-secondary);
  padding: 20px 0;
}

.spinner-small {
  width: 20px;
  height: 20px;
  border: 2px solid var(--border-color);
  border-top-color: var(--primary-color);
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

.btn-spinner {
  width: 16px;
  height: 16px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.animate-fade-in {
  animation: fadeIn 0.3s ease-out forwards;
  opacity: 0;
}

.animate-scale-in {
  animation: scaleIn 0.3s ease-out forwards;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes scaleIn {
  from {
    opacity: 0;
    transform: scale(0.95);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}
</style>
