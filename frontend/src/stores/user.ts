import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { apiRequest } from '../api/client'

export interface CurrentUser {
  id: string
  email: string
  displayName: string
  avatarUrl: string | null
  role: 'USER' | 'ADMIN'
  createdAt: string
}

interface MeData {
  authenticated: boolean
  user: CurrentUser | null
}

export const useUserStore = defineStore('user', () => {
  const user = ref<CurrentUser | null>(null)
  const initialized = ref(false)
  let restorePromise: Promise<void> | null = null

  const isAuthenticated = computed(() => Boolean(user.value))

  async function fetchMe() {
    const result = await apiRequest<{ data: MeData }>('/auth/me')
    user.value = result.data.authenticated ? result.data.user : null
    initialized.value = true
  }

  function restoreSession(): Promise<void> {
    if (!restorePromise) {
      restorePromise = fetchMe()
        .catch(() => {
          user.value = null
          initialized.value = true
        })
        .finally(() => {
          restorePromise = null
        })
    }
    return restorePromise
  }

  async function login(credentials: { email: string; password: string }) {
    const result = await apiRequest<{ data: CurrentUser }>('/auth/login', {
      method: 'POST',
      body: JSON.stringify(credentials),
    })
    user.value = result.data
    initialized.value = true
  }

  async function register(credentials: { email: string; password: string; displayName: string }) {
    const result = await apiRequest<{ data: CurrentUser }>('/auth/register', {
      method: 'POST',
      body: JSON.stringify(credentials),
    })
    user.value = result.data
    initialized.value = true
  }

  async function logout() {
    await apiRequest<void>('/auth/logout', { method: 'POST' })
    user.value = null
  }

  return { user, initialized, isAuthenticated, fetchMe, restoreSession, login, register, logout }
})
