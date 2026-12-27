<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { AudioLines, Menu, Search } from '@lucide/vue'
import { useUiStore } from '../../stores/ui'

const ui = useUiStore()
</script>

<template>
  <header class="mobile-header">
    <button class="icon-button" aria-label="打开导航" @click="ui.mobileNavOpen = true">
      <Menu :size="21" />
    </button>
    <RouterLink to="/" class="mobile-brand" aria-label="Sound Emotion 首页">
      <AudioLines :size="22" />
      <span>sound emotion</span>
    </RouterLink>
    <button class="icon-button" aria-label="搜索音乐" @click="ui.searchOpen = true">
      <Search :size="20" />
    </button>
  </header>
</template>

<style scoped>
.mobile-header {
  position: fixed;
  inset: 0 0 auto;
  z-index: 90;
  display: none;
  align-items: center;
  justify-content: space-between;
  height: 64px;
  padding: 0 12px;
  background: rgb(16 16 18 / 68%);
  border-bottom: 1px solid rgb(255 255 255 / 7%);
  backdrop-filter: blur(24px) saturate(135%);
}

.mobile-brand {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 600;
  letter-spacing: -0.04em;
}

@media (max-width: 1023px) {
  .mobile-header {
    display: flex;
  }
}
</style>
