<template>
  <div class="sidebar-notes">
    <div class="section-header">
      <h3>
        <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M14.5 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7.5L14.5 2z"/>
          <polyline points="14,2 14,8 20,8"/>
          <line x1="16" y1="13" x2="8" y2="13"/>
          <line x1="16" y1="17" x2="8" y2="17"/>
          <line x1="10" y1="9" x2="8" y2="9"/>
        </svg>
        Notatki
      </h3>
      <button class="add-btn" @click="showAddModal = true" title="Dodaj notatkę">
        <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <line x1="12" y1="5" x2="12" y2="19"/>
          <line x1="5" y1="12" x2="19" y2="12"/>
        </svg>
      </button>
    </div>

    <div class="notes-list" v-if="notes.length > 0">
      <div
        v-for="note in displayedNotes"
        :key="note.id"
        class="note-item"
        :class="[`note-${note.color}`, { 'pinned': note.pinned }]"
        @click="openNote(note)"
      >
        <div class="note-header">
          <span class="note-title">{{ note.title }}</span>
          <svg v-if="note.pinned" class="pin-icon" xmlns="http://www.w3.org/2000/svg" width="12" height="12" viewBox="0 0 24 24" fill="currentColor">
            <path d="M16,12V4H17V2H7V4H8V12L6,14V16H11.2V22H12.8V16H18V14L16,12Z"/>
          </svg>
        </div>
        <p class="note-preview" v-if="note.content">{{ truncate(note.content, 50) }}</p>
      </div>
    </div>

    <div class="empty-state" v-else>
      <p>Brak notatek</p>
      <button class="empty-add-btn" @click="showAddModal = true">Utwórz pierwszą</button>
    </div>

    <button v-if="notes.length > 3" class="show-all-btn" @click="showAllNotes = true">
      Zobacz wszystkie ({{ notes.length }})
    </button>

    <!-- Modal dodawania/edycji notatki -->
    <div class="modal-overlay" v-if="showAddModal || editingNote" @click.self="closeModal">
      <div class="modal-content">
        <div class="modal-header">
          <h3>{{ editingNote ? 'Edytuj notatkę' : 'Nowa notatka' }}</h3>
          <button class="close-btn" @click="closeModal">×</button>
        </div>

        <div class="modal-body">
          <div class="form-group">
            <label>Tytuł</label>
            <input
              type="text"
              v-model="noteForm.title"
              placeholder="Tytuł notatki..."
              maxlength="200"
            />
          </div>

          <div class="form-group">
            <label>Treść</label>
            <textarea
              v-model="noteForm.content"
              placeholder="Treść notatki..."
              rows="5"
              maxlength="5000"
            ></textarea>
          </div>

          <div class="form-group">
            <label>Kolor</label>
            <div class="color-picker">
              <button
                v-for="color in colors"
                :key="color"
                class="color-option"
                :class="[`color-${color}`, { active: noteForm.color === color }]"
                @click="noteForm.color = color"
              ></button>
            </div>
          </div>
        </div>

        <div class="modal-footer">
          <button v-if="editingNote" class="delete-btn" @click="deleteCurrentNote">
            Usuń
          </button>
          <div class="spacer"></div>
          <button class="cancel-btn" @click="closeModal">Anuluj</button>
          <button class="save-btn" @click="saveNote" :disabled="!noteForm.title.trim()">
            {{ editingNote ? 'Zapisz' : 'Utwórz' }}
          </button>
        </div>
      </div>
    </div>

    <!-- Modal wszystkich notatek -->
    <div class="modal-overlay" v-if="showAllNotes" @click.self="showAllNotes = false">
      <div class="modal-content modal-large">
        <div class="modal-header">
          <h3>Wszystkie notatki ({{ notes.length }})</h3>
          <button class="close-btn" @click="showAllNotes = false">×</button>
        </div>

        <div class="modal-body notes-grid">
          <div
            v-for="note in notes"
            :key="note.id"
            class="note-card"
            :class="[`note-${note.color}`, { 'pinned': note.pinned }]"
          >
            <div class="note-card-header">
              <span class="note-title">{{ note.title }}</span>
              <div class="note-actions">
                <button @click="togglePin(note)" :title="note.pinned ? 'Odepnij' : 'Przypnij'">
                  <svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" :fill="note.pinned ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="2">
                    <path d="M16,12V4H17V2H7V4H8V12L6,14V16H11.2V22H12.8V16H18V14L16,12Z"/>
                  </svg>
                </button>
                <button @click="openNote(note)" title="Edytuj">
                  <svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/>
                    <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
                  </svg>
                </button>
              </div>
            </div>
            <p class="note-content">{{ note.content || 'Brak treści' }}</p>
            <span class="note-date">{{ formatDate(note.updatedAt) }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { api } from '../services/api'
import type { Note } from '../types'

const notes = ref<Note[]>([])
const showAddModal = ref(false)
const showAllNotes = ref(false)
const editingNote = ref<Note | null>(null)
const isLoading = ref(false)

const colors = ['blue', 'green', 'yellow', 'red', 'purple']

const noteForm = ref({
  title: '',
  content: '',
  color: 'blue'
})

const displayedNotes = computed(() => notes.value.slice(0, 3))

async function loadNotes() {
  try {
    notes.value = await api.getNotes()
  } catch (error) {
    console.error('Błąd ładowania notatek:', error)
  }
}

function openNote(note: Note) {
  editingNote.value = note
  noteForm.value = {
    title: note.title,
    content: note.content || '',
    color: note.color
  }
}

function closeModal() {
  showAddModal.value = false
  editingNote.value = null
  noteForm.value = { title: '', content: '', color: 'blue' }
}

async function saveNote() {
  if (!noteForm.value.title.trim()) return

  isLoading.value = true
  try {
    if (editingNote.value) {
      await api.updateNote(editingNote.value.id, noteForm.value)
    } else {
      await api.createNote(noteForm.value)
    }
    await loadNotes()
    closeModal()
  } catch (error) {
    console.error('Błąd zapisywania notatki:', error)
  } finally {
    isLoading.value = false
  }
}

async function deleteCurrentNote() {
  if (!editingNote.value) return

  if (confirm('Czy na pewno chcesz usunąć tę notatkę?')) {
    try {
      await api.deleteNote(editingNote.value.id)
      await loadNotes()
      closeModal()
    } catch (error) {
      console.error('Błąd usuwania notatki:', error)
    }
  }
}

async function togglePin(note: Note) {
  try {
    await api.toggleNotePin(note.id)
    await loadNotes()
  } catch (error) {
    console.error('Błąd przypinania notatki:', error)
  }
}

function truncate(text: string, length: number): string {
  if (text.length <= length) return text
  return text.substring(0, length) + '...'
}

function formatDate(dateStr: string): string {
  const date = new Date(dateStr)
  return date.toLocaleDateString('pl-PL', { day: 'numeric', month: 'short' })
}

onMounted(() => {
  loadNotes()
})
</script>

<style scoped>
.sidebar-notes {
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

.notes-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.note-item {
  padding: 8px 10px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
  border-left: 3px solid transparent;
}

.note-item:hover {
  transform: translateX(2px);
}

.note-blue { background: rgba(59, 130, 246, 0.1); border-left-color: #3b82f6; }
.note-green { background: rgba(16, 185, 129, 0.1); border-left-color: #10b981; }
.note-yellow { background: rgba(245, 158, 11, 0.1); border-left-color: #f59e0b; }
.note-red { background: rgba(239, 68, 68, 0.1); border-left-color: #ef4444; }
.note-purple { background: rgba(139, 92, 246, 0.1); border-left-color: #8b5cf6; }

.note-item.pinned {
  border-left-width: 4px;
}

.note-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.note-title {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary, #f3f4f6);
}

.pin-icon {
  color: var(--text-secondary, #9ca3af);
}

.note-preview {
  font-size: 11px;
  color: var(--text-secondary, #9ca3af);
  margin: 4px 0 0 0;
  line-height: 1.3;
}

.empty-state {
  text-align: center;
  padding: 12px;
  color: var(--text-secondary, #9ca3af);
}

.empty-state p {
  font-size: 12px;
  margin: 0 0 8px 0;
}

.empty-add-btn {
  background: var(--primary, #4f46e5);
  color: white;
  border: none;
  padding: 6px 12px;
  border-radius: 6px;
  font-size: 12px;
  cursor: pointer;
  transition: background 0.2s;
}

.empty-add-btn:hover {
  background: var(--primary-hover, #4338ca);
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

/* Modal */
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
  max-width: 400px;
  max-height: 80vh;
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

.modal-header h3 {
  margin: 0;
  font-size: 16px;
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
  max-height: 50vh;
}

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
.form-group textarea {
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
.form-group textarea:focus {
  outline: none;
  border-color: var(--primary, #4f46e5);
}

.form-group textarea {
  resize: vertical;
  min-height: 100px;
}

.color-picker {
  display: flex;
  gap: 8px;
}

.color-option {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: 2px solid transparent;
  cursor: pointer;
  transition: all 0.2s;
}

.color-option.active {
  transform: scale(1.15);
  box-shadow: 0 0 0 2px var(--bg-secondary, #1f2937), 0 0 0 4px currentColor;
}

.color-blue { background: #3b82f6; }
.color-green { background: #10b981; }
.color-yellow { background: #f59e0b; }
.color-red { background: #ef4444; }
.color-purple { background: #8b5cf6; }

.modal-footer {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 20px;
  border-top: 1px solid var(--border, rgba(255,255,255,0.1));
}

.spacer {
  flex: 1;
}

.cancel-btn {
  background: transparent;
  border: 1px solid var(--border, rgba(255,255,255,0.1));
  color: var(--text-secondary, #9ca3af);
  padding: 8px 16px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;
}

.cancel-btn:hover {
  border-color: var(--text-secondary, #9ca3af);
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

/* Notes grid */
.notes-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 12px;
}

.note-card {
  padding: 12px;
  border-radius: 8px;
  border-left: 4px solid;
}

.note-card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 8px;
}

.note-card .note-title {
  font-weight: 600;
  flex: 1;
}

.note-actions {
  display: flex;
  gap: 4px;
}

.note-actions button {
  background: transparent;
  border: none;
  color: var(--text-secondary, #9ca3af);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: all 0.2s;
}

.note-actions button:hover {
  background: rgba(255, 255, 255, 0.1);
  color: var(--text-primary, #f3f4f6);
}

.note-content {
  font-size: 12px;
  color: var(--text-secondary, #9ca3af);
  line-height: 1.4;
  margin: 0 0 8px 0;
  max-height: 60px;
  overflow: hidden;
}

.note-date {
  font-size: 10px;
  color: var(--text-tertiary, #6b7280);
}
</style>
