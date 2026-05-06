<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="activityMonitor.showInactivityWarning.value" class="inactivity-overlay">
        <div class="inactivity-modal">
          <div class="modal-icon">⏰</div>

          <h2>Czy nadal tu jesteś?</h2>

          <p class="warning-text">
            Nie wykryto aktywności przez dłuższy czas.<br>
            Ze względów bezpieczeństwa zostaniesz automatycznie wylogowany.
          </p>

          <div class="countdown">
            <span class="countdown-time">{{ activityMonitor.formatTime(activityMonitor.secondsUntilLogout.value) }}</span>
            <span class="countdown-label">do wylogowania</span>
          </div>

          <div class="modal-actions">
            <button @click="stayLoggedIn" class="btn btn-primary btn-large">
              ✓ Tak, jestem tutaj
            </button>
            <button @click="logoutNow" class="btn btn-secondary">
              Wyloguj teraz
            </button>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { activityMonitor } from '../services/activityMonitor'
import { useAuthStore } from '../stores/auth'

const authStore = useAuthStore()

function stayLoggedIn() {
  activityMonitor.confirmActivity()
}

async function logoutNow() {
  activityMonitor.stopMonitoring()
  await authStore.logout()
  window.location.href = '/login'
}
</script>

<style scoped>
.inactivity-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.7);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 10000;
}

.inactivity-modal {
  background: white;
  border-radius: 16px;
  padding: 40px;
  max-width: 420px;
  width: 90%;
  text-align: center;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
}

.modal-icon {
  font-size: 48px;
  margin-bottom: 20px;
}

h2 {
  margin: 0 0 16px;
  font-size: 24px;
  color: #1f2937;
}

.warning-text {
  color: #6b7280;
  margin: 0 0 24px;
  line-height: 1.6;
}

.countdown {
  background: #fef3c7;
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 24px;
}

.countdown-time {
  display: block;
  font-size: 48px;
  font-weight: 700;
  color: #92400e;
  font-family: monospace;
}

.countdown-label {
  display: block;
  font-size: 14px;
  color: #92400e;
}

.modal-actions {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.btn {
  padding: 14px 28px;
  border-radius: 8px;
  font-weight: 600;
  cursor: pointer;
  border: none;
  font-size: 16px;
}

.btn-primary {
  background: #4F46E5;
  color: white;
}

.btn-large {
  padding: 18px 32px;
  font-size: 18px;
}

.btn-secondary {
  background: transparent;
  color: #6b7280;
}

.fade-enter-active, .fade-leave-active {
  transition: opacity 0.3s;
}

.fade-enter-from, .fade-leave-to {
  opacity: 0;
}
</style>
