import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useSettingsStore = defineStore('settings', () => {
  // Theme
  const isDarkMode = ref(false)
  const isAutoTheme = ref(false)

  // Notifications
  const soundEnabled = ref(true)
  const pushEnabled = ref(false)

  // Appearance
  const compactView = ref(false)
  const showAvatars = ref(true)

  // Audio for notifications
  let notificationSound: HTMLAudioElement | null = null

  function init() {
    loadPreferences()
    initNotificationSound()
  }

  function loadPreferences() {
    // Theme
    const savedTheme = localStorage.getItem('lingro_theme')
    if (savedTheme === 'auto') {
      isAutoTheme.value = true
      checkAutoTheme()
    } else if (savedTheme === 'dark') {
      isDarkMode.value = true
      applyTheme(true)
    } else {
      isDarkMode.value = false
      applyTheme(false)
    }

    // Notifications
    soundEnabled.value = localStorage.getItem('lingro_sound') !== 'false'
    pushEnabled.value = localStorage.getItem('lingro_push') === 'true'

    // Appearance
    compactView.value = localStorage.getItem('lingro_compact') === 'true'
    showAvatars.value = localStorage.getItem('lingro_avatars') !== 'false'
  }

  function initNotificationSound() {
    try {
      notificationSound = new Audio('data:audio/wav;base64,UklGRnoGAABXQVZFZm10IBAAAAABAAEAQB8AAEAfAAABAAgAZGF0YQoGAACBhYqFbF1fdJivrJBhNjVgodDbq2EcBj+a2teleQsIKpq+4LJpFwsMUKjTxYhNEg8zisXduXAZChE+oc/OnF4WDRlUneDGflMSDBY+lNHQo2QSCxI7i8bXsnEaDxA+mdHQoWMSCxM+ltDPpGYUDBU/kdXXo2IQCRZCl9PWn1wQCxdFlNjYoF0QDBhGlNfYn1wRDBlHk9bXnlsRDRpJlNbWnVoRDhtKlNXVnFkRDxxLlNTUmVgQDh5MlNPTl1YQDh9NlNLSlVUPDiFOlNHRk1MPDyJPk9DPkFEODyNQk8/OjU8NDyRRk87MiU0NDyVRks3LhksMDiZSkcvJg0gLDSdTkcnHgEYKDShUkMfFfUMJDClVj8bDez8HDSpWjsTBdzwGDStXjcK/dDkFDCxYjMC9cTYECy5ZisC9bzMDCy9ai766bDADCjBbibe5aSsDCTFciLW2ZicCCTJdiLS1YyQBCDNeiLO0YSEBCDRfiLKzXh4ACDVgiLGxWxsABzZgiLCwWBgABjdgiK+vVRUABjhgiK6uUhIABTlhh62tUBABBTpihqurTQ0BBDtjhqqpSgoBBDxjhqmnRwgBBD1jhqelRAUBBD5khqajQQMBBD9khaWiPgAAAEBmhaShOwAAAEFmhKOgOAAAAEJnhKKfNwAAAENnhKGdNQAAAERog5+cMwAAAEVog56bMAEAAEdpgp2aMAABAElrg5yYLAICAEttgpmVKgQFAE9xgpaRJwgJAFN1gZKNJA0OAFp7f4yEHBMWAGWFfYN5ERkkAHWXe3lqBSE0AImte2lWADBLAKDFcFM1AE1qALjVYTkdAGmNAMvbTh4AAAB+qdrgPQsAAJTH6OMoAAAAr+bx6xEAAAAA')
    } catch (e) {
      console.warn('Could not create notification sound:', e)
    }
  }

  function playNotificationSound() {
    if (soundEnabled.value && notificationSound) {
      notificationSound.currentTime = 0
      notificationSound.volume = 0.5
      notificationSound.play().catch(() => {
      })
    }
  }

  function showPushNotification(title: string, body: string) {
    if (pushEnabled.value && Notification.permission === 'granted') {
      try {
        new Notification(title, {
          body,
          icon: '/favicon.ico',
          tag: 'lingrochat-message'
        })
      } catch (e) {
        console.warn('Could not show notification:', e)
      }
    }
  }

  function setTheme(dark: boolean) {
    isDarkMode.value = dark
    isAutoTheme.value = false
    localStorage.setItem('lingro_theme', dark ? 'dark' : 'light')
    applyTheme(dark)
  }

  function setAutoTheme() {
    isAutoTheme.value = true
    localStorage.setItem('lingro_theme', 'auto')
    checkAutoTheme()
  }

  function checkAutoTheme() {
    const hour = new Date().getHours()
    const shouldBeDark = hour >= 18 || hour < 6
    isDarkMode.value = shouldBeDark
    applyTheme(shouldBeDark)
  }

  function applyTheme(dark: boolean) {
    document.documentElement.setAttribute('data-theme', dark ? 'dark' : 'light')
  }

  function setSoundEnabled(enabled: boolean) {
    soundEnabled.value = enabled
    localStorage.setItem('lingro_sound', enabled.toString())
  }

  function setPushEnabled(enabled: boolean) {
    pushEnabled.value = enabled
    localStorage.setItem('lingro_push', enabled.toString())
  }

  function setCompactView(enabled: boolean) {
    compactView.value = enabled
    localStorage.setItem('lingro_compact', enabled.toString())
  }

  function setShowAvatars(enabled: boolean) {
    showAvatars.value = enabled
    localStorage.setItem('lingro_avatars', enabled.toString())
  }

  // Auto-check theme every minute
  setInterval(() => {
    if (isAutoTheme.value) {
      checkAutoTheme()
    }
  }, 60000)

  return {
    // State
    isDarkMode,
    isAutoTheme,
    soundEnabled,
    pushEnabled,
    compactView,
    showAvatars,

    // Actions
    init,
    setTheme,
    setAutoTheme,
    setSoundEnabled,
    setPushEnabled,
    setCompactView,
    setShowAvatars,
    playNotificationSound,
    showPushNotification
  }
})
