<template>
  <div class="auth-container">
    <DelaunayBackground :opacity="0.4" intensity="low" />
    <div class="auth-card">
      <div class="auth-header">
        <h1>LingroChat</h1>
        <p>Panel administracyjny</p>
      </div>

      <!-- Komunikat o wylogowaniu z powodu nieaktywności -->
      <div v-if="inactivityLogout" class="inactivity-notice">
        <span class="notice-icon">⏰</span>
        <span>Zostałeś wylogowany z powodu braku aktywności</span>
      </div>

      <form @submit.prevent="handleLogin" class="auth-form">
        <div class="form-group">
          <label for="email">Email</label>
          <input
            id="email"
            v-model="email"
            type="email"
            required
            placeholder="admin@example.com"
            :disabled="isLoading"
          />
        </div>

        <div class="form-group">
          <label for="password">Hasło</label>
          <input
            id="password"
            v-model="password"
            type="password"
            required
            placeholder="••••••••"
            :disabled="isLoading"
          />
        </div>

        <div v-if="error" class="error-message">
          {{ error }}
        </div>

        <button type="submit" class="btn-primary" :disabled="isLoading">
          {{ isLoading ? 'Logowanie...' : 'Zaloguj się' }}
        </button>
      </form>

      <div class="auth-footer">
        <p>Nie masz konta? <router-link to="/register">Zarejestruj organizację</router-link></p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import DelaunayBackground from '../components/DelaunayBackground.vue'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const email = ref('')
const password = ref('')
const error = ref('')
const isLoading = ref(false)
const inactivityLogout = ref(false)

onMounted(() => {
  // Sprawdź czy wylogowano z powodu nieaktywności
  if (route.query.reason === 'inactivity') {
    inactivityLogout.value = true
    // Usuń parametr z URL
    router.replace({ query: {} })
  }
})

async function handleLogin() {
  error.value = ''
  isLoading.value = true
  inactivityLogout.value = false

  try {
    await authStore.login(email.value, password.value)
    router.push('/')
  } catch (e: any) {
    error.value = e.response?.data?.message || 'Błąd logowania. Sprawdź dane.'
  } finally {
    isLoading.value = false
  }
}
</script>

<style scoped>
.auth-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 20px;
}

.auth-card {
  background: var(--card-bg, white);
  border-radius: 16px;
  padding: 40px;
  width: 100%;
  max-width: 400px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
  animation: scaleIn 0.3s ease;
  position: relative;
  z-index: 10;
}

@keyframes scaleIn {
  from { opacity: 0; transform: scale(0.95); }
  to { opacity: 1; transform: scale(1); }
}

.auth-header {
  text-align: center;
  margin-bottom: 32px;
}

