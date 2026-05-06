<template>
  <div class="team-view"><MeshBackground :opacity="0.45" color="#10b981" :interactive="true" />
    <div class="page-header">
      <div>
        <h1>Zespół</h1>
        <p>Zarządzaj członkami zespołu obsługi klienta</p>
      </div>
      <button @click="showAddModal = true" class="btn btn-primary">
        + Dodaj członka
      </button>
    </div>

    <div v-if="isLoading" class="loading">Ładowanie...</div>

    <div v-else-if="teamMembers.length === 0" class="empty-state">
      <svg xmlns="http://www.w3.org/2000/svg" width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1">
        <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"></path>
        <circle cx="9" cy="7" r="4"></circle>
        <path d="M23 21v-2a4 4 0 0 0-3-3.87"></path>
        <path d="M16 3.13a4 4 0 0 1 0 7.75"></path>
      </svg>
      <h3>Brak członków zespołu</h3>
      <p>Dodaj agentów aby mogli obsługiwać czaty z klientami</p>
      <button @click="showAddModal = true" class="btn btn-primary">
        Dodaj pierwszego członka
      </button>
    </div>

    <div v-else class="team-grid">
      <div v-for="member in teamMembers" :key="member.id" class="team-card">
        <div class="member-avatar" :class="{ online: member.status === 'ONLINE' }">
          {{ getInitials(member.fullName) }}
        </div>
        <div class="member-info">
          <h3>{{ member.fullName }}</h3>
          <span class="member-email">{{ member.email }}</span>
          <div class="member-meta">
            <span :class="['role-badge', member.role.toLowerCase()]">
              {{ member.role === 'ADMIN' ? 'Administrator' : 'Agent' }}
            </span>
            <span :class="['status-badge', member.status.toLowerCase()]">
              {{ member.status === 'ONLINE' ? 'Online' : 'Offline' }}
            </span>
          </div>
        </div>
        <div class="member-stats">
          <div class="stat">
            <span class="stat-value">{{ member.activeChats || 0 }}</span>
            <span class="stat-label">Aktywne czaty</span>
          </div>
          <div class="stat">
            <span class="stat-value">{{ member.totalChats || 0 }}</span>
            <span class="stat-label">Wszystkie czaty</span>
          </div>
        </div>
        <div class="member-actions" v-if="member.id !== currentUserId">
          <button @click="editMember(member)" class="btn-icon" title="Edytuj">
            ✏️
          </button>
          <button @click="removeMember(member.id)" class="btn-icon danger" title="Usuń">
            🗑️
          </button>
        </div>
      </div>
    </div>

    <!-- Modal dodawania członka -->
    <div v-if="showAddModal" class="modal-overlay" @click.self="showAddModal = false">
      <div class="modal">
        <h2>{{ editingMember ? 'Edytuj członka' : 'Dodaj nowego członka' }}</h2>
        <form @submit.prevent="saveMember">
          <div class="form-row">
            <div class="form-group">
              <label for="firstName">Imię</label>
              <input
                id="firstName"
                v-model="memberForm.firstName"
                type="text"
                required
                placeholder="Jan"
              />
            </div>
            <div class="form-group">
              <label for="lastName">Nazwisko</label>
              <input
                id="lastName"
                v-model="memberForm.lastName"
                type="text"
                required
                placeholder="Kowalski"
              />
            </div>
          </div>

          <div class="form-group">
            <label for="email">Email</label>
            <input
              id="email"
              v-model="memberForm.email"
              type="email"
              required
              placeholder="jan@firma.pl"
              :disabled="!!editingMember"
            />
          </div>

          <div class="form-group" v-if="!editingMember">
            <label for="password">Hasło</label>
            <input
              id="password"
              v-model="memberForm.password"
              type="password"
              required
              placeholder="Min. 6 znaków"
              minlength="6"
            />
          </div>

          <div class="form-group">
            <label for="role">Rola</label>
            <select id="role" v-model="memberForm.role">
              <option value="AGENT">Agent</option>
              <option value="ADMIN">Administrator</option>
            </select>
          </div>

          <div class="modal-actions">
            <button type="button" @click="closeModal" class="btn btn-secondary">
              Anuluj
            </button>
            <button type="submit" class="btn btn-primary" :disabled="isSaving">
              {{ isSaving ? 'Zapisywanie...' : (editingMember ? 'Zapisz zmiany' : 'Dodaj członka') }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, computed } from 'vue'
import { api } from '../services/api'
import { useAuthStore } from '../stores/auth'
import MeshBackground from '../components/MeshBackground.vue'

interface TeamMember {
  id: number
  email: string
  firstName: string | null
  lastName: string | null
  fullName: string
  role: 'ADMIN' | 'AGENT'
  status: 'ONLINE' | 'OFFLINE'
  activeChats?: number
  totalChats?: number
}

