<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { AudioLines, BookOpen, Compass, Home, LogOut, PanelLeftClose, PanelLeftOpen, Search, UserRound, X } from '@lucide/vue'
import { useUiStore } from '../../stores/ui'
import { useUserStore } from '../../stores/user'
import { friendlyErrorMessage } from '../../api/client'

const ui = useUiStore()
const user = useUserStore()

const navItems = [
  { to: '/', label: '首页', icon: Home },
  { to: '/discover', label: '音乐', icon: Compass },
  { to: '/about', label: '音乐与情绪', icon: BookOpen },
]

async function handleUserAction() {
  if (user.isAuthenticated) {
    try {
      await user.logout()
      ui.toast('已退出登录')
    } catch (error) {
      ui.toast(friendlyErrorMessage(error))
    }
  } else {
    ui.authOpen = true
  }
}
</script>

<template>
  <aside id="primary-sidebar" class="sidebar" :class="{ 'is-open': ui.mobileNavOpen, 'is-collapsed': ui.sidebarCollapsed }" aria-label="主导航">
    <div class="sidebar__top">
      <RouterLink class="brand" to="/" aria-label="Sound Emotion 首页" @click="ui.mobileNavOpen = false">
        <span class="brand__mark" aria-hidden="true"><AudioLines :size="23" :stroke-width="1.7" /></span>
        <span class="brand__word">sound emotion</span>
        <span class="brand__edition">VOL. 01</span>
      </RouterLink>
      <div class="sidebar__top-actions">
        <button
          class="icon-button sidebar__collapse"
          aria-controls="primary-sidebar"
          :aria-expanded="!ui.sidebarCollapsed"
          :aria-label="ui.sidebarCollapsed ? '展开侧栏' : '收纳侧栏'"
          :title="ui.sidebarCollapsed ? '展开侧栏' : '收纳侧栏'"
          @click="ui.toggleSidebar()"
        >
          <PanelLeftOpen v-if="ui.sidebarCollapsed" :size="17" :stroke-width="1.7" />
          <PanelLeftClose v-else :size="17" :stroke-width="1.7" />
        </button>
        <button class="icon-button sidebar__close" aria-label="关闭导航" @click="ui.mobileNavOpen = false">
          <X :size="20" />
        </button>
      </div>
    </div>

    <button class="sidebar__search" aria-label="搜索音乐" :title="ui.sidebarCollapsed ? '搜索音乐 Ctrl K' : undefined" @click="ui.searchOpen = true; ui.mobileNavOpen = false">
      <Search :size="17" :stroke-width="1.8" />
      <span>搜索音乐</span>
      <kbd>Ctrl K</kbd>
    </button>

    <nav class="sidebar__nav">
      <RouterLink
        v-for="item in navItems"
        :key="item.to"
        :to="item.to"
        class="nav-item"
        :data-label="item.label"
        :title="ui.sidebarCollapsed ? item.label : undefined"
        active-class="is-active"
        exact-active-class="is-active"
        @click="ui.mobileNavOpen = false"
      >
        <component :is="item.icon" :size="18" :stroke-width="1.65" />
        <span>{{ item.label }}</span>
      </RouterLink>
    </nav>

    <div class="sidebar__spacer" />

    <div class="sidebar__account">
      <button class="account-button" :aria-label="user.isAuthenticated ? '退出登录' : '登录'" :title="ui.sidebarCollapsed ? (user.isAuthenticated ? '退出登录' : '登录') : undefined" @click="handleUserAction">
        <span class="account-button__avatar">
          <UserRound v-if="!user.isAuthenticated" :size="17" :stroke-width="1.7" />
          <template v-else>{{ user.user?.displayName.slice(0, 1).toUpperCase() }}</template>
        </span>
        <span class="account-button__text">
          <strong>{{ user.isAuthenticated ? user.user?.displayName : '登录' }}</strong>
          <small>{{ user.isAuthenticated ? '账户已登录' : '登录后可以发表评论' }}</small>
        </span>
        <LogOut v-if="user.isAuthenticated" :size="15" />
      </button>
    </div>
  </aside>
</template>

<style scoped>
.sidebar {
  position: fixed;
  inset: 12px auto 12px 12px;
  z-index: 200;
  display: flex;
  flex-direction: column;
  width: calc(var(--sidebar-width) - 20px);
  padding: 22px 12px 16px;
  background: linear-gradient(180deg, rgb(38 38 42 / 58%), rgb(20 20 23 / 42%));
  border: 1px solid rgb(255 255 255 / 9%);
  border-radius: var(--radius-lg);
  box-shadow: 0 12px 40px rgb(0 0 0 / 14%);
  backdrop-filter: blur(28px) saturate(135%);
  transition: width 240ms var(--ease), padding 240ms var(--ease);
}

.sidebar__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 4px;
}

.sidebar__top-actions {
  display: flex;
  align-items: center;
  flex: none;
}

.sidebar__collapse {
  width: 30px;
  height: 30px;
  color: var(--text-faint);
}

.brand {
  position: relative;
  display: flex;
  align-items: center;
  gap: 8px;
  width: fit-content;
}

.brand__mark {
  display: grid;
  place-items: center;
  color: var(--text);
}

.brand__word {
  font-size: 18px;
  font-weight: 600;
  letter-spacing: -0.05em;
}

.brand__dot {
  color: var(--text-muted);
}

.brand__edition {
  position: absolute;
  top: 27px;
  left: 31px;
  color: var(--text-faint);
  font-size: 8px;
  font-weight: 500;
  letter-spacing: 0.16em;
}