.auth-header h1 {
  color: var(--primary-color, #4F46E5);
  margin: 0 0 8px;
  font-size: 28px;
}

.auth-header p {
  color: var(--text-secondary, #6b7280);
  margin: 0;
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.form-group label {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-primary, #374151);
}

.form-group input {
  padding: 12px 16px;
  border: 1px solid var(--border-color, #d1d5db);
  border-radius: 8px;
  font-size: 16px;
  background: var(--input-bg, white);
  color: var(--text-primary, #1f2937);
  transition: border-color 0.2s, box-shadow 0.2s;
}

.form-group input:focus {
  outline: none;
  border-color: var(--primary-color, #4F46E5);
  box-shadow: 0 0 0 3px rgba(79, 70, 229, 0.1);
}

.error-message {
  background: rgba(239, 68, 68, 0.1);
  color: var(--danger-color, #dc2626);
  padding: 12px;
  border-radius: 8px;
  font-size: 14px;
}

.btn-primary {
  background: var(--primary-color, #4F46E5);
  color: white;
  padding: 14px;
  border: none;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s, transform 0.2s;
}

.btn-primary:hover:not(:disabled) {
  background: var(--primary-hover, #4338ca);
  transform: translateY(-1px);
}

.btn-primary:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.auth-footer {
  text-align: center;
  margin-top: 24px;
  padding-top: 24px;
  border-top: 1px solid var(--border-color, #e5e7eb);
}

.auth-footer p {
  color: var(--text-secondary, #6b7280);
  margin: 0;
}

.auth-footer a {
  color: var(--primary-color, #4F46E5);
  text-decoration: none;
  font-weight: 500;
}

.auth-footer a:hover {
  text-decoration: underline;
}

.inactivity-notice {
  background: #fef3c7;
  border: 1px solid #f59e0b;
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 24px;
  display: flex;
  align-items: center;
  gap: 10px;
  color: #92400e;
  font-size: 14px;
}

.notice-icon {
  font-size: 20px;
}

/* ============ ANIMACJE ============ */

/* Container wejście */
.auth-container {
  animation: containerFadeIn 0.5s ease;
}

@keyframes containerFadeIn {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

/* Card slide up */
.auth-card {
  animation: cardSlideUp 0.6s cubic-bezier(0.34, 1.56, 0.64, 1);
}

@keyframes cardSlideUp {
  from {
    opacity: 0;
    transform: translateY(40px) scale(0.95);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

/* Logo animation */
.auth-header h1 {
  animation: logoWave 0.8s ease;
}

@keyframes logoWave {
  0% { opacity: 0; transform: translateY(-20px); }
  50% { transform: translateY(5px); }
  100% { opacity: 1; transform: translateY(0); }
}

/* Form groups stagger */
.form-group {
  animation: formGroupIn 0.4s ease forwards;
  opacity: 0;
}

.form-group:nth-child(1) { animation-delay: 0.2s; }
.form-group:nth-child(2) { animation-delay: 0.3s; }
.form-group:nth-child(3) { animation-delay: 0.4s; }

@keyframes formGroupIn {
  from {
    opacity: 0;
    transform: translateX(-20px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

/* Input focus animation */
.form-group input:focus {
  animation: inputGlow 0.3s ease;
}

@keyframes inputGlow {
  from {
    box-shadow: 0 0 0 0 rgba(79, 70, 229, 0);
  }
  to {
    box-shadow: 0 0 0 4px rgba(79, 70, 229, 0.1);
  }
}

/* Button animation */
.btn-primary {
  animation: buttonFadeIn 0.5s ease 0.5s forwards;
  opacity: 0;
}

@keyframes buttonFadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.btn-primary:hover:not(:disabled) {
  box-shadow: 0 6px 20px rgba(79, 70, 229, 0.4);
}

.btn-primary:active:not(:disabled) {
  transform: translateY(0) scale(0.98);
}

/* Loading button spinner */
.btn-primary:disabled {
  animation: loadingPulse 1.5s ease-in-out infinite;
}

@keyframes loadingPulse {
  0%, 100% { opacity: 0.7; }
  50% { opacity: 0.5; }
}

/* Error message animation */
.error-message {
  animation: errorShake 0.4s ease;
}

@keyframes errorShake {
  0%, 100% { transform: translateX(0); }
  20% { transform: translateX(-8px); }
  40% { transform: translateX(8px); }
  60% { transform: translateX(-4px); }
  80% { transform: translateX(4px); }
}

/* Inactivity notice animation */
.inactivity-notice {
  animation: noticeSlideDown 0.4s ease;
}

@keyframes noticeSlideDown {
  from {
    opacity: 0;
    transform: translateY(-20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Footer fade in */
.auth-footer {
  animation: footerFadeIn 0.5s ease 0.6s forwards;
  opacity: 0;
}

@keyframes footerFadeIn {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

/* Link hover effect */
.auth-footer a {
  position: relative;
  transition: color 0.2s ease;
}

.auth-footer a::after {
  content: '';
  position: absolute;
  bottom: -2px;
  left: 0;
  width: 0;
  height: 2px;
  background: var(--primary-color);
  transition: width 0.2s ease;
}

.auth-footer a:hover::after {
  width: 100%;
}
</style>

