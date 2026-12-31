<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { MessageCircle, Send, Trash2 } from '@lucide/vue'
import type { CommentItem, Track } from '../../types/music'
import { ApiError, friendlyErrorMessage } from '../../api/client'
import { useCommentStore } from '../../stores/comments'
import { useUiStore } from '../../stores/ui'
import { useUserStore } from '../../stores/user'

const props = defineProps<{ track: Track }>()
const commentStore = useCommentStore()
const userStore = useUserStore()
const ui = useUiStore()
const draft = ref('')
const submitting = ref(false)
const deletingId = ref('')

const comments = computed(() => commentStore.commentsFor(props.track.id))
const remaining = computed(() => 500 - draft.value.length)

watch(
  () => [props.track.id, userStore.user?.id] as const,
  ([trackId]) => {
    void commentStore.fetchComments(trackId)
  },
  { immediate: true },
)

function formatDate(value: string) {
  return new Intl.DateTimeFormat('zh-CN', { month: 'short', day: 'numeric' }).format(new Date(value))
}

async function submit() {
  if (!userStore.isAuthenticated) {
    ui.authOpen = true
    return
  }
  const content = draft.value.trim()
  if (!content || submitting.value) return
  if (content.length > 500) {
    ui.toast('评论长度不能超过 500 个字符')
    return
  }

  submitting.value = true
  try {
    await commentStore.addComment(props.track.id, content)
    draft.value = ''
    ui.toast('评论已发布')
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      userStore.user = null
      ui.authOpen = true
    }
    ui.toast(friendlyErrorMessage(error))
  } finally {
    submitting.value = false
  }
}

async function removeComment(comment: CommentItem) {
  if (deletingId.value) return
  deletingId.value = comment.id
  try {
    await commentStore.deleteComment(comment)
    ui.toast('评论已删除')
  } catch (error) {
    ui.toast(friendlyErrorMessage(error))
  } finally {
    deletingId.value = ''
  }
}
</script>

<template>
  <section class="comments" aria-labelledby="comments-title">
    <div class="comments__heading">
      <div>
        <p class="eyebrow">LISTENER NOTES</p>
        <h2 id="comments-title">听众留言 <span>{{ comments.length }}</span></h2>
      </div>
      <span class="comments__demo"><MessageCircle :size="14" /> 在线评论</span>
    </div>

    <div class="comment-compose">
      <span class="comment-avatar">{{ userStore.isAuthenticated ? userStore.user?.displayName.slice(0, 1).toUpperCase() : '?' }}</span>
      <div class="comment-compose__main">
        <textarea
          v-model="draft"
          maxlength="500"
          rows="3"
          :placeholder="userStore.isAuthenticated ? '这首歌里有哪些细节吸引了你' : '登录后写下你的听感'"
          aria-label="评论内容"
          @click="!userStore.isAuthenticated && (ui.authOpen = true)"
        />
        <div class="comment-compose__footer">
          <span>{{ remaining }} / 500</span>
          <button class="primary-button" :disabled="submitting || (userStore.isAuthenticated && !draft.trim())" @click="submit">
            {{ userStore.isAuthenticated ? (submitting ? '发布中' : '发布留言') : '登录后留言' }}
            <Send :size="15" />
          </button>
        </div>
      </div>
    </div>

    <p v-if="commentStore.errorFor(track.id)" class="comments__error" role="alert">{{ commentStore.errorFor(track.id) }}</p>

    <div v-if="comments.length" class="comment-list">
      <article v-for="comment in comments" :key="comment.id" class="comment-item">
        <span class="comment-avatar">{{ comment.author.displayName.slice(0, 1).toUpperCase() }}</span>
        <div class="comment-item__body">
          <header>
            <strong>{{ comment.author.displayName }}</strong>
            <time :datetime="comment.createdAt">{{ formatDate(comment.createdAt) }}</time>
          </header>
          <p>{{ comment.content }}</p>
        </div>
        <button
          v-if="comment.canDelete"
          class="icon-button comment-item__delete"
          aria-label="删除这条评论"
          :disabled="deletingId === comment.id"
          @click="removeComment(comment)"
        >
          <Trash2 :size="15" />
        </button>
      </article>
    </div>
    <div v-else-if="!commentStore.loadingFor(track.id) && !commentStore.errorFor(track.id)" class="comments__empty">
      <MessageCircle :size="24" :stroke-width="1.4" />
      <p>这首歌还没有留言</p>
      <span>可以从一个吸引你的细节写起</span>
    </div>

    <button
      v-if="commentStore.hasMoreFor(track.id)"
      class="comments__load-more"
      :disabled="commentStore.loadingFor(track.id)"
      @click="commentStore.fetchComments(track.id, true)"
    >
      {{ commentStore.loadingFor(track.id) ? '正在加载' : '加载更早的留言' }}
    </button>
  </section>