.sidebar__close {
  display: none;
}

.sidebar__search {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  height: 40px;
  margin: 48px 0 20px;
  padding: 0 11px;
  color: var(--text-muted);
  font-size: 13px;
  text-align: left;
  background: rgb(255 255 255 / 4%);
  border: 1px solid rgb(255 255 255 / 6%);
  border-radius: var(--radius-md);
  transition: color 150ms var(--ease), background-color 150ms var(--ease), border-color 150ms var(--ease);
}

.sidebar__search:hover {
  color: var(--text);
  background: rgb(255 255 255 / 7%);
  border-color: rgb(255 255 255 / 10%);
}

.sidebar__search kbd {
  margin-left: auto;
  color: var(--text-faint);
  font-family: inherit;
  font-size: 9px;
  font-weight: 400;
}

.sidebar__nav {
  display: grid;
  gap: 4px;
}

.nav-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 11px;
  min-height: 42px;
  padding: 0 11px;
  color: var(--text-muted);
  font-size: 13px;
  border-radius: var(--radius-md);
  transition: color 150ms var(--ease), background-color 150ms var(--ease);
}

.nav-item:hover {
  color: var(--text);
  background: rgb(255 255 255 / 4%);
}

.nav-item.is-active {
  color: var(--text);
  font-weight: 500;
  background: rgb(255 255 255 / 7%);
}

.nav-item.is-active::after {
  width: 4px;
  height: 4px;
  margin-left: auto;
  content: '';
  background: var(--text-body);
  border-radius: 50%;
}

.sidebar__spacer {
  flex: 1;
  min-height: 48px;
}

.sidebar__account {
  padding-top: 12px;
  border-top: 1px solid rgb(255 255 255 / 7%);
}

.account-button {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 52px;
  padding: 7px 8px;
  color: var(--text-muted);
  text-align: left;
  background: transparent;
  border-radius: var(--radius-md);
  transition: background-color 150ms var(--ease);
}

.account-button:hover {
  background: rgb(255 255 255 / 5%);
}

.account-button__avatar {
  display: grid;
  place-items: center;
  flex: none;
  width: 32px;
  height: 32px;
  color: var(--text-body);
  font-size: 12px;
  background: rgb(255 255 255 / 6%);
  border: 1px solid rgb(255 255 255 / 8%);
  border-radius: 50%;
}

.account-button__text {
  display: grid;
  flex: 1;
  gap: 3px;
  min-width: 0;
}

.account-button__text strong {
  overflow: hidden;
  color: var(--text-body);
  font-size: 12px;
  font-weight: 500;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.account-button__text small {
  overflow: hidden;
  color: var(--text-faint);
  font-size: 10px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

@media (min-width: 1024px) {
  .sidebar.is-collapsed {
    padding-right: 8px;
    padding-left: 8px;
  }

  .sidebar.is-collapsed .sidebar__top {
    flex-direction: column;
    gap: 16px;
    justify-content: center;
  }

  .sidebar.is-collapsed .brand__word,
  .sidebar.is-collapsed .brand__edition,
  .sidebar.is-collapsed .sidebar__search span,
  .sidebar.is-collapsed .sidebar__search kbd,
  .sidebar.is-collapsed .nav-item > span,
  .sidebar.is-collapsed .account-button__text,
  .sidebar.is-collapsed .account-button > svg {
    display: none;
  }

  .sidebar.is-collapsed .sidebar__search {
    justify-content: center;
    width: 40px;
    margin: 28px auto 20px;
    padding: 0;
  }

  .sidebar.is-collapsed .nav-item {
    justify-content: center;
    min-height: 44px;
    padding: 0;
  }

  .sidebar.is-collapsed .nav-item.is-active::after {
    position: absolute;
    top: 8px;
    right: 5px;
    width: 3px;
    height: 3px;
    margin: 0;
  }

  .sidebar.is-collapsed .nav-item::before {
    position: absolute;
    left: calc(100% + 20px);
    z-index: 20;
    padding: 8px 12px;
    color: var(--text-body);
    font-size: 12px;
    font-weight: 400;
    white-space: nowrap;
    content: attr(data-label);
    background: rgb(35 35 39 / 96%);
    border: 1px solid var(--border-strong);
    border-radius: var(--radius-sm);
    box-shadow: var(--shadow-pop);
    opacity: 0;
    transform: translateX(-4px);
    transition: opacity 150ms var(--ease), transform 150ms var(--ease);
    pointer-events: none;
  }

  .sidebar.is-collapsed .nav-item:hover::before,
  .sidebar.is-collapsed .nav-item:focus-visible::before {
    opacity: 1;
    transform: translateX(0);
  }

  .sidebar.is-collapsed .sidebar__account {
    display: flex;
    justify-content: center;
  }

  .sidebar.is-collapsed .account-button {
    justify-content: center;
    width: 44px;
    padding: 7px 0;
  }
}

@supports not ((backdrop-filter: blur(1px)) or (-webkit-backdrop-filter: blur(1px))) {
  .sidebar {
    background: #17171a;
  }
}

@media (max-width: 1023px) {
  .sidebar {
    inset: 8px auto 8px 8px;
    width: min(280px, calc(100vw - 16px));
    padding: 22px 14px 16px;
    background: rgb(24 24 27 / 96%);
    backdrop-filter: none;
    transform: translateX(calc(-100% - 16px));
    transition: transform 250ms var(--ease);
  }

  .sidebar.is-open {
    transform: translateX(0);
  }

  .sidebar__collapse {
    display: none;
  }

  .sidebar__close {
    display: inline-grid;
  }
}
</style>