const authStore = useAuthStore()
const currentUserId = computed(() => authStore.user?.userId)

const teamMembers = ref<TeamMember[]>([])
const isLoading = ref(false)
const isSaving = ref(false)
const showAddModal = ref(false)
const editingMember = ref<TeamMember | null>(null)

const memberForm = reactive({
  firstName: '',
  lastName: '',
  email: '',
  password: '',
  role: 'AGENT' as 'ADMIN' | 'AGENT'
})

async function loadTeam() {
  isLoading.value = true
  try {
    teamMembers.value = await api.getTeamMembers()
  } catch (error) {
    console.error('Error loading team:', error)
  } finally {
    isLoading.value = false
  }
}

function getInitials(name: string): string {
  if (!name) return '?'
  const parts = name.split(' ').filter(p => p.length > 0)
  if (parts.length >= 2) {
    return (parts[0]?.charAt(0) || '') + (parts[1]?.charAt(0) || '')
  }
  return name.substring(0, 2).toUpperCase()
}

function editMember(member: TeamMember) {
  editingMember.value = member
  memberForm.firstName = member.firstName || ''
  memberForm.lastName = member.lastName || ''
  memberForm.email = member.email
  memberForm.password = ''
  memberForm.role = member.role
  showAddModal.value = true
}

function closeModal() {
  showAddModal.value = false
  editingMember.value = null
  memberForm.firstName = ''
  memberForm.lastName = ''
  memberForm.email = ''
  memberForm.password = ''
  memberForm.role = 'AGENT'
}

async function saveMember() {
  isSaving.value = true
  try {
    if (editingMember.value) {
      await api.updateTeamMember(editingMember.value.id, {
        firstName: memberForm.firstName,
        lastName: memberForm.lastName,
        role: memberForm.role
      })
    } else {
      await api.addTeamMember({
        firstName: memberForm.firstName,
        lastName: memberForm.lastName,
        email: memberForm.email,
        password: memberForm.password,
        role: memberForm.role
      })
    }
    await loadTeam()
    closeModal()
  } catch (error: any) {
    alert(error.response?.data?.message || 'Błąd podczas zapisywania')
  } finally {
    isSaving.value = false
  }
}

async function removeMember(memberId: number) {
  if (!confirm('Czy na pewno chcesz usunąć tego członka zespołu?')) return

  try {
    await api.removeTeamMember(memberId)
    await loadTeam()
  } catch (error: any) {
    alert(error.response?.data?.message || 'Błąd podczas usuwania')
  }
}


let refreshInterval: number | null = null

onMounted(() => {
  loadTeam()
  refreshInterval = window.setInterval(loadTeam, 10000)
})

onUnmounted(() => {
  if (refreshInterval) {
    clearInterval(refreshInterval)
  }
})
</script>

<style scoped>
.team-view {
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

.team-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(400px, 1fr));
  gap: 20px;
}