</template>

<style scoped>
.comments {
  padding-top: 48px;
  border-top: 1px solid var(--border);
}

.comments__heading {
  display: flex;
  align-items: start;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 28px;
}

.comments__heading .eyebrow {
  margin-bottom: 10px;
}

.comments__heading h2 {
  margin: 0;
  font-size: 26px;
  font-weight: 600;
  letter-spacing: -0.035em;
}

.comments__heading h2 span {
  margin-left: 8px;
  color: var(--text-faint);
  font-size: 16px;
  font-weight: 400;
}

.comments__demo {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 10px;
  color: var(--text-faint);
  font-size: 10px;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-full);
}

.comment-compose {
  display: flex;
  gap: 14px;
  margin-bottom: 34px;
}

.comment-avatar {
  display: grid;
  place-items: center;
  flex: none;
  width: 38px;
  height: 38px;
  color: var(--text-body);
  font-size: 13px;
  background: #2a2a2f;
  border: 1px solid var(--border);
  border-radius: 50%;
}

.comment-compose__main {
  flex: 1;
  min-width: 0;
}

.comment-compose textarea {
  display: block;
  width: 100%;
  min-height: 96px;
  padding: 14px 16px;
  resize: vertical;
  color: var(--text);
  font-size: 14px;
  line-height: 1.7;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  outline: 0;
  transition: border-color 150ms var(--ease), box-shadow 150ms var(--ease);
}

.comment-compose textarea:focus {
  border-color: var(--border-strong);
  box-shadow: 0 0 0 3px rgb(255 255 255 / 4%);
}

.comment-compose textarea::placeholder {
  color: var(--text-faint);
}

.comment-compose__footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 10px;
}

.comment-compose__footer > span {
  color: var(--text-faint);
  font-size: 10px;
  font-variant-numeric: tabular-nums;
}

.comment-compose__footer .primary-button {
  min-height: 38px;
  padding: 0 16px;
  font-size: 12px;
}

.comment-list {
  display: grid;
}

.comment-item {
  display: flex;
  gap: 14px;
  padding: 22px 0;
  border-top: 1px solid var(--border);
}

.comment-item__body {
  flex: 1;
  min-width: 0;
}

.comment-item__body header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 9px;
}

.comment-item__body strong {
  color: var(--text-body);
  font-size: 13px;
  font-weight: 500;
}

.comment-item__body time {
  color: var(--text-faint);
  font-size: 11px;
}

.local-badge {
  padding: 2px 6px;
  color: var(--text-faint);
  font-size: 9px;
  background: var(--surface-raised);
  border-radius: 4px;
}

.comment-item__body p {
  margin: 0;
  color: var(--text-muted);
  font-size: 14px;
  line-height: 1.8;
  white-space: pre-wrap;
}

.comment-item__delete {
  width: 34px;
  height: 34px;
  opacity: 0;
}

.comment-item:hover .comment-item__delete,
.comment-item:focus-within .comment-item__delete,
.comment-item__delete:focus-visible {
  opacity: 1;
}

.comments__error {
  margin: 0 0 20px;
  color: #ff8d87;
  font-size: 12px;
}

.comments__load-more {
  width: 100%;
  margin-top: 8px;
  padding: 12px 16px;
  color: var(--text-muted);
  font-size: 12px;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
}

@media (hover: none) {
  .comment-item__delete {
    opacity: 1;
  }
}

.comments__empty {
  display: grid;
  justify-items: center;
  padding: 48px 20px;
  color: var(--text-faint);
  text-align: center;
  border-top: 1px solid var(--border);
}

.comments__empty p {
  margin: 12px 0 5px;
  color: var(--text-muted);
  font-size: 14px;
}

.comments__empty span {
  font-size: 12px;
}

@media (max-width: 640px) {
  .comments {
    padding-top: 36px;
  }

  .comment-compose {
    gap: 10px;
  }

  .comment-compose > .comment-avatar {
    display: none;
  }
}
</style>
