<template>
  <div class="settings-view">
    <MeshBackground :opacity="0.4" color="#8b5cf6" :interactive="true" />
    <div class="page-header">
      <h1>⚙️ Ustawienia</h1>
      <p>Twoje preferencje aplikacji</p>
    </div>

    <!-- Tryb ciemny -->
    <div class="settings-section animate-fade-in">
      <h2>🌓 Motyw aplikacji</h2>
      <div class="settings-card">
        <div class="theme-toggle">
          <div class="theme-option" :class="{ active: !isDarkMode && !isAutoTheme }" @click="setTheme(false)">
            <span class="theme-icon">☀️</span>
            <span>Jasny</span>
          </div>
          <div class="theme-option" :class="{ active: isDarkMode && !isAutoTheme }" @click="setTheme(true)">
            <span class="theme-icon">🌙</span>
            <span>Ciemny</span>
          </div>
          <div class="theme-option" :class="{ active: isAutoTheme }" @click="setAutoTheme">
            <span class="theme-icon">🔄</span>
            <span>Automatyczny</span>
          </div>
        </div>
        <p class="theme-hint" v-if="isAutoTheme">
          Motyw zmienia się automatycznie o 18:00 (ciemny) i 6:00 (jasny)
        </p>
      </div>
    </div>

    <!-- Powiadomienia -->
    <div class="settings-section animate-fade-in" style="animation-delay: 0.1s">
      <h2>🔔 Powiadomienia</h2>
      <div class="settings-card">
        <div class="toggle-group">
          <div class="toggle-item">
            <div class="toggle-info">
              <span class="toggle-label">Powiadomienia dźwiękowe</span>
              <span class="toggle-description">Odtwarzaj dźwięk przy nowych wiadomościach</span>
            </div>
            <label class="switch">
              <input type="checkbox" v-model="soundEnabled" @change="saveSoundPreference">
              <span class="slider"></span>
            </label>
          </div>
          <div class="toggle-item">
            <div class="toggle-info">
              <span class="toggle-label">Powiadomienia push</span>
              <span class="toggle-description">Otrzymuj powiadomienia w przeglądarce</span>
            </div>
            <label class="switch">
              <input type="checkbox" v-model="pushEnabled" @change="requestPushPermission">
              <span class="slider"></span>
            </label>
          </div>
        </div>
      </div>
    </div>

    <!-- Wygląd -->
    <div class="settings-section animate-fade-in" style="animation-delay: 0.2s">
      <h2>🎨 Wygląd</h2>
      <div class="settings-card">
        <div class="toggle-group">
          <div class="toggle-item">
            <div class="toggle-info">
              <span class="toggle-label">Kompaktowy widok listy czatów</span>
              <span class="toggle-description">Pokaż więcej czatów na mniejszej przestrzeni</span>
            </div>
            <label class="switch">
              <input type="checkbox" v-model="compactView" @change="saveCompactViewPreference">
              <span class="slider"></span>
            </label>
          </div>
          <div class="toggle-item">
            <div class="toggle-info">
              <span class="toggle-label">Pokaż awatary</span>
              <span class="toggle-description">Wyświetlaj awatary przy wiadomościach</span>
            </div>
            <label class="switch">
              <input type="checkbox" v-model="showAvatars" @change="saveAvatarsPreference">
              <span class="slider"></span>
            </label>
          </div>
        </div>
      </div>
    </div>

    <!-- Link do ustawień organizacji (tylko admin) -->
    <div v-if="isAdmin" class="settings-section animate-fade-in" style="animation-delay: 0.3s">
      <h2>🏢 Ustawienia organizacji</h2>
      <div class="settings-card">
        <p>Zarządzaj wyglądem widgetu, kodem osadzenia i innymi ustawieniami organizacji.</p>
        <router-link to="/organization" class="btn btn-primary" style="margin-top: 16px; display: inline-block;">
          Przejdź do ustawień organizacji →
        </router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useAuthStore } from '../stores/auth'
import { useSettingsStore } from '../stores/settings'
import MeshBackground from '../components/MeshBackground.vue'

const authStore = useAuthStore()
const settingsStore = useSettingsStore()

const isAdmin = computed(() => authStore.isAdmin)

// Computed bindings to store
const isDarkMode = computed(() => settingsStore.isDarkMode)
const isAutoTheme = computed(() => settingsStore.isAutoTheme)
const soundEnabled = computed({
  get: () => settingsStore.soundEnabled,
  set: (val) => settingsStore.setSoundEnabled(val)
})
const pushEnabled = computed({
  get: () => settingsStore.pushEnabled,
  set: (val) => handlePushChange(val)
})
const compactView = computed({
  get: () => settingsStore.compactView,
  set: (val) => settingsStore.setCompactView(val)
})
const showAvatars = computed({
  get: () => settingsStore.showAvatars,
  set: (val) => settingsStore.setShowAvatars(val)
})

onMounted(() => {
  settingsStore.init()
})

function setTheme(dark: boolean) {
  settingsStore.setTheme(dark)
}

function setAutoTheme() {
  settingsStore.setAutoTheme()
}

async function handlePushChange(enabled: boolean) {
  if (enabled) {
    try {
      const permission = await Notification.requestPermission()
      if (permission !== 'granted') {
        alert('Nie udzielono zgody na powiadomienia')
        return
      }
      settingsStore.setPushEnabled(true)
    } catch (error) {
      console.error('Push permission error:', error)
    }
  } else {
    settingsStore.setPushEnabled(false)
  }
}

