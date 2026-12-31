<script setup lang="ts">
import { computed, ref } from 'vue'
import { Search, SlidersHorizontal } from '@lucide/vue'
import TrackCard from '../components/music/TrackCard.vue'
import { filterTracks } from '../data/tracks'
import { useCatalogStore } from '../stores/catalog'

const catalog = useCatalogStore()
const tracks = computed(() => catalog.tracks)
const allGenres = computed(() => catalog.allGenres)
const query = ref('')
const activeGenre = ref('全部')

const filteredTracks = computed(() => filterTracks(tracks.value, query.value, activeGenre.value))
</script>

<template>
  <main class="discover-page">
    <header class="discover-hero">
      <div>
        <p class="eyebrow">ALL TRACKS</p>
        <h1>全部音乐<span>{{ tracks.length }}</span></h1>
      </div>
      <p>按歌名、音乐人或风格查找<br />也可以直接从头开始听</p>
    </header>

    <section class="discover-tools" aria-label="音乐筛选">
      <label class="discover-search">
        <Search :size="19" />
        <input v-model="query" type="search" placeholder="搜索歌曲或音乐人" aria-label="在全部音乐中搜索" />
      </label>
      <span class="discover-tools__count">{{ filteredTracks.length }} 首歌曲</span>
    </section>

    <div class="genre-filter" aria-label="按音乐风格筛选">
      <span><SlidersHorizontal :size="15" /> 风格</span>
      <button v-for="genre in allGenres" :key="genre" :class="{ active: activeGenre === genre }" @click="activeGenre = genre">
        {{ genre }}
      </button>
    </div>

    <section v-if="filteredTracks.length" class="discover-grid" aria-live="polite">
      <TrackCard v-for="track in filteredTracks" :key="track.id" :track="track" :index="tracks.indexOf(track)" />
    </section>
    <div v-else-if="!tracks.length && (catalog.loading || catalog.error)" class="discover-empty">
      <Search :size="28" :stroke-width="1.4" />
      <h2>{{ catalog.loading ? '正在载入曲库' : '曲库暂时无法连接' }}</h2>
      <p>{{ catalog.error || '正在从服务端读取歌曲列表' }}</p>
      <button v-if="catalog.error && !catalog.loading" class="secondary-button" @click="catalog.fetchTracks(true)">重新加载</button>
    </div>
    <div v-else class="discover-empty">
      <Search :size="28" :stroke-width="1.4" />
      <h2>没有找到匹配的音乐</h2>
      <p>换一个关键词，或清除风格筛选后再试试。</p>
      <button class="secondary-button" @click="query = ''; activeGenre = '全部'">清除筛选</button>
    </div>
  </main>
</template>

<style scoped>
.discover-page {
  width: min(100% - 80px, 1440px);
  min-height: 100vh;
  margin: auto;
  padding: 64px 0 150px;
}

.discover-hero {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: 48px;
  margin-bottom: 54px;
}

.discover-hero h1 {
  display: flex;
  align-items: start;
  gap: 14px;
  margin: 0;
  font-size: clamp(44px, 5vw, 68px);
  font-weight: 600;
  letter-spacing: -0.06em;
}

.discover-hero h1 span {
  padding-top: 10px;
  color: var(--text-faint);
  font-size: 15px;
  font-weight: 400;
  letter-spacing: 0;
}

.discover-hero > p {
  margin-bottom: 5px;
  color: var(--text-muted);
  font-size: 14px;
  line-height: 1.8;
}

.discover-tools {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 24px;
}

.discover-search {
  display: flex;
  align-items: center;
  gap: 12px;
  width: min(100%, 560px);
  height: 48px;
  padding: 0 16px;
  color: var(--text-muted);
  background: rgb(255 255 255 / 4%);
  border: 1px solid rgb(255 255 255 / 7%);
  border-radius: var(--radius-md);
  transition: border-color 150ms var(--ease), background-color 150ms var(--ease);
}

.discover-search:focus-within {
  background: var(--surface-raised);
  border-color: var(--border-strong);
}

.discover-search input {
  flex: 1;
  min-width: 0;
  height: 100%;
  color: var(--text);
  background: transparent;
  border: 0;
  outline: 0;
}

.discover-search input::placeholder {
  color: var(--text-faint);
}

.discover-tools__count {
  color: var(--text-faint);
  font-size: 12px;
}

.genre-filter {
  display: flex;
  align-items: center;
  gap: 8px;
  overflow-x: auto;
  margin-bottom: 42px;
  padding-bottom: 8px;
  scrollbar-width: none;
}

.genre-filter::-webkit-scrollbar {
  display: none;
}

.genre-filter > span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-right: 6px;
  color: var(--text-faint);
  font-size: 11px;
  white-space: nowrap;
}

.genre-filter button {
  flex: none;
  min-height: 34px;
  padding: 0 14px;
  color: var(--text-muted);
  font-size: 12px;
  background: rgb(255 255 255 / 3%);
  border: 1px solid rgb(255 255 255 / 7%);
  border-radius: var(--radius-full);
  transition: color 150ms var(--ease), background-color 150ms var(--ease);
}

.genre-filter button:hover {
  color: var(--text);
}

.genre-filter button.active {
  color: #111;
  background: var(--text);
  border-color: var(--text);
}

.discover-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 44px 24px;
}

.discover-empty {
  display: grid;
  justify-items: center;
  padding: 100px 24px;
  color: var(--text-faint);
  text-align: center;
  border-top: 1px solid var(--border);
}

.discover-empty h2 {
  margin: 18px 0 8px;
  color: var(--text-body);
  font-size: 20px;
  font-weight: 500;
}

.discover-empty p {
  margin-bottom: 22px;
  font-size: 13px;
}

@media (max-width: 1279px) {
  .discover-page {
    width: calc(100% - 56px);
  }

  .discover-grid {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}

@media (max-width: 1023px) {
  .discover-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 767px) {
  .discover-page {
    width: calc(100% - 36px);
    padding: 38px 0 120px;
  }

  .discover-hero {
    display: grid;
    gap: 18px;
    margin-bottom: 32px;
  }

  .discover-hero h1 {
    font-size: 46px;
  }

  .discover-hero > p {
    font-size: 13px;
  }

  .discover-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 32px 14px;
  }

  .discover-tools__count {
    display: none;
  }

  .discover-search {
    width: 100%;
  }

  .genre-filter {
    margin-right: -18px;
    margin-bottom: 28px;
  }
}
</style>
