import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useUiStore = defineStore('ui', () => {
  const searchOpen = ref(false)
  const authOpen = ref(false)
  const mobileNavOpen = ref(false)
  const immersiveOpen = ref(false)
  const toastMessage = ref('')
  let toastTimer: ReturnType<typeof setTimeout> | undefined

  function toast(message: string) {
    toastMessage.value = message
    if (toastTimer) clearTimeout(toastTimer)
    toastTimer = setTimeout(() => {
      toastMessage.value = ''
    }, 3200)
  }

  function closeOverlays() {
    searchOpen.value = false
    authOpen.value = false
    mobileNavOpen.value = false
    immersiveOpen.value = false
  }

  return {
    searchOpen,
    authOpen,
    mobileNavOpen,
    immersiveOpen,
    toastMessage,
    toast,
    closeOverlays,
  }
})
