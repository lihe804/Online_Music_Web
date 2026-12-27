<script setup lang="ts">
import { computed, watch, type CSSProperties } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ArrowLeft, ArrowRight, AudioLines, Maximize2, Pause, Play } from '@lucide/vue'
import CommentSection from '../components/music/CommentSection.vue'
import TrackCard from '../components/music/TrackCard.vue'
import { getTrackBySlug, tracks } from '../data/tracks'
import { usePlayerStore } from '../stores/player'
import { useUiStore } from '../stores/ui'

const route = useRoute()
const player = usePlayerStore()
const ui = useUiStore()
const track = computed(() => getTrackBySlug(String(route.params.slug)))
const trackIndex = computed(() => track.value ? tracks.findIndex((item) => item.id === track.value!.id) : -1)
const isPlaying = computed(() => track.value && player.currentTrack.id === track.value.id && player.isPlaying)
const themeStyle = computed<CSSProperties>(() => ({
  '--track-accent': track.value?.accent ?? '#75b7ff',
  '--track-surface': track.value?.surface ?? '#151c24',
}))
const relatedTracks = computed(() => {
  if (trackIndex.value < 0) return []
  return Array.from({ length: 4 }, (_, index) => tracks[(trackIndex.value + index + 1) % tracks.length]!)
})

watch(track, (value) => {
  document.title = value ? `${value.title} · Sound Emotion` : '未找到歌曲 · Sound Emotion'
}, { immediate: true })
</script>

<template>
  <main v-if="track" class="track-page" :style="themeStyle">
    <div class="track-page__ambient" :style="{ backgroundImage: `url(${track.coverUrl})` }" aria-hidden="true" />
    <div class="track-page__content">
      <RouterLink class="back-link" to="/discover"><ArrowLeft :size="16" /> 返回音乐列表</RouterLink>

      <section class="track-hero">
        <div class="track-hero__artwork-wrap">
          <div class="track-hero__artwork-glow" :style="{ backgroundImage: `url(${track.coverUrl})` }" />
          <img class="track-hero__artwork" :src="track.coverUrl" :alt="`${track.title} — ${track.artist} 专辑封面`" />
          <span class="track-hero__catalogue">SF—{{ String(trackIndex + 1).padStart(3, '0') }}</span>
        </div>

        <div class="track-hero__info">
          <p class="eyebrow">TRACK {{ String(trackIndex + 1).padStart(2, '0') }} / {{ track.genres.join(' · ') }}</p>
          <h1>{{ track.title }}</h1>
          <p v-if="track.originalTitle" class="track-hero__original">{{ track.originalTitle }}</p>
          <h2>{{ track.artist }}</h2>
          <p class="track-hero__description">{{ track.description }}</p>
          <div class="track-hero__tags">
            <span v-for="mood in track.moods" :key="mood">{{ mood }}</span>
            <span>{{ track.year }}</span>
          </div>
          <div class="track-hero__actions">
            <button class="primary-button" @click="player.playTrack(track)">
              <Pause v-if="isPlaying" :size="18" fill="currentColor" />
              <Play v-else :size="18" fill="currentColor" />
              {{ isPlaying ? '暂停试听' : '播放歌曲' }}
            </button>
            <button class="secondary-button" @click="player.selectTrack(track); ui.immersiveOpen = true">
              <Maximize2 :size="16" /> 沉浸模式
            </button>
          </div>
          <div class="track-hero__album">
            <AudioLines :size="16" />
            <span>收录于</span>
            <strong>{{ track.album }}</strong>
          </div>
        </div>
      </section>

      <section class="track-story">
        <div class="track-story__main">
          <p class="eyebrow">ABOUT THIS TRACK</p>
          <h2>歌曲介绍</h2>
          <p>{{ track.statement }}</p>
        </div>
        <aside class="track-story__credits">
          <p class="eyebrow">CREDITS</p>
          <dl>
            <div v-for="credit in track.credits" :key="credit.role">
              <dt>{{ credit.role }}</dt>
              <dd>{{ credit.name }}</dd>
            </div>
            <div><dt>专辑</dt><dd>{{ track.album }}</dd></div>
            <div><dt>风格</dt><dd>{{ track.genres.join(' / ') }}</dd></div>
          </dl>
        </aside>
      </section>

      <CommentSection :track="track" />

      <section class="related-section">
        <div class="section-heading">
          <div>
            <p class="eyebrow">KEEP LISTENING</p>
            <h2>接着听</h2>
          </div>
          <RouterLink class="text-link" to="/discover">全部音乐 <ArrowRight :size="15" /></RouterLink>
        </div>
        <div class="related-grid">
          <TrackCard v-for="item in relatedTracks" :key="item.id" :track="item" :index="tracks.indexOf(item)" />
        </div>
      </section>
    </div>
  </main>
  <main v-else class="not-found">
    <p class="eyebrow">404 · TRACK NOT FOUND</p>
    <h1>没有找到这首歌</h1>
    <RouterLink class="primary-button" to="/discover">返回音乐列表</RouterLink>
  </main>
</template>

<style scoped>
.track-page {
  position: relative;
  min-height: 100vh;
  overflow: hidden;
}

.track-page__ambient {
  position: absolute;
  inset: -80px 0 auto;
  height: 780px;
  background-position: center;
  background-size: cover;
  filter: blur(90px) brightness(0.42) saturate(1.2);
  opacity: 0.52;
  pointer-events: none;
}

.track-page__ambient::after {
  position: absolute;
  inset: 0;
  content: '';
}

