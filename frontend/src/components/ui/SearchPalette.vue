<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowUpRight, Search, X } from '@lucide/vue'
import { useCatalogStore } from '../../stores/catalog'
import { useUiStore } from '../../stores/ui'

const ui = useUiStore()
const catalog = useCatalogStore()
const router = useRouter()
const query = ref('')
const input = ref<HTMLInputElement | null>(null)
const tracks = computed(() => catalog.tracks)

const results = computed(() => {
  const list = tracks.value
  const keyword = query.value.trim().toLowerCase()
  if (!keyword) return list.slice(0, 5)
  return list.filter((track) =>
    [track.title, track.originalTitle, track.artist, track.album, ...track.genres, ...track.moods]
      .filter(Boolean)
      .some((value) => value!.toLowerCase().includes(keyword)),
  )
})

watch(() => ui.searchOpen, async (open) => {
  if (open) {
    query.value = ''
    if (!tracks.value.length) void catalog.fetchTracks()
    await nextTick()
    input.value?.focus()
  }
})

function openTrack(slug: string) {
  ui.searchOpen = false
  void router.push(`/tracks/${slug}`)
}
</script>

<template>
  <Teleport to="body">
    <Transition name="modal">
      <div v-if="ui.searchOpen" class="modal-backdrop search-backdrop" @click.self="ui.searchOpen = false">
        <section class="modal-panel search-panel" role="dialog" aria-modal="true" aria-label="搜索音乐">
          <div class="search-panel__input">
            <Search :size="22" />
            <input ref="input" v-model="query" type="search" placeholder="搜索歌曲、音乐人或风格…" aria-label="搜索关键词" />
            <button class="icon-button" aria-label="关闭搜索" @click="ui.searchOpen = false"><X :size="19" /></button>
          </div>
          <div class="search-panel__body">
            <p class="search-panel__label">{{ query ? `${results.length} 个搜索结果` : '最近选入' }}</p>
            <button v-for="track in results" :key="track.id" class="search-result" @click="openTrack(track.slug)">
              <img :src="track.coverUrl" :alt="`${track.title} 封面`" />
              <span class="search-result__text">
                <strong>{{ track.title }}</strong>
                <small>{{ track.artist }}<template v-if="track.album"> · {{ track.album }}</template></small>
              </span>
              <ArrowUpRight :size="18" />
            </button>
            <div v-if="results.length === 0" class="search-empty">
              <span>没有找到“{{ query }}”</span>
              <p>试试音乐人、歌名，或 Piano、Pop 等风格。</p>
            </div>
          </div>
          <footer class="search-panel__footer">搜索当前收录的 {{ tracks.length }} 首歌曲 · ESC 关闭</footer>
        </section>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.search-backdrop {
  align-items: start;
  padding-top: min(14vh, 140px);
}

.search-panel {
  width: min(100%, 620px);
  overflow: hidden;
}

.search-panel__input {
  display: flex;
  align-items: center;
  gap: 14px;
  min-height: 70px;
  padding: 0 16px 0 22px;
  color: var(--text-muted);
  border-bottom: 1px solid var(--border);
}

.search-panel__input input {
  flex: 1;
  min-width: 0;
  height: 60px;
  color: var(--text);
  font-size: 18px;
  background: transparent;
  border: 0;
  outline: 0;
}

.search-panel__input input::placeholder {
  color: var(--text-faint);
}

.search-panel__body {
  max-height: 480px;
  overflow: auto;
  padding: 12px;
}

.search-panel__label {
  margin: 4px 10px 10px;
  color: var(--text-faint);
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.08em;
}

.search-result {
  display: flex;
  align-items: center;
  gap: 14px;
  width: 100%;
  min-height: 66px;
  padding: 9px 12px;
  color: var(--text-muted);
  text-align: left;
  background: transparent;
  border-radius: var(--radius-md);
  transition: color 150ms var(--ease), background-color 150ms var(--ease);
}

.search-result:hover {
  color: var(--text);
  background: var(--surface-hover);
}

.search-result img {
  width: 48px;
  height: 48px;
  object-fit: cover;
  border-radius: var(--radius-sm);
}

.search-result__text {
  display: grid;
  flex: 1;
  gap: 5px;
  min-width: 0;
}

.search-result__text strong,
.search-result__text small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.search-result__text strong {
  color: var(--text-body);
  font-size: 14px;
  font-weight: 500;
}

.search-result__text small {
  color: var(--text-faint);
  font-size: 12px;
}

.search-empty {
  padding: 52px 24px;
  color: var(--text-body);
  text-align: center;
}

.search-empty p {
  margin: 10px 0 0;
  color: var(--text-faint);
  font-size: 13px;
}

.search-panel__footer {
  padding: 13px 22px;
  color: var(--text-faint);
  font-size: 11px;
  border-top: 1px solid var(--border);
}
</style>
