<template>
  <div class="auth-container">
    <DelaunayBackground :opacity="0.4" intensity="low" />
    <div class="auth-card">
      <div class="auth-header">
        <h1>LingroChat</h1>
        <p>Zarejestruj swoją organizację</p>
      </div>

      <form @submit.prevent="handleRegister" class="auth-form">
        <div class="form-group">
          <label for="organizationName">Nazwa organizacji *</label>
          <input
            id="organizationName"
            v-model="form.organizationName"
            type="text"
            required
            placeholder="Moja Firma Sp. z o.o."
            :disabled="isLoading"
          />
        </div>

        <div class="form-row">
          <div class="form-group">
            <label for="firstName">Imię</label>
            <input
              id="firstName"
              v-model="form.firstName"
              type="text"
              placeholder="Jan"
              :disabled="isLoading"
            />
          </div>
          <div class="form-group">
            <label for="lastName">Nazwisko</label>
            <input
              id="lastName"
              v-model="form.lastName"
              type="text"
              placeholder="Kowalski"
              :disabled="isLoading"
            />
          </div>
        </div>

        <div class="form-group">
          <label for="email">Email *</label>
          <input
            id="email"
            v-model="form.email"
            type="email"
            required
            placeholder="admin@mojafirma.pl"
            :disabled="isLoading"
          />
        </div>

        <div class="form-group">
          <label for="password">Hasło *</label>
          <input
            id="password"
            v-model="form.password"
            type="password"
            required
            minlength="6"
            placeholder="Minimum 6 znaków"
            :disabled="isLoading"
          />
        </div>

        <div v-if="error" class="error-message">
          {{ error }}
        </div>

        <button type="submit" class="btn-primary" :disabled="isLoading">
          {{ isLoading ? 'Rejestracja...' : 'Zarejestruj się' }}
        </button>
      </form>

      <div class="auth-footer">
        <p>Masz już konto? <router-link to="/login">Zaloguj się</router-link></p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import DelaunayBackground from '../components/DelaunayBackground.vue'

const router = useRouter()
const authStore = useAuthStore()

const form = reactive({
  organizationName: '',
  firstName: '',
  lastName: '',
  email: '',
  password: ''
})

const error = ref('')
const isLoading = ref(false)

async function handleRegister() {
  error.value = ''
  isLoading.value = true

  try {
    await authStore.register(form)
    router.push('/')
  } catch (e: any) {
    error.value = e.response?.data?.message || 'Błąd rejestracji. Spróbuj ponownie.'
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
  max-width: 480px;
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

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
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

/* ============ ANIMACJE ============ */

/* Container wejście */
.auth-container {
  animation: bgFadeIn 0.5s ease;
}

@keyframes bgFadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

/* Card slide up */
.auth-card {
  animation: cardBounceIn 0.7s cubic-bezier(0.34, 1.56, 0.64, 1);
}

@keyframes cardBounceIn {
  from {
    opacity: 0;
    transform: translateY(50px) scale(0.9);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

/* Logo animation */
.auth-header h1 {
  animation: logoSlide 0.6s ease;
}

@keyframes logoSlide {
  from {
    opacity: 0;
    transform: translateY(-20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Form groups stagger */
.form-row,
.form-group {
  animation: formFadeIn 0.4s ease forwards;
  opacity: 0;
}

.form-row:nth-child(1),
.form-group:nth-child(1) { animation-delay: 0.15s; }
.form-row:nth-child(2),
.form-group:nth-child(2) { animation-delay: 0.25s; }
.form-row:nth-child(3),
.form-group:nth-child(3) { animation-delay: 0.35s; }
.form-row:nth-child(4),
.form-group:nth-child(4) { animation-delay: 0.45s; }

@keyframes formFadeIn {
  from {
    opacity: 0;
    transform: translateX(-15px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

/* Input focus glow */
.form-group input:focus {
  box-shadow: 0 0 0 4px rgba(79, 70, 229, 0.1);
  animation: inputPulse 0.3s ease;
}

@keyframes inputPulse {
  from { box-shadow: 0 0 0 0 rgba(79, 70, 229, 0); }
  to { box-shadow: 0 0 0 4px rgba(79, 70, 229, 0.1); }
}

/* Button animation */
.btn-primary {
  animation: buttonAppear 0.5s ease 0.5s forwards;
  opacity: 0;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

@keyframes buttonAppear {
  from {
    opacity: 0;
    transform: translateY(15px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.btn-primary:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 8px 25px rgba(79, 70, 229, 0.4);
}

.btn-primary:active:not(:disabled) {
  transform: translateY(0) scale(0.98);
}

/* Error message shake */
.error-message {
  animation: errorShake 0.4s ease;
}

@keyframes errorShake {
  0%, 100% { transform: translateX(0); }
  20% { transform: translateX(-10px); }
  40% { transform: translateX(10px); }
  60% { transform: translateX(-5px); }
  80% { transform: translateX(5px); }
}

/* Footer fade in */
.auth-footer {
  animation: footerFade 0.5s ease 0.6s forwards;
  opacity: 0;
}

@keyframes footerFade {
  from { opacity: 0; }
  to { opacity: 1; }
}

/* Link underline animation */
.auth-footer a {
  position: relative;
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

