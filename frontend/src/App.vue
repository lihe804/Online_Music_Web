<script setup lang="ts">
import { onBeforeUnmount, onMounted } from 'vue'
import { RouterView } from 'vue-router'
import { CheckCircle2, X } from '@lucide/vue'
import AppSidebar from './components/layout/AppSidebar.vue'
import MobileHeader from './components/layout/MobileHeader.vue'
import AuthModal from './components/ui/AuthModal.vue'
import SearchPalette from './components/ui/SearchPalette.vue'
import ImmersivePlayer from './components/player/ImmersivePlayer.vue'
import PlayerBar from './components/player/PlayerBar.vue'
import { useCatalogStore } from './stores/catalog'
import { usePlayerStore } from './stores/player'
import { useUiStore } from './stores/ui'
import { useUserStore } from './stores/user'

const ui = useUiStore()
const player = usePlayerStore()
const user = useUserStore()
const catalog = useCatalogStore()

function handleKeyboard(event: KeyboardEvent) {
  const target = event.target as HTMLElement | null
  const isTyping = Boolean(target?.closest('input, textarea, [contenteditable="true"]'))

  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault()
    ui.searchOpen = true
    return
  }
  if (event.key === 'Escape') {
    ui.closeOverlays()
    return
  }
  if (event.code === 'Space' && !isTyping && !target?.closest('button') && !ui.searchOpen && !ui.authOpen && !ui.immersiveOpen) {
    event.preventDefault()
    player.toggle()
  }
}

onMounted(() => {
  window.addEventListener('keydown', handleKeyboard)
  void user.restoreSession()
  void catalog.fetchTracks()
})
onBeforeUnmount(() => window.removeEventListener('keydown', handleKeyboard))
</script>

<template>
  <div class="app-shell" :class="{ 'sidebar-collapsed': ui.sidebarCollapsed }">
    <AppSidebar />
    <MobileHeader />
    <Transition name="nav-backdrop">
      <button v-if="ui.mobileNavOpen" class="mobile-nav-backdrop" aria-label="关闭导航" @click="ui.mobileNavOpen = false" />
    </Transition>

    <div class="app-main">
      <RouterView v-slot="{ Component, route }">
        <component :is="Component" :key="route.name" />
      </RouterView>
    </div>

    <PlayerBar />
    <SearchPalette />
    <AuthModal />
    <ImmersivePlayer />

    <Transition name="toast">
      <div v-if="ui.toastMessage" class="toast" role="status">
        <CheckCircle2 :size="17" />
        <span>{{ ui.toastMessage }}</span>
        <button aria-label="关闭提示" @click="ui.toastMessage = ''"><X :size="15" /></button>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.app-main {
  min-height: 100vh;
  margin-left: var(--sidebar-width);
  transition: margin-left 240ms var(--ease);
}

@media (min-width: 1024px) {
  .app-shell.sidebar-collapsed {
    --sidebar-width: 84px;
  }
}

.mobile-nav-backdrop {
  position: fixed;
  inset: 0;
  z-index: 190;
  display: none;
  padding: 0;
  background: rgb(0 0 0 / 55%);
  backdrop-filter: blur(6px);
}

.toast {
  position: fixed;
  top: 24px;
  left: calc(50% + var(--sidebar-width) / 2);
  z-index: 1300;
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 46px;
  padding: 0 12px 0 16px;
  color: var(--text-body);
  font-size: 13px;
  background: rgb(35 35 39 / 94%);
  border: 1px solid var(--border-strong);
  border-radius: var(--radius-full);
  box-shadow: var(--shadow-pop);
  transform: translateX(-50%);
  backdrop-filter: blur(20px);
  transition: left 240ms var(--ease);
}

.toast > svg {
  color: #75b7ff;
}

.toast button {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  padding: 0;
  color: var(--text-muted);
  background: transparent;
  border-radius: 50%;
}

.toast-enter-active,
.toast-leave-active {
  transition: opacity 200ms var(--ease), transform 200ms var(--ease);
}

.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translate(-50%, -10px);
}

.nav-backdrop-enter-active,
.nav-backdrop-leave-active {
  transition: opacity 200ms var(--ease);
}

.nav-backdrop-enter-from,
.nav-backdrop-leave-to {
  opacity: 0;
}

@media (max-width: 1023px) {
  .mobile-nav-backdrop {
    display: block;
  }

  .app-main {
    padding-top: 64px;
  }

  .toast {
    top: 76px;
    left: 50%;
    max-width: calc(100% - 32px);
    white-space: nowrap;
  }
}
</style>
