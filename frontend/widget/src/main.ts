import { createApp, h } from 'vue'
import ChatWidget from './ChatWidget.vue'

// Interfejs konfiguracji widgetu
interface LingroChatConfig {
  apiKey: string
  serverUrl?: string
}

// Globalna funkcja inicjalizacji widgetu
declare global {
  interface Window {
    LingroChat: {
      init: (config: LingroChatConfig) => void
    }
    LingroChatConfig?: LingroChatConfig
  }
}

function initWidget(config: LingroChatConfig) {
  if (!config.apiKey) {
    console.error('[LingroChat] API key is required')
    return
  }

  // Utwórz kontener dla widgetu
  const container = document.createElement('div')
  container.id = 'lingro-chat-container'
  document.body.appendChild(container)

  // Utwórz aplikację Vue
  const app = createApp({
    render() {
      return h(ChatWidget, {
        apiKey: config.apiKey,
        serverUrl: config.serverUrl || ''
      })
    }
  })

  app.mount(container)
}

// Eksportuj globalną funkcję
window.LingroChat = {
  init: initWidget
}

// Automatyczna inicjalizacja jeśli config jest dostępny
if (window.LingroChatConfig) {
  initWidget(window.LingroChatConfig)
}

export { initWidget }