.track-page__content {
  position: relative;
  z-index: 1;
  width: min(100% - 80px, 1280px);
  margin: auto;
  padding: 42px 0 140px;
}

.back-link {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 38px;
  color: var(--text-muted);
  font-size: 12px;
  transition: color 150ms var(--ease);
}

.back-link:hover {
  color: var(--text);
}

.track-hero {
  display: grid;
  grid-template-columns: minmax(340px, 520px) minmax(320px, 1fr);
  align-items: center;
  gap: clamp(52px, 7vw, 100px);
  min-height: 580px;
  margin-bottom: 100px;
}

.track-hero__artwork-wrap {
  position: relative;
}

.track-hero__artwork-glow {
  position: absolute;
  inset: 12%;
  background-position: center;
  background-size: cover;
  filter: blur(48px) saturate(1.25);
  opacity: 0.42;
  transform: translateY(20px);
}

.track-hero__artwork {
  position: relative;
  width: 100%;
  aspect-ratio: 1;
  object-fit: cover;
  border: 1px solid rgb(255 255 255 / 12%);
  border-radius: var(--radius-lg);
  box-shadow: 0 35px 90px rgb(0 0 0 / 44%);
}

.track-hero__catalogue {
  position: absolute;
  right: -12px;
  bottom: 24px;
  padding: 8px 12px;
  color: rgb(255 255 255 / 72%);
  font-size: 10px;
  letter-spacing: 0.12em;
  background: rgb(10 10 12 / 56%);
  border: 1px solid rgb(255 255 255 / 14%);
  border-radius: var(--radius-full);
  backdrop-filter: blur(14px);
}

.track-hero__info .eyebrow {
  color: var(--track-accent);
}

.track-hero__info h1 {
  margin-bottom: 8px;
  font-size: clamp(48px, 5.5vw, 76px);
  font-weight: 600;
  letter-spacing: -0.065em;
  line-height: 1.04;
}

.track-hero__original {
  margin-bottom: 18px;
  color: var(--text-faint);
  font-size: 14px;
}

.track-hero__info h2 {
  margin-bottom: 26px;
  color: var(--text-body);
  font-size: 20px;
  font-weight: 400;
}

.track-hero__description {
  max-width: 480px;
  margin-bottom: 24px;
  color: var(--text-muted);
  font-size: 15px;
  line-height: 1.85;
}

.track-hero__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 30px;
}

.track-hero__tags span {
  padding: 6px 11px;
  color: var(--text-muted);
  font-size: 11px;
  background: rgb(255 255 255 / 5%);
  border: 1px solid var(--border);
  border-radius: var(--radius-full);
}

.track-hero__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 28px;
}

.track-hero__album {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  color: var(--text-faint);
  font-size: 11px;
}

.track-hero__album strong {
  color: var(--text-muted);
  font-weight: 400;
}

.track-story {
  display: grid;
  grid-template-columns: 1.25fr 0.75fr;
  gap: clamp(48px, 9vw, 130px);
  margin-bottom: 80px;
  padding: 64px 0;
  border-top: 1px solid var(--border);
}

.track-story__main h2 {
  margin-bottom: 22px;
  font-size: 30px;
  font-weight: 500;
  letter-spacing: -0.04em;
}

.track-story__main > p:last-child {
  max-width: 650px;
  margin: 0;
  color: var(--text-muted);
  font-size: 16px;
  line-height: 2;
}

.track-story__credits dl {
  display: grid;
  gap: 18px;
  margin: 0;
}

.track-story__credits dl div {
  display: grid;
  grid-template-columns: 90px 1fr;
  gap: 16px;
  font-size: 12px;
  line-height: 1.6;
}

.track-story__credits dt {
  color: var(--text-faint);
}

.track-story__credits dd {
  margin: 0;
  color: var(--text-muted);
}

.related-section {
  margin-top: 90px;
}

.related-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 22px;
}

.not-found {
  display: grid;
  place-items: center;
  align-content: center;
  min-height: 80vh;
  padding: 40px;
  text-align: center;
}

.not-found h1 {
  margin-bottom: 28px;
  font-size: 36px;
  font-weight: 500;
}

@media (max-width: 1279px) {
  .track-page__content {
    width: calc(100% - 56px);
  }

  .track-hero {
    grid-template-columns: minmax(300px, 440px) 1fr;
    gap: 48px;
  }
}

@media (max-width: 900px) {
  .track-hero {
    grid-template-columns: minmax(280px, 390px) 1fr;
    gap: 36px;
  }

  .track-hero__info h1 {
    font-size: 44px;
  }

  .track-story {
    gap: 48px;
  }
}

@media (max-width: 767px) {
  .track-page__content {
    width: calc(100% - 36px);
    padding: 26px 0 120px;
  }

  .back-link {
    margin-bottom: 26px;
  }

  .track-hero {
    grid-template-columns: 1fr;
    gap: 36px;
    margin-bottom: 60px;
  }

  .track-hero__artwork-wrap {
    width: min(100%, 460px);
    margin: auto;
  }

  .track-hero__info h1 {
    font-size: 46px;
  }

  .track-hero__info h2 {
    margin-bottom: 20px;
    font-size: 18px;
  }

  .track-story {
    grid-template-columns: 1fr;
    gap: 40px;
    margin-bottom: 56px;
    padding: 44px 0;
  }

  .track-story__main > p:last-child {
    font-size: 15px;
  }

  .related-section {
    margin-top: 64px;
  }

  .related-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 28px 14px;
  }
}
</style>