function saveSoundPreference() {
  // Already handled by computed setter
}

function requestPushPermission() {
  // Already handled by computed setter
}

function saveCompactViewPreference() {
  // Already handled by computed setter
}

function saveAvatarsPreference() {
  // Already handled by computed setter
}
</script>

<style scoped>
.settings-view {
  position: relative;
  padding: 32px;
  max-width: 700px;
  margin: 0 auto;
  min-height: 100%;
  overflow: hidden;
}

.page-header {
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

.settings-section {
  margin-bottom: 32px;
}

.settings-section h2 {
  font-size: 18px;
  color: var(--text-primary, #374151);
  margin: 0 0 16px;
}

.settings-card {
  background: var(--card-bg, white);
  border: 1px solid var(--border-color, #e5e7eb);
  border-radius: 12px;
  padding: 24px;
  transition: all 0.3s ease;
}

/* Theme toggle */
.theme-toggle {
  display: flex;
  gap: 12px;
}

.theme-option {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 16px;
  border: 2px solid var(--border-color, #e5e7eb);
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.theme-option:hover {
  border-color: #4F46E5;
  transform: translateY(-2px);
}

.theme-option.active {
  border-color: #4F46E5;
  background: rgba(79, 70, 229, 0.1);
}

.theme-icon {
  font-size: 24px;
}

.theme-hint {
  margin-top: 12px;
  font-size: 13px;
  color: var(--text-secondary, #6b7280);
  text-align: center;
}

/* Toggle group */
.toggle-group {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.toggle-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid var(--border-color, #e5e7eb);
}

.toggle-item:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.toggle-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.toggle-label {
  font-weight: 500;
  color: var(--text-primary, #1f2937);
}

.toggle-description {
  font-size: 13px;
  color: var(--text-secondary, #6b7280);
}

/* Switch toggle */
.switch {
  position: relative;
  display: inline-block;
  width: 50px;
  height: 28px;
}

.switch input {
  opacity: 0;
  width: 0;
  height: 0;
}

.slider {
  position: absolute;
  cursor: pointer;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: #ccc;
  transition: 0.3s;
  border-radius: 28px;
}

.slider:before {
  position: absolute;
  content: "";
  height: 22px;
  width: 22px;
  left: 3px;
  bottom: 3px;
  background-color: white;
  transition: 0.3s;
  border-radius: 50%;
}

input:checked + .slider {
  background-color: #4F46E5;
}

input:checked + .slider:before {
  transform: translateX(22px);
}

.btn {
  padding: 12px 24px;
  border-radius: 8px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  border: none;
  font-size: 14px;
  text-decoration: none;
}

.btn-primary {
  background: var(--primary-color, #4F46E5);
  color: white;
}

.btn-primary:hover {
  filter: brightness(1.1);
}

.animate-fade-in {
  animation: fadeIn 0.3s ease-out forwards;
  opacity: 0;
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

/* ============ DODATKOWE ANIMACJE ============ */

/* Header slide */
.page-header {
  animation: headerSlideDown 0.4s ease;
}

@keyframes headerSlideDown {
  from {
    opacity: 0;
    transform: translateY(-20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Settings cards stagger */
.settings-card {
  animation: settingsCardIn 0.4s ease forwards;
  opacity: 0;
}

.settings-card:nth-child(1) { animation-delay: 0.1s; }
.settings-card:nth-child(2) { animation-delay: 0.2s; }
.settings-card:nth-child(3) { animation-delay: 0.3s; }
.settings-card:nth-child(4) { animation-delay: 0.4s; }

@keyframes settingsCardIn {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Card hover */
.settings-card {
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.settings-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.1);
}

/* Theme option bounce */
.theme-option {
  transition: all 0.2s ease;
}

.theme-option:hover {
  transform: translateY(-4px) scale(1.02);
}

.theme-option:active {
  transform: scale(0.98);
}

.theme-option.active {
  animation: themeSelected 0.3s ease;
}

@keyframes themeSelected {
  0% { transform: scale(1); }
  50% { transform: scale(1.05); }
  100% { transform: scale(1); }
}

/* Theme icon animation */
.theme-icon {
  transition: transform 0.3s ease;
}

.theme-option:hover .theme-icon {
  transform: scale(1.2) rotate(10deg);
}

/* Switch toggle animation */
.slider {
  transition: background-color 0.3s ease;
}

.slider:before {
  transition: transform 0.3s cubic-bezier(0.68, -0.55, 0.265, 1.55);
}

/* Toggle item hover */
.toggle-item {
  transition: background-color 0.2s ease;
  padding-left: 8px;
  padding-right: 8px;
  margin-left: -8px;
  margin-right: -8px;
  border-radius: 8px;
}

.toggle-item:hover {
  background: var(--bg-color, #f9fafb);
}

/* Button effects */
.btn {
  position: relative;
  overflow: hidden;
}

.btn-primary:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(79, 70, 229, 0.3);
}

.btn-primary:active {
  transform: translateY(0);
}

/* Save notification animation */
@keyframes savedPulse {
  0% { background: var(--card-bg); }
  50% { background: rgba(16, 185, 129, 0.1); }
  100% { background: var(--card-bg); }
}

.settings-card.saved {
  animation: savedPulse 0.5s ease;
}
</style>

