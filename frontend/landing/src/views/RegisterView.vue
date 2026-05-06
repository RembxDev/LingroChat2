<template>
  <div class="auth-page">
    <router-link to="/" class="back-link">
      <span>←</span> Powrót do strony głównej
    </router-link>

    <div class="auth-container">
      <div class="auth-header">
        <div class="logo">
          <span class="logo-icon">💬</span>
          <span class="logo-text">LingroChat</span>
        </div>
        <h1>Utwórz konto</h1>
        <p>Zarejestruj swoją organizację i zacznij używać LingroChat</p>
      </div>

      <form @submit.prevent="handleRegister" class="auth-form">
        <div v-if="error" class="error-message">
          {{ error }}
        </div>

        <div class="form-group">
          <label for="organizationName">Nazwa organizacji *</label>
          <input
            id="organizationName"
            v-model="form.organizationName"
            type="text"
            placeholder="np. Mój Sklep"
            required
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
            placeholder="twoj@email.pl"
            required
            :disabled="isLoading"
          />
        </div>

        <div class="form-group">
          <label for="password">Hasło *</label>
          <input
            id="password"
            v-model="form.password"
            type="password"
            placeholder="Min. 8 znaków"
            required
            minlength="8"
            :disabled="isLoading"
          />
        </div>

        <div class="form-group">
          <label for="domain">Domena sklepu (opcjonalnie)</label>
          <input
            id="domain"
            v-model="form.domain"
            type="text"
            placeholder="https://mojsklep.pl"
            :disabled="isLoading"
          />
          <small>Możesz dodać później w ustawieniach</small>
        </div>

        <button type="submit" class="btn-primary btn-full" :disabled="isLoading">
          {{ isLoading ? 'Tworzenie konta...' : 'Utwórz konto' }}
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
import { api } from '../services/api'

const form = reactive({
  organizationName: '',
  firstName: '',
  lastName: '',
  email: '',
  password: '',
  domain: ''
})

const error = ref('')
const isLoading = ref(false)

const DASHBOARD_URL = import.meta.env.VITE_DASHBOARD_URL || 'http://localhost:5174'

async function handleRegister() {
  error.value = ''
  isLoading.value = true

  try {
    const response = await api.register({
      organizationName: form.organizationName,
      email: form.email,
      password: form.password,
      firstName: form.firstName || undefined,
      lastName: form.lastName || undefined,
      domain: form.domain || undefined
    })

    // Zapisz token i dane użytkownika
    localStorage.setItem('token', response.token)
    localStorage.setItem('user', JSON.stringify({
      id: response.userId,
      email: response.email,
      fullName: response.fullName,
      role: response.role,
      organizationId: response.organizationId,
      organizationName: response.organizationName
    }))

    // Przekieruj do dashboardu
    window.location.href = `${DASHBOARD_URL}?token=${response.token}`
  } catch (err: any) {
    if (err.response?.status === 409) {
      error.value = 'Użytkownik z tym adresem email już istnieje'
    } else if (err.response?.data?.message) {
      error.value = err.response.data.message
    } else {
      error.value = 'Wystąpił błąd podczas rejestracji. Spróbuj ponownie.'
    }
  } finally {
    isLoading.value = false
  }
}
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #f5f7ff 0%, #ede9fe 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
}

.back-link {
  position: absolute;
  top: 24px;
  left: 24px;
  color: #6b7280;
  text-decoration: none;
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: color 0.2s;
}

.back-link:hover {
  color: #4F46E5;
}

.auth-container {
  background: white;
  border-radius: 20px;
  padding: 48px;
  width: 100%;
  max-width: 480px;
  box-shadow: 0 20px 60px rgba(79, 70, 229, 0.1);
}

.auth-header {
  text-align: center;
  margin-bottom: 32px;
}

.logo {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  font-size: 24px;
  font-weight: 700;
  margin-bottom: 24px;
}

.logo-icon {
  font-size: 32px;
}

.auth-header h1 {
  font-size: 28px;
  font-weight: 700;
  color: #1f2937;
  margin-bottom: 8px;
}

.auth-header p {
  color: #6b7280;
  font-size: 14px;
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.form-row {
  display: flex;
  gap: 16px;
}

.form-row .form-group {
  flex: 1;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.form-group label {
  font-size: 14px;
  font-weight: 500;
  color: #374151;
}

.form-group input {
  padding: 14px 16px;
  border: 2px solid #e5e7eb;
  border-radius: 10px;
  font-size: 16px;
  transition: all 0.2s;
}

.form-group input:focus {
  outline: none;
  border-color: #4F46E5;
  box-shadow: 0 0 0 3px rgba(79, 70, 229, 0.1);
}

.form-group input:disabled {
  background: #f9fafb;
  cursor: not-allowed;
}

.form-group small {
  font-size: 12px;
  color: #9ca3af;
}

.btn-primary {
  background: #4F46E5;
  color: white;
  padding: 14px 24px;
  border-radius: 10px;
  font-size: 16px;
  font-weight: 600;
  border: none;
  cursor: pointer;
  transition: background 0.2s;
  margin-top: 8px;
}

.btn-primary:hover:not(:disabled) {
  background: #4338ca;
}

.btn-primary:disabled {
  background: #9ca3af;
  cursor: not-allowed;
}

.btn-full {
  width: 100%;
}

.error-message {
  background: #fef2f2;
  color: #dc2626;
  padding: 12px 16px;
  border-radius: 8px;
  font-size: 14px;
  text-align: center;
}

.auth-footer {
  text-align: center;
  margin-top: 24px;
  padding-top: 24px;
  border-top: 1px solid #e5e7eb;
}

.auth-footer p {
  color: #6b7280;
  font-size: 14px;
}

.auth-footer a {
  color: #4F46E5;
  text-decoration: none;
  font-weight: 500;
}

.auth-footer a:hover {
  text-decoration: underline;
}

@media (max-width: 480px) {
  .auth-container {
    padding: 32px 24px;
  }

  .form-row {
    flex-direction: column;
    gap: 18px;
  }
}
</style>

