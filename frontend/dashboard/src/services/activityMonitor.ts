import { ref } from 'vue'
import { useAuthStore } from '../stores/auth'
import { api } from './api'

const INACTIVITY_WARNING_TIME = 25 * 60 * 1000   // 25 minut - pokaż ostrzeżenie
const INACTIVITY_LOGOUT_TIME = 30 * 60 * 1000    // 30 minut - wyloguj
const ACTIVITY_CHECK_INTERVAL = 60 * 1000        // Sprawdzaj co 1 minutę
const WARNING_COUNTDOWN_SECONDS = 5 * 60         // 5 minut na reakcję

const showInactivityWarning = ref(false)
const secondsUntilLogout = ref(WARNING_COUNTDOWN_SECONDS)
const isMonitoring = ref(false)

let lastActivityTime = Date.now()
let checkInterval: number | null = null
let countdownInterval: number | null = null

const ACTIVITY_EVENTS = [
  'mousedown',
  'mousemove',
  'keydown',
  'scroll',
  'touchstart',
  'click',
  'focus'
]

function resetActivityTimer() {
  if (!showInactivityWarning.value) {
    lastActivityTime = Date.now()
  }
}

async function refreshActivity() {
  try {
    await api.refreshAgentHeartbeat()
  } catch (error) {
    console.warn('[ActivityMonitor] Failed to refresh activity:', error)
  }
}

function checkInactivity() {
  const now = Date.now()
  const inactiveTime = now - lastActivityTime

  if (inactiveTime >= INACTIVITY_LOGOUT_TIME) {
    performLogout()
  } else if (inactiveTime >= INACTIVITY_WARNING_TIME && !showInactivityWarning.value) {
    showWarning()
  }
}

function showWarning() {
  showInactivityWarning.value = true
  secondsUntilLogout.value = WARNING_COUNTDOWN_SECONDS
  startCountdown()
}

function startCountdown() {
  if (countdownInterval) return

  countdownInterval = window.setInterval(() => {
    secondsUntilLogout.value--

    if (secondsUntilLogout.value <= 0) {
      performLogout()
    }
  }, 1000)
}

function stopCountdown() {
  if (countdownInterval) {
    clearInterval(countdownInterval)
    countdownInterval = null
  }
  secondsUntilLogout.value = WARNING_COUNTDOWN_SECONDS
}

async function performLogout() {
  stopMonitoring()

  const authStore = useAuthStore()
  await authStore.logout()

  window.location.href = '/login?reason=inactivity'
}

function startMonitoring() {
  if (isMonitoring.value) return

  isMonitoring.value = true
  lastActivityTime = Date.now()

  ACTIVITY_EVENTS.forEach(event => {
    document.addEventListener(event, resetActivityTimer, { passive: true })
  })

  checkInterval = window.setInterval(checkInactivity, ACTIVITY_CHECK_INTERVAL)
}

function stopMonitoring() {
  if (!isMonitoring.value) return

  isMonitoring.value = false

  ACTIVITY_EVENTS.forEach(event => {
    document.removeEventListener(event, resetActivityTimer)
  })

  if (checkInterval) {
    clearInterval(checkInterval)
    checkInterval = null
  }
  stopCountdown()
  showInactivityWarning.value = false
}

function confirmActivity() {
  showInactivityWarning.value = false
  stopCountdown()
  lastActivityTime = Date.now()
  refreshActivity()
}

function formatTime(seconds: number): string {
  const mins = Math.floor(seconds / 60)
  const secs = seconds % 60
  return `${mins}:${secs.toString().padStart(2, '0')}`
}

export const activityMonitor = {
  showInactivityWarning,
  secondsUntilLogout,
  isMonitoring,
  startMonitoring,
  stopMonitoring,
  confirmActivity,
  formatTime,
  resetActivityTimer
}
