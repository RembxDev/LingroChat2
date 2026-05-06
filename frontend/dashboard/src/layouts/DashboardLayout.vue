<template>
  <div class="dashboard-layout">
    <!-- Sidebar -->
    <aside class="sidebar">
      <div class="sidebar-header">
        <h1>LingroChat</h1>
      </div>

      <nav class="sidebar-nav">
        <router-link to="/" class="nav-item" :class="{ active: $route.name === 'chats' }">
          <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"></path>
          </svg>
          <span>Czaty</span>
          <span v-if="pendingCount > 0" class="badge">{{ pendingCount }}</span>
        </router-link>

        <!-- Analityka - dostępna dla wszystkich -->
        <router-link to="/analytics" class="nav-item" :class="{ active: $route.name === 'analytics' }">
          <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <line x1="18" y1="20" x2="18" y2="10"></line>
            <line x1="12" y1="20" x2="12" y2="4"></line>
            <line x1="6" y1="20" x2="6" y2="14"></line>
          </svg>
          <span>Analityka</span>
        </router-link>

        <!-- Ustawienia lokalne - dostępne dla wszystkich -->
        <router-link to="/settings" class="nav-item" :class="{ active: $route.name === 'settings' }">
          <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <circle cx="12" cy="12" r="3"></circle>
            <path d="M12 1v2m0 18v2M4.22 4.22l1.42 1.42m12.72 12.72l1.42 1.42M1 12h2m18 0h2M4.22 19.78l1.42-1.42M18.36 5.64l1.42-1.42"></path>
          </svg>
          <span>Ustawienia</span>
        </router-link>

        <!-- Sekcja tylko dla admina -->
        <template v-if="authStore.isAdmin">
          <div class="nav-divider"></div>
          <span class="nav-section-title">Administracja</span>

          <router-link to="/team" class="nav-item" :class="{ active: $route.name === 'team' }">
            <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"></path>
              <circle cx="9" cy="7" r="4"></circle>
              <path d="M23 21v-2a4 4 0 0 0-3-3.87"></path>
              <path d="M16 3.13a4 4 0 0 1 0 7.75"></path>
            </svg>
            <span>Zespół</span>
          </router-link>

          <router-link to="/organization" class="nav-item" :class="{ active: $route.name === 'organization' }">
            <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"></path>
              <polyline points="9 22 9 12 15 12 15 22"></polyline>
            </svg>
            <span>Organizacja</span>
          </router-link>

          <router-link to="/api-keys" class="nav-item" :class="{ active: $route.name === 'api-keys' }">
            <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M21 2l-2 2m-7.61 7.61a5.5 5.5 0 1 1-7.778 7.778 5.5 5.5 0 0 1 7.777-7.777zm0 0L15.5 7.5m0 0l3 3L22 7l-3-3m-3.5 3.5L19 4"></path>
            </svg>
            <span>Klucze API</span>
          </router-link>
        </template>
      </nav>

      <!-- Sekcja notatek i ogłoszeń -->
      <div class="sidebar-extras">
        <SidebarAnnouncements />
        <SidebarNotes />
      </div>

      <div class="sidebar-footer">
        <div class="user-info">
          <div class="user-avatar">
            {{ userInitials }}
          </div>
          <div class="user-details">
            <span class="user-name">{{ authStore.fullName }}</span>
            <span class="user-role">{{ authStore.isAdmin ? 'Administrator' : 'Agent' }}</span>
          </div>
        </div>
        <button @click="handleLogout" class="logout-btn" title="Wyloguj">
          <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"></path>
            <polyline points="16 17 21 12 16 7"></polyline>
            <line x1="21" y1="12" x2="9" y2="12"></line>
          </svg>
        </button>
      </div>
    </aside>

    <!-- Main content -->
    <main class="main-content">
      <router-view />
    </main>

    <!-- Ostrzeżenie o nieaktywności -->
    <InactivityWarning />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { useChatsStore } from '../stores/chats'
import { activityMonitor } from '../services/activityMonitor'
import InactivityWarning from '../components/InactivityWarning.vue'
import SidebarNotes from '../components/SidebarNotes.vue'
import SidebarAnnouncements from '../components/SidebarAnnouncements.vue'

const router = useRouter()
const authStore = useAuthStore()
const chatsStore = useChatsStore()

const pendingCount = computed(() => chatsStore.pendingChats.length)

const userInitials = computed(() => {
  const name = authStore.fullName
  if (!name) return '?'
  const parts = name.split(' ').filter(p => p.length > 0)
  if (parts.length >= 2) {
    const first = parts[0]?.charAt(0) || ''
    const second = parts[1]?.charAt(0) || ''
    return (first + second).toUpperCase()
  }
  return name.substring(0, 2).toUpperCase()
})

async function handleLogout() {
  activityMonitor.stopMonitoring()
  await authStore.logout()
  router.push('/login')
}

onMounted(() => {
  chatsStore.loadChats()
  chatsStore.initNotifications()

  activityMonitor.startMonitoring()
})

onUnmounted(() => {

  activityMonitor.stopMonitoring()
})
</script>

