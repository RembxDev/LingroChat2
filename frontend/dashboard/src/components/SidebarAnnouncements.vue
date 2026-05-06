<template>
  <div class="sidebar-announcements">
    <div class="section-header">
      <h3>
        <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M22 17H2a3 3 0 0 0 3-3V9a7 7 0 0 1 14 0v5a3 3 0 0 0 3 3zm-8.27 4a2 2 0 0 1-3.46 0"/>
        </svg>
        Ogłoszenia
        <span v-if="announcements.length > 0" class="badge">{{ announcements.length }}</span>
      </h3>
      <button v-if="isAdmin" class="add-btn" @click="showAddModal = true" title="Dodaj ogłoszenie">
        <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <line x1="12" y1="5" x2="12" y2="19"/>
          <line x1="5" y1="12" x2="19" y2="12"/>
        </svg>
      </button>
    </div>

    <div class="announcements-list" v-if="announcements.length > 0">
      <div
        v-for="announcement in displayedAnnouncements"
        :key="announcement.id"
        class="announcement-item"
        :class="getPriorityClass(announcement.priority)"
        @click="openAnnouncement(announcement)"
      >
        <div class="announcement-header">
          <span class="priority-icon" :title="getPriorityLabel(announcement.priority)">
            <svg v-if="announcement.priority === 'URGENT'" xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="currentColor">
              <path d="M12 2L1 21h22L12 2zm0 3.99L19.53 19H4.47L12 5.99zM11 10v4h2v-4h-2zm0 6v2h2v-2h-2z"/>
            </svg>
            <svg v-else-if="announcement.priority === 'HIGH'" xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="currentColor">
              <path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-2h2v2zm0-4h-2V7h2v6z"/>
            </svg>
            <svg v-else xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="currentColor">
              <path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-6h2v6zm0-8h-2V7h2v2z"/>
            </svg>
          </span>
          <span class="announcement-title">{{ announcement.title }}</span>
        </div>
        <p class="announcement-preview">{{ truncate(announcement.content, 60) }}</p>
        <span class="announcement-meta">
          {{ announcement.authorName }} • {{ formatDate(announcement.createdAt) }}
        </span>
      </div>
    </div>

    <div class="empty-state" v-else>
      <p>Brak ogłoszeń</p>
    </div>

    <button v-if="announcements.length > 2" class="show-all-btn" @click="showAllModal = true">
      Zobacz wszystkie ({{ announcements.length }})
    </button>

    <!-- Modal szczegółów ogłoszenia -->
    <div class="modal-overlay" v-if="selectedAnnouncement" @click.self="selectedAnnouncement = null">
      <div class="modal-content">
        <div class="modal-header" :class="getPriorityClass(selectedAnnouncement.priority)">
          <h3>{{ selectedAnnouncement.title }}</h3>
          <button class="close-btn" @click="selectedAnnouncement = null">×</button>
        </div>

        <div class="modal-body">
          <div class="announcement-meta-full">
            <span class="author">
              <svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/>
                <circle cx="12" cy="7" r="4"/>
              </svg>
              {{ selectedAnnouncement.authorName }}
            </span>
            <span class="date">
              <svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <rect x="3" y="4" width="18" height="18" rx="2" ry="2"/>
                <line x1="16" y1="2" x2="16" y2="6"/>
                <line x1="8" y1="2" x2="8" y2="6"/>
                <line x1="3" y1="10" x2="21" y2="10"/>
              </svg>
              {{ formatDateFull(selectedAnnouncement.createdAt) }}
            </span>
            <span v-if="selectedAnnouncement.expiresAt" class="expires">
              Wygasa: {{ formatDateFull(selectedAnnouncement.expiresAt) }}
            </span>
          </div>

          <div class="announcement-content">
            {{ selectedAnnouncement.content }}
          </div>
        </div>

        <div class="modal-footer" v-if="isAdmin">
          <button class="delete-btn" @click="deleteAnnouncement(selectedAnnouncement.id)">
            Usuń
          </button>
          <div class="spacer"></div>
          <button class="edit-btn" @click="editAnnouncement(selectedAnnouncement)">
            Edytuj
          </button>
        </div>
      </div>
    </div>

    <!-- Modal wszystkich ogłoszeń -->
    <div class="modal-overlay" v-if="showAllModal" @click.self="showAllModal = false">
      <div class="modal-content modal-large">
        <div class="modal-header">
          <h3>Wszystkie ogłoszenia</h3>
          <button class="close-btn" @click="showAllModal = false">×</button>
        </div>

        <div class="modal-body">
          <div
            v-for="announcement in announcements"
            :key="announcement.id"
            class="announcement-full"
            :class="getPriorityClass(announcement.priority)"
            @click="openAnnouncement(announcement); showAllModal = false"
          >
            <div class="announcement-full-header">
              <h4>{{ announcement.title }}</h4>
              <span class="priority-badge">{{ getPriorityLabel(announcement.priority) }}</span>
            </div>
            <p>{{ truncate(announcement.content, 150) }}</p>
            <span class="meta">{{ announcement.authorName }} • {{ formatDateFull(announcement.createdAt) }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- Modal dodawania/edycji -->
    <div class="modal-overlay" v-if="showAddModal || editingAnnouncement" @click.self="closeEditModal">
      <div class="modal-content">
        <div class="modal-header">
          <h3>{{ editingAnnouncement ? 'Edytuj ogłoszenie' : 'Nowe ogłoszenie' }}</h3>
          <button class="close-btn" @click="closeEditModal">×</button>
        </div>

        <div class="modal-body">
          <div class="form-group">
            <label>Tytuł *</label>
            <input
              type="text"
              v-model="form.title"
              placeholder="Tytuł ogłoszenia..."
              maxlength="200"
            />
          </div>

          <div class="form-group">
            <label>Treść *</label>
            <textarea
              v-model="form.content"
              placeholder="Treść ogłoszenia..."
              rows="5"
              maxlength="5000"
            ></textarea>
          </div>

          <div class="form-group">
            <label>Priorytet</label>
            <select v-model="form.priority">
              <option value="LOW">Niski - Informacja</option>
              <option value="NORMAL">Normalny</option>
              <option value="HIGH">Wysoki - Ważne</option>
              <option value="URGENT">Pilny - Natychmiast</option>
            </select>
          </div>

          <div class="form-group">
            <label>Data wygaśnięcia (opcjonalne)</label>
            <input type="datetime-local" v-model="form.expiresAt" />
          </div>
        </div>

        <div class="modal-footer">
          <button class="cancel-btn" @click="closeEditModal">Anuluj</button>
          <button
            class="save-btn"
            @click="saveAnnouncement"
            :disabled="!form.title.trim() || !form.content.trim()"
          >
            {{ editingAnnouncement ? 'Zapisz' : 'Opublikuj' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { api } from '../services/api'
import type { Announcement, AnnouncementPriority } from '../types'
import { useAuthStore } from '../stores/auth'

const authStore = useAuthStore()
const isAdmin = computed(() => authStore.user?.role === 'ADMIN')

const announcements = ref<Announcement[]>([])
const selectedAnnouncement = ref<Announcement | null>(null)
const showAllModal = ref(false)
const showAddModal = ref(false)
const editingAnnouncement = ref<Announcement | null>(null)

const form = ref({
  title: '',
  content: '',
  priority: 'NORMAL' as AnnouncementPriority,
  expiresAt: ''
})

const displayedAnnouncements = computed(() => announcements.value.slice(0, 2))

async function loadAnnouncements() {
  try {
    announcements.value = await api.getActiveAnnouncements()
  } catch (error) {
    console.error('Błąd ładowania ogłoszeń:', error)
  }
}

function openAnnouncement(announcement: Announcement) {
  selectedAnnouncement.value = announcement
}

function editAnnouncement(announcement: Announcement) {
  selectedAnnouncement.value = null
  editingAnnouncement.value = announcement
  form.value = {
    title: announcement.title,
    content: announcement.content,
    priority: announcement.priority,
    expiresAt: announcement.expiresAt ? announcement.expiresAt.slice(0, 16) : ''
  }
}

function closeEditModal() {
  showAddModal.value = false
  editingAnnouncement.value = null
  form.value = { title: '', content: '', priority: 'NORMAL', expiresAt: '' }
}

async function saveAnnouncement() {
  if (!form.value.title.trim() || !form.value.content.trim()) return

  try {
    const data = {
      title: form.value.title,
      content: form.value.content,
      priority: form.value.priority,
      expiresAt: form.value.expiresAt || undefined
    }

    if (editingAnnouncement.value) {
      await api.updateAnnouncement(editingAnnouncement.value.id, data)
    } else {
      await api.createAnnouncement(data)
    }
    await loadAnnouncements()
    closeEditModal()
  } catch (error) {
    console.error('Błąd zapisywania ogłoszenia:', error)
  }
}

async function deleteAnnouncement(id: number) {
  if (confirm('Czy na pewno chcesz usunąć to ogłoszenie?')) {
    try {
      await api.deleteAnnouncement(id)
      await loadAnnouncements()
      selectedAnnouncement.value = null
    } catch (error) {
      console.error('Błąd usuwania ogłoszenia:', error)
    }
  }
}

function getPriorityClass(priority: AnnouncementPriority): string {
  return `priority-${priority.toLowerCase()}`
}

function getPriorityLabel(priority: AnnouncementPriority): string {
  const labels = {
    LOW: 'Informacja',
    NORMAL: 'Ogłoszenie',
    HIGH: 'Ważne',
    URGENT: 'Pilne'
  }
  return labels[priority] || priority
}

function truncate(text: string, length: number): string {
  if (text.length <= length) return text
  return text.substring(0, length) + '...'
}

function formatDate(dateStr: string): string {
  const date = new Date(dateStr)
  return date.toLocaleDateString('pl-PL', { day: 'numeric', month: 'short' })
}

function formatDateFull(dateStr: string): string {
  const date = new Date(dateStr)
  return date.toLocaleDateString('pl-PL', {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

onMounted(() => {
  loadAnnouncements()
})
</script>

<style scoped>
.sidebar-announcements {
  padding: 0 12px;
  margin-bottom: 16px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.section-header h3 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary, #9ca3af);
  text-transform: uppercase;
  letter-spacing: 0.5px;
  margin: 0;
}

.badge {
  background: var(--primary, #4f46e5);
  color: white;
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 10px;
  font-weight: 600;
}

.add-btn {
  background: transparent;
  border: none;
  color: var(--text-secondary, #9ca3af);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: all 0.2s;
}

.add-btn:hover {
  background: var(--bg-tertiary, rgba(255,255,255,0.1));
  color: var(--primary, #4f46e5);
}

.announcements-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.announcement-item {
  padding: 10px 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  border-left: 3px solid;
}

.announcement-item:hover {
  transform: translateX(2px);
}

.priority-low {
  background: rgba(59, 130, 246, 0.08);
  border-left-color: #3b82f6;
}

.priority-normal {
  background: rgba(99, 102, 241, 0.08);
  border-left-color: #6366f1;
}

.priority-high {
  background: rgba(245, 158, 11, 0.1);
  border-left-color: #f59e0b;
}

.priority-urgent {
  background: rgba(239, 68, 68, 0.12);
  border-left-color: #ef4444;
  animation: pulse-urgent 2s infinite;
}

@keyframes pulse-urgent {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.85; }
}

.announcement-header {
  display: flex;
  align-items: center;
  gap: 8px;
}

.priority-icon {
  display: flex;
  align-items: center;
}

.priority-low .priority-icon { color: #3b82f6; }
.priority-normal .priority-icon { color: #6366f1; }
.priority-high .priority-icon { color: #f59e0b; }
.priority-urgent .priority-icon { color: #ef4444; }

.announcement-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary, #f3f4f6);
}

.announcement-preview {
  font-size: 12px;
  color: var(--text-secondary, #9ca3af);
  margin: 6px 0 4px 0;
  line-height: 1.4;
}

.announcement-meta {
  font-size: 10px;
  color: var(--text-tertiary, #6b7280);
}

.empty-state {
  text-align: center;
  padding: 16px;
  color: var(--text-secondary, #9ca3af);
  font-size: 12px;
}

.show-all-btn {
  width: 100%;
  background: transparent;
  border: 1px dashed var(--border, rgba(255,255,255,0.1));
  color: var(--text-secondary, #9ca3af);
  padding: 8px;
  border-radius: 6px;
  font-size: 12px;
  cursor: pointer;
  margin-top: 8px;
  transition: all 0.2s;
}

.show-all-btn:hover {
  border-color: var(--primary, #4f46e5);
  color: var(--primary, #4f46e5);
}

/* Modal styles */
.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  backdrop-filter: blur(4px);
}

.modal-content {
  background: var(--bg-secondary, #1f2937);
  border-radius: 12px;
  width: 90%;
  max-width: 500px;
  max-height: 85vh;
  overflow: hidden;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.4);
  animation: slideIn 0.2s ease;
}

.modal-large {
  max-width: 700px;
}

@keyframes slideIn {
  from { opacity: 0; transform: scale(0.95); }
  to { opacity: 1; transform: scale(1); }
}

.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid var(--border, rgba(255,255,255,0.1));
}

.modal-header.priority-urgent {
  background: rgba(239, 68, 68, 0.1);
  border-bottom-color: rgba(239, 68, 68, 0.3);
}

.modal-header.priority-high {
  background: rgba(245, 158, 11, 0.1);
  border-bottom-color: rgba(245, 158, 11, 0.3);
}

.modal-header h3 {
  margin: 0;
  font-size: 18px;
  color: var(--text-primary, #f3f4f6);
}

.close-btn {
  background: transparent;
  border: none;
  color: var(--text-secondary, #9ca3af);
  font-size: 24px;
  cursor: pointer;
  line-height: 1;
}

.modal-body {
  padding: 20px;
  overflow-y: auto;
  max-height: 60vh;
}

.announcement-meta-full {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-bottom: 16px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--border, rgba(255,255,255,0.1));
}

.announcement-meta-full span {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: var(--text-secondary, #9ca3af);
}

.announcement-content {
  font-size: 14px;
  line-height: 1.7;
  color: var(--text-primary, #f3f4f6);
  white-space: pre-wrap;
}

.modal-footer {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 20px;
  border-top: 1px solid var(--border, rgba(255,255,255,0.1));
}

.spacer { flex: 1; }

.form-group {
  margin-bottom: 16px;
}

.form-group label {
  display: block;
  font-size: 13px;
  font-weight: 500;
  color: var(--text-secondary, #9ca3af);
  margin-bottom: 6px;
}

.form-group input,
.form-group textarea,
.form-group select {
  width: 100%;
  padding: 10px 12px;
  background: var(--bg-tertiary, rgba(255,255,255,0.05));
  border: 1px solid var(--border, rgba(255,255,255,0.1));
  border-radius: 8px;
  color: var(--text-primary, #f3f4f6);
  font-size: 14px;
  transition: border-color 0.2s;
}

.form-group input:focus,
.form-group textarea:focus,
.form-group select:focus {
  outline: none;
  border-color: var(--primary, #4f46e5);
}

.form-group textarea {
  resize: vertical;
  min-height: 100px;
}

.cancel-btn, .edit-btn {
  background: transparent;
  border: 1px solid var(--border, rgba(255,255,255,0.1));
  color: var(--text-secondary, #9ca3af);
  padding: 8px 16px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;
}

.cancel-btn:hover, .edit-btn:hover {
  border-color: var(--text-secondary);
}

.save-btn {
  background: var(--primary, #4f46e5);
  border: none;
  color: white;
  padding: 8px 20px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: background 0.2s;
}

.save-btn:hover:not(:disabled) {
  background: var(--primary-hover, #4338ca);
}

.save-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.delete-btn {
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid #ef4444;
  color: #ef4444;
  padding: 8px 16px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;
}

.delete-btn:hover {
  background: #ef4444;
  color: white;
}

/* All announcements */
.announcement-full {
  padding: 16px;
  border-radius: 8px;
  margin-bottom: 12px;
  border-left: 4px solid;
  cursor: pointer;
  transition: transform 0.2s;
}

.announcement-full:hover {
  transform: translateX(4px);
}

.announcement-full-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 8px;
}

.announcement-full h4 {
  margin: 0;
  font-size: 15px;
  color: var(--text-primary, #f3f4f6);
}

.priority-badge {
  font-size: 10px;
  padding: 3px 8px;
  border-radius: 4px;
  font-weight: 600;
  text-transform: uppercase;
}

.priority-low .priority-badge { background: rgba(59, 130, 246, 0.2); color: #3b82f6; }
.priority-normal .priority-badge { background: rgba(99, 102, 241, 0.2); color: #6366f1; }
.priority-high .priority-badge { background: rgba(245, 158, 11, 0.2); color: #f59e0b; }
.priority-urgent .priority-badge { background: rgba(239, 68, 68, 0.2); color: #ef4444; }

.announcement-full p {
  font-size: 13px;
  color: var(--text-secondary, #9ca3af);
  margin: 0 0 8px 0;
  line-height: 1.5;
}

.announcement-full .meta {
  font-size: 11px;
  color: var(--text-tertiary, #6b7280);
}
</style>
