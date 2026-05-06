import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import { useAuthStore } from './stores/auth'
import { useSettingsStore } from './stores/settings'
import './style.css'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
app.use(router)

// Inicjalizacja stores
const authStore = useAuthStore()
const settingsStore = useSettingsStore()

authStore.init()
settingsStore.init()

app.mount('#app')
