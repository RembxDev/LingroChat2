import {createRouter, createWebHistory} from "vue-router";


import { useAuthStore } from '../stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
      meta: { guest: true }
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../views/RegisterView.vue'),
      meta: { guest: true }
    },
    {
      path: '/',
      component: () => import('../layouts/DashboardLayout.vue'),
      meta: { requiresAuth: true },
      children: [
        {
          path: '',
          name: 'chats',
          component: () => import('../views/ChatsView.vue')
        },
        {
          path: 'team',
          name: 'team',
          component: () => import('../views/TeamView.vue'),
          meta: { requiresAdmin: true }
        },
        {
          path: 'settings',
          name: 'settings',
          component: () => import('../views/SettingsView.vue')

        },
        {
          path: 'organization',
          name: 'organization',
          component: () => import('../views/OrganizationSettingsView.vue'),
          meta: { requiresAdmin: true }

        },
        {
          path: 'api-keys',
          name: 'api-keys',
          component: () => import('../views/ApiKeysView.vue'),
          meta: { requiresAdmin: true }
        },
        {
          path: 'analytics',
          name: 'analytics',
          component: () => import('../views/AnalyticsView.vue')
          // Analityka dostępna dla wszystkich agentów
        }
      ]
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/'
    }
  ]
})

// Navigation guards
router.beforeEach((to, _from, next) => {
  const authStore = useAuthStore()

  if (to.meta.requiresAuth && !authStore.isAuthenticated) {
    next({ name: 'login' })
  } else if (to.meta.guest && authStore.isAuthenticated) {
    next({ name: 'chats' })
  } else if (to.meta.requiresAdmin && !authStore.isAdmin) {
    next({ name: 'chats' })
  } else {
    next()
  }
})

export default router

