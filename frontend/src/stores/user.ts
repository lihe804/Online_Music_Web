import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

export interface DemoUser {
  displayName: string
  email: string
}

const STORAGE_KEY = 'soundfield-demo-user'

function readUser(): DemoUser | null {
  try {
    const value = localStorage.getItem(STORAGE_KEY)
    return value ? JSON.parse(value) : null
  } catch {
    return null
  }
}

export const useUserStore = defineStore('user', () => {
  const user = ref<DemoUser | null>(readUser())
  const isAuthenticated = computed(() => Boolean(user.value))

  function login(email: string, displayName?: string) {
    user.value = {
      email,
      displayName: displayName?.trim() || email.split('@')[0] || '听众',
    }
    localStorage.setItem(STORAGE_KEY, JSON.stringify(user.value))
  }

  function logout() {
    user.value = null
    localStorage.removeItem(STORAGE_KEY)
  }

  return { user, isAuthenticated, login, logout }
})