<style scoped>
.dashboard-layout {
  display: flex;
  height: 100vh;
  background: var(--bg-color, #f3f4f6);
}

.sidebar {
  width: 260px;
  background: var(--sidebar-bg, #1f2937);
  color: white;
  display: flex;
  flex-direction: column;
  animation: fadeInLeft 0.3s ease;
}

.sidebar-header {
  padding: 20px;
  border-bottom: 1px solid rgba(255,255,255,0.1);
}

.sidebar-header h1 {
  margin: 0;
  font-size: 22px;
  color: var(--primary-color, #4F46E5);
}

.sidebar-nav {
  flex: 1;
  padding: 16px 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-radius: 8px;
  color: #9ca3af;
  text-decoration: none;
  transition: all 0.2s ease;
}

.nav-item:hover {
  background: rgba(255,255,255,0.1);
  color: white;
  transform: translateX(4px);
}

.nav-item.active {
  background: var(--primary-color, #4F46E5);
  color: white;
}

.nav-item .badge {
  margin-left: auto;
  background: #ef4444;
  color: white;
  font-size: 12px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 10px;
  animation: pulse 2s infinite;
}

.nav-divider {
  height: 1px;
  background: rgba(255, 255, 255, 0.1);
  margin: 12px 0;
}

.nav-section-title {
  font-size: 11px;
  font-weight: 600;
  color: #6b7280;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  padding: 8px 16px 4px;
}

.sidebar-extras {
  padding: 8px 0;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  margin-top: auto;
  max-height: 40vh;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: rgba(255, 255, 255, 0.1) transparent;
}

.sidebar-extras::-webkit-scrollbar {
  width: 4px;
}

.sidebar-extras::-webkit-scrollbar-track {
  background: transparent;
}

.sidebar-extras::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.1);
  border-radius: 2px;
}

.sidebar-footer {
  padding: 16px;
  border-top: 1px solid rgba(255,255,255,0.1);
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-info {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-avatar {
  width: 40px;
  height: 40px;
  background: var(--primary-color, #4F46E5);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  font-size: 14px;
  transition: transform 0.2s ease;
}

.user-avatar:hover {
  transform: scale(1.1);
}

.user-details {
  display: flex;
  flex-direction: column;
}

.user-name {
  font-size: 14px;
  font-weight: 500;
}

.user-role {
  font-size: 12px;
  color: #9ca3af;
}

.logout-btn {
  background: none;
  border: none;
  color: #9ca3af;
  cursor: pointer;
  padding: 8px;
  border-radius: 6px;
  transition: all 0.2s ease;
}

.logout-btn:hover {
  background: rgba(255,255,255,0.1);
  color: white;
  transform: rotate(10deg);
}

.main-content {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  background: var(--bg-color, #f3f4f6);
}

@keyframes fadeInLeft {
  from {
    opacity: 0;
    transform: translateX(-20px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.6; }
}

/* Dodatkowe animacje dla nawigacji */
.nav-item {
  position: relative;
  overflow: hidden;
}

.nav-item::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  height: 100%;
  width: 3px;
  background: var(--primary-color);
  transform: scaleY(0);
  transition: transform 0.2s ease;
}

.nav-item.active::before {
  transform: scaleY(1);
}

.nav-item svg {
  transition: transform 0.2s ease;
}

.nav-item:hover svg {
  transform: scale(1.1);
}

/* Animacja badge */
.badge {
  animation: badgePop 0.3s ease;
}

@keyframes badgePop {
  0% { transform: scale(0); }
  50% { transform: scale(1.2); }
  100% { transform: scale(1); }
}

/* Animacja avatara */
.user-avatar {
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.user-avatar:hover {
  transform: scale(1.1);
  box-shadow: 0 0 0 3px rgba(79, 70, 229, 0.3);
}

/* Ripple effect dla przycisków */
.logout-btn {
  position: relative;
  overflow: hidden;
}

.logout-btn::after {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 0;
  height: 0;
  background: rgba(255,255,255,0.3);
  border-radius: 50%;
  transform: translate(-50%, -50%);
  transition: width 0.3s ease, height 0.3s ease;
}

.logout-btn:active::after {
  width: 100px;
  height: 100px;
}

/* Staggered animation dla menu */
.nav-item:nth-child(1) { animation: fadeInLeft 0.3s ease 0.1s both; }
.nav-item:nth-child(2) { animation: fadeInLeft 0.3s ease 0.15s both; }
.nav-item:nth-child(3) { animation: fadeInLeft 0.3s ease 0.2s both; }
.nav-item:nth-child(4) { animation: fadeInLeft 0.3s ease 0.25s both; }
.nav-item:nth-child(5) { animation: fadeInLeft 0.3s ease 0.3s both; }
.nav-item:nth-child(6) { animation: fadeInLeft 0.3s ease 0.35s both; }

/* Sekcja admina z animacją */
.nav-divider {
  animation: fadeIn 0.5s ease 0.3s both;
}

.nav-section-title {
  animation: fadeIn 0.5s ease 0.35s both;
}

/* Header logo animacja */
.sidebar-header h1 {
  animation: logoSlide 0.5s ease;
}

@keyframes logoSlide {
  from {
    opacity: 0;
    transform: translateY(-10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Footer wejście */
.sidebar-footer {
  animation: fadeInUp 0.4s ease 0.4s both;
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}
</style>