.team-card {
  background: var(--card-bg, white);
  border: 1px solid var(--border-color, #e5e7eb);
  border-radius: 12px;
  padding: 24px;
  display: flex;
  align-items: flex-start;
  gap: 16px;
  position: relative;
  transition: all 0.2s;
}

.team-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.member-avatar {
  width: 56px;
  height: 56px;
  background: var(--border-color, #e5e7eb);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  font-size: 18px;
  color: var(--text-secondary, #6b7280);
  flex-shrink: 0;
  position: relative;
}

.member-avatar.online::after {
  content: '';
  position: absolute;
  bottom: 2px;
  right: 2px;
  width: 14px;
  height: 14px;
  background: #22c55e;
  border: 2px solid var(--card-bg, white);
  border-radius: 50%;
}

.member-info {
  flex: 1;
}

.member-info h3 {
  margin: 0 0 4px;
  font-size: 16px;
  color: var(--text-primary, #1f2937);
}

.member-email {
  display: block;
  font-size: 13px;
  color: var(--text-secondary, #6b7280);
  margin-bottom: 12px;
}

.member-meta {
  display: flex;
  gap: 8px;
}

.role-badge, .status-badge {
  font-size: 11px;
  padding: 3px 8px;
  border-radius: 12px;
  font-weight: 500;
}

.role-badge.admin {
  background: #ede9fe;
  color: #7c3aed;
}

.role-badge.agent {
  background: #e0f2fe;
  color: #0284c7;
}

.status-badge.online {
  background: #d1fae5;
  color: #065f46;
}

.status-badge.offline {
  background: var(--bg-color, #f3f4f6);
  color: var(--text-secondary, #6b7280);
}

.member-stats {
  display: flex;
  flex-direction: column;
  gap: 8px;
  text-align: right;
}

.stat {
  display: flex;
  flex-direction: column;
}

.stat-value {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary, #1f2937);
}

.stat-label {
  font-size: 11px;
  color: var(--text-secondary, #9ca3af);
}

.member-actions {
  position: absolute;
  top: 12px;
  right: 12px;
  display: flex;
  gap: 4px;
}

.btn-icon {
  width: 32px;
  height: 32px;
  border: none;
  background: transparent;
  cursor: pointer;
  border-radius: 6px;
  font-size: 14px;
  transition: background 0.2s;
}

.btn-icon:hover {
  background: var(--bg-color, #f3f4f6);
}

.btn-icon.danger:hover {
  background: rgba(239, 68, 68, 0.1);
}

/* Modal */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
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
  max-width: 480px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
}

.modal h2 {
  margin: 0 0 24px;
  color: var(--text-primary, #1f2937);
}

.form-row {
  display: flex;
  gap: 16px;
}

.form-row .form-group {
  flex: 1;
}

.form-group {
  margin-bottom: 20px;
}

.form-group label {
  display: block;
  margin-bottom: 8px;
  font-size: 14px;
  font-weight: 500;
  color: var(--text-primary, #374151);
}

.form-group input,
.form-group select {
  width: 100%;
  padding: 12px 16px;
  border: 1px solid var(--border-color, #d1d5db);
  border-radius: 8px;
  font-size: 14px;
  font-family: inherit;
  background: var(--input-bg, white);
  color: var(--text-primary, #1f2937);
}

.form-group input:focus,
.form-group select:focus {
  outline: none;
  border-color: var(--primary-color, #4F46E5);
}

.form-group input:disabled {
  background: var(--bg-color, #f3f4f6);
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 24px;
}

/* ============ ANIMACJE ============ */

/* Header wejście */
.page-header {
  animation: slideDown 0.4s ease;
}

@keyframes slideDown {
  from {
    opacity: 0;
    transform: translateY(-20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Team cards - staggered animation */
.team-card {
  animation: cardSlideIn 0.4s ease forwards;
  opacity: 0;
}

.team-card:nth-child(1) { animation-delay: 0.1s; }
.team-card:nth-child(2) { animation-delay: 0.15s; }
.team-card:nth-child(3) { animation-delay: 0.2s; }
.team-card:nth-child(4) { animation-delay: 0.25s; }
.team-card:nth-child(5) { animation-delay: 0.3s; }
.team-card:nth-child(6) { animation-delay: 0.35s; }

@keyframes cardSlideIn {
  from {
    opacity: 0;
    transform: translateY(30px) scale(0.95);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

/* Card hover effects */
.team-card {
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}

.team-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 12px 30px rgba(0, 0, 0, 0.15);
}

/* Avatar pulse for online */
.member-avatar.online {
  animation: avatarPulse 2s ease-in-out infinite;
}

@keyframes avatarPulse {
  0%, 100% { box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.3); }
  50% { box-shadow: 0 0 0 6px rgba(16, 185, 129, 0.1); }
}

/* Avatar hover */
.member-avatar {
  transition: transform 0.2s ease;
}

.team-card:hover .member-avatar {
  transform: scale(1.1);
}

/* Button icons hover */
.btn-icon {
  transition: all 0.2s ease;
}

.btn-icon:hover {
  transform: scale(1.2);
}

.btn-icon.danger:hover {
  animation: shake 0.3s ease;
}

@keyframes shake {
  0%, 100% { transform: translateX(0) scale(1.2); }
  25% { transform: translateX(-3px) scale(1.2); }
  75% { transform: translateX(3px) scale(1.2); }
}

/* Modal animations */
.modal-overlay {
  animation: fadeIn 0.2s ease;
}

.modal {
  animation: modalSlideIn 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
}

@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

@keyframes modalSlideIn {
  from {
    opacity: 0;
    transform: scale(0.9) translateY(-20px);
  }
  to {
    opacity: 1;
    transform: scale(1) translateY(0);
  }
}

/* Status badge animations */
.status-badge.online {
  animation: statusPulse 2s ease-in-out infinite;
}

@keyframes statusPulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.7; }
}

/* Empty state animation */
.empty-state {
  animation: fadeInUp 0.5s ease;
}

.empty-state svg {
  animation: float 3s ease-in-out infinite;
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
}

/* Form input focus animation */
.form-group input:focus,
.form-group select:focus {
  animation: inputFocus 0.2s ease;
}

@keyframes inputFocus {
  from { box-shadow: 0 0 0 0 rgba(79, 70, 229, 0); }
  to { box-shadow: 0 0 0 3px rgba(79, 70, 229, 0.1); }
}
</style>

