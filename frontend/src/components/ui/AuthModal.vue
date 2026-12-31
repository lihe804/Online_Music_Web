<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { ArrowRight, X } from '@lucide/vue'
import { useUiStore } from '../../stores/ui'
import { useUserStore } from '../../stores/user'
import { friendlyErrorMessage } from '../../api/client'

const ui = useUiStore()
const user = useUserStore()
const mode = ref<'login' | 'register'>('login')
const email = ref('')
const password = ref('')
const displayName = ref('')
const error = ref('')
const submitting = ref(false)
const emailInput = ref<HTMLInputElement | null>(null)

const title = computed(() => mode.value === 'login' ? '欢迎回来' : '创建你的账户')

watch(() => ui.authOpen, async (open) => {
  if (open) {
    error.value = ''
    password.value = ''
    await nextTick()
    emailInput.value?.focus()
  }
})

async function submit() {
  error.value = ''
  const normalizedEmail = email.value.trim()
  if (!/^\S+@\S+\.\S+$/.test(normalizedEmail)) {
    error.value = '请输入有效的邮箱地址'
    return
  }
  if (password.value.length < 8 || password.value.length > 64) {
    error.value = '密码长度需为 8 至 64 个字符'
    return
  }
  const trimmedName = displayName.value.trim()
  if (mode.value === 'register' && (trimmedName.length < 2 || trimmedName.length > 24)) {
    error.value = '昵称长度需为 2 至 24 个字符'
    return
  }

  submitting.value = true
  try {
    if (mode.value === 'login') {
      await user.login({ email: normalizedEmail, password: password.value })
    } else {
      await user.register({ email: normalizedEmail, password: password.value, displayName: trimmedName })
    }
    ui.authOpen = false
    ui.toast(mode.value === 'login' ? '登录成功，欢迎回来' : '账户已创建，现在可以发表评论了')
  } catch (err) {
    error.value = friendlyErrorMessage(err)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <Teleport to="body">
    <Transition name="modal">
      <div v-if="ui.authOpen" class="modal-backdrop" @click.self="ui.authOpen = false">
        <section class="modal-panel auth-panel" role="dialog" aria-modal="true" aria-labelledby="auth-title">
          <button class="icon-button auth-panel__close" aria-label="关闭登录窗口" @click="ui.authOpen = false"><X :size="20" /></button>
          <p class="eyebrow">SOUND EMOTION MEMBERSHIP</p>
          <h2 id="auth-title">{{ title }}</h2>
          <p class="auth-panel__intro">登录后可以发表评论，也可以回来修改自己的听感记录。</p>

          <div class="auth-tabs" role="tablist" aria-label="登录或注册">
            <button :class="{ active: mode === 'login' }" role="tab" :aria-selected="mode === 'login'" @click="mode = 'login'; error = ''">登录</button>
            <button :class="{ active: mode === 'register' }" role="tab" :aria-selected="mode === 'register'" @click="mode = 'register'; error = ''">注册</button>
          </div>

          <form @submit.prevent="submit">
            <label v-if="mode === 'register'" class="field">
              <span>昵称</span>
              <input v-model="displayName" autocomplete="nickname" maxlength="24" placeholder="希望在评论中显示的名字" />
            </label>
            <label class="field">
              <span>邮箱</span>
              <input ref="emailInput" v-model="email" type="email" autocomplete="email" placeholder="name@example.com" />
            </label>
            <label class="field">
              <span>密码</span>
              <input v-model="password" type="password" :autocomplete="mode === 'login' ? 'current-password' : 'new-password'" placeholder="至少 8 个字符" />
            </label>
            <p v-if="error" class="form-error" role="alert">{{ error }}</p>
            <button class="primary-button auth-submit" type="submit" :disabled="submitting">
              {{ submitting ? '正在处理' : (mode === 'login' ? '登录' : '创建账户') }}
              <ArrowRight :size="17" />
            </button>
          </form>
          <div class="demo-notice">
            <strong>安全会话认证</strong>
            <p>登录状态由服务端会话保持，浏览器不会保存密码。登录过程不会中断当前播放。</p>
          </div>
        </section>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.auth-panel {
  position: relative;
  padding: 38px;
}

.auth-panel__close {
  position: absolute;
  top: 14px;
  right: 14px;
}

.auth-panel h2 {
  margin-bottom: 12px;
  font-size: 30px;
  font-weight: 600;
  letter-spacing: -0.04em;
}

.auth-panel__intro {
  margin-bottom: 26px;
  color: var(--text-muted);
  font-size: 14px;
  line-height: 1.7;
}

.auth-tabs {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 4px;
  margin-bottom: 24px;
  padding: 4px;
  background: #111113;
  border-radius: var(--radius-md);
}

.auth-tabs button {
  height: 36px;
  color: var(--text-muted);
  font-size: 13px;
  background: transparent;
  border-radius: var(--radius-sm);
}

.auth-tabs button.active {
  color: var(--text);
  background: #2a2a2e;
}

.field {
  display: grid;
  gap: 8px;
  margin-bottom: 16px;
  color: var(--text-body);
  font-size: 13px;
  font-weight: 500;
}

.field input {
  width: 100%;
  height: 44px;
  padding: 0 14px;
  color: var(--text);
  background: #111113;
  border: 1px solid var(--border-strong);
  border-radius: var(--radius-md);
  outline: 0;
  transition: border-color 150ms var(--ease), box-shadow 150ms var(--ease);
}

.field input:focus {
  border-color: var(--accent-hover);
  box-shadow: 0 0 0 3px rgb(10 132 255 / 15%);
}

.field input::placeholder {
  color: var(--text-faint);
  font-size: 13px;
}

.form-error {
  margin: 4px 0 14px;
  color: #ff8d87;
  font-size: 12px;
}

.auth-submit {
  width: 100%;
  margin-top: 6px;
}

.demo-notice {
  margin-top: 24px;
  padding-top: 18px;
  border-top: 1px solid var(--border);
}

.demo-notice strong {
  color: var(--text-muted);
  font-size: 11px;
  font-weight: 500;
}

.demo-notice p {
  margin: 6px 0 0;
  color: var(--text-faint);
  font-size: 11px;
  line-height: 1.65;
}

@media (max-width: 640px) {
  .auth-panel {
    padding: 32px 24px 24px;
  }
}
</style>
