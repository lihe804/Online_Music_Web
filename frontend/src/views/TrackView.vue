<script setup lang="ts">
import { computed, ref, watch, type CSSProperties } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ArrowLeft, ArrowRight, AudioLines, Maximize2, Pause, Play } from '@lucide/vue'
import { friendlyErrorMessage } from '../api/client'
import CommentSection from '../components/music/CommentSection.vue'
import TrackCard from '../components/music/TrackCard.vue'
import { useCatalogStore } from '../stores/catalog'
import { usePlayerStore } from '../stores/player'
import { useUiStore } from '../stores/ui'

const route = useRoute()
const router = useRouter()
const catalog = useCatalogStore()
const player = usePlayerStore()
const ui = useUiStore()
const tracks = computed(() => catalog.tracks)
const slug = computed(() => String(route.params.slug ?? ''))
const routeTrack = computed(() => catalog.trackBySlug(slug.value))
const track = computed(() => {
  const currentSlug = routeTrack.value?.slug
  if (!currentSlug) return undefined
  return catalog.detailBySlug(currentSlug) ?? routeTrack.value
})
const trackIndex = computed(() => track.value ? tracks.value.findIndex((item) => item.id === track.value!.id) : -1)
const isPlaying = computed(() => Boolean(track.value && player.currentTrack?.id === track.value.id && player.isPlaying))
const detailLoading = ref(false)
const detailError = ref('')
const tiltX = ref(0)
const tiltY = ref(0)
const themeStyle = computed<CSSProperties>(() => {
  const level = isPlaying.value ? player.audioLevel : 0
  return {
    '--track-accent': track.value?.accent ?? '#75b7ff',
    '--track-surface': track.value?.surface ?? '#151c24',
    '--ambient-opacity': (0.44 + level * 0.18).toFixed(3),
    '--ambient-scale': (1.06 + level * 0.025).toFixed(3),
    '--artwork-scale': (1 + level * 0.008).toFixed(4),
    '--artwork-glow-opacity': (0.36 + level * 0.3).toFixed(3),
    '--artwork-glow-size': `${48 + level * 32}px`,
    '--tilt-x': `${tiltX.value}deg`,
    '--tilt-y': `${tiltY.value}deg`,
  }
})
const relatedTracks = computed(() => {
  const list = tracks.value
  if (trackIndex.value < 0 || list.length < 2) return []
  return Array.from({ length: Math.min(4, list.length - 1) }, (_, index) => list[(trackIndex.value + index + 1) % list.length]!)
})

function handleArtworkPointerMove(event: PointerEvent) {
  if (event.pointerType !== 'mouse') return
  const element = event.currentTarget as HTMLElement
  const bounds = element.getBoundingClientRect()
  const x = (event.clientX - bounds.left) / bounds.width - 0.5
  const y = (event.clientY - bounds.top) / bounds.height - 0.5
  tiltX.value = -y * 3.2
  tiltY.value = x * 3.2
}

function resetArtworkTilt() {
  tiltX.value = 0
  tiltY.value = 0
}

let detailSeq = 0
async function loadDetail(targetSlug: string) {
  const seq = ++detailSeq
  detailLoading.value = true
  detailError.value = ''
  try {
    await catalog.fetchTrackDetail(targetSlug)
  } catch (error) {
    if (seq === detailSeq) detailError.value = friendlyErrorMessage(error)
  } finally {
    if (seq === detailSeq) detailLoading.value = false
  }
}

watch(slug, (value) => {
  if (value) void loadDetail(value)
}, { immediate: true })

watch(routeTrack, (value) => {
  if (value && player.currentTrack?.id !== value.id) player.selectTrack(value)
}, { immediate: true })

watch(() => player.currentTrack?.slug, (currentSlug) => {
  if (currentSlug && route.name === 'track' && routeTrack.value && route.params.slug !== currentSlug) {
    void router.replace({ name: 'track', params: { slug: currentSlug } })
  }
})

watch(track, (value) => {
  document.title = value ? `${value.title} · Sound Emotion` : '未找到歌曲 · Sound Emotion'
}, { immediate: true })
</script>

<template>
  <main v-if="track" class="track-page" :style="themeStyle">
    <div class="track-page__atmosphere" aria-hidden="true">
      <Transition name="track-ambient">
        <div :key="track.id" class="track-page__ambient" :style="{ backgroundImage: `url(${track.coverUrl})` }" />
      </Transition>
      <div class="track-page__atmosphere-light" />
    </div>
    <div class="track-page__content">
      <RouterLink class="back-link" to="/discover"><ArrowLeft :size="16" /> 返回音乐列表</RouterLink>

      <section class="track-hero">
        <div class="track-hero__artwork-wrap" @pointermove="handleArtworkPointerMove" @pointerleave="resetArtworkTilt">
          <div class="track-hero__artwork-glow" :style="{ backgroundImage: `url(${track.coverUrl})` }" aria-hidden="true" />
          <Transition name="artwork" mode="out-in">
            <div :key="track.id" class="track-hero__artwork-frame">
              <img class="track-hero__artwork" :src="track.coverUrl" :alt="`${track.title} — ${track.artist} 专辑封面`" />
              <span class="track-hero__catalogue">SF—{{ String(trackIndex + 1).padStart(3, '0') }}</span>
              <span v-if="isPlaying" class="track-hero__playing"><AudioLines :size="13" /> 正在播放</span>
            </div>
          </Transition>
        </div>

        <Transition name="track-info" mode="out-in">
          <div :key="track.id" class="track-hero__info">
            <p class="eyebrow">TRACK {{ String(trackIndex + 1).padStart(2, '0') }} / {{ track.genres.join(' · ') }}</p>
            <h1>{{ track.title }}</h1>
            <p v-if="track.originalTitle" class="track-hero__original">{{ track.originalTitle }}</p>
            <h2>{{ track.artist }}</h2>
            <p class="track-hero__description">{{ track.description }}</p>
            <div class="track-hero__tags">
              <span v-for="mood in track.moods" :key="mood">{{ mood }}</span>
              <span v-if="track.year">{{ track.year }}</span>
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
            <div v-if="track.album" class="track-hero__album">
              <AudioLines :size="16" />
              <span>收录于</span>
              <strong>{{ track.album }}</strong>
            </div>
          </div>
        </Transition>
      </section>

      <section class="track-story">
        <div class="track-story__main">
          <p class="eyebrow">ABOUT THIS TRACK</p>
          <h2>歌曲介绍</h2>
          <p>{{ track.statement || track.description }}</p>
        </div>
        <aside class="track-story__credits">
          <p class="eyebrow">CREDITS</p>
          <dl>
            <div v-for="credit in track.credits" :key="credit.role">
              <dt>{{ credit.role }}</dt>
              <dd>{{ credit.name }}</dd>
            </div>
            <div v-if="track.album"><dt>专辑</dt><dd>{{ track.album }}</dd></div>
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
  <main v-else-if="!catalog.loaded || detailLoading" class="not-found">
    <p class="eyebrow">LOADING TRACK</p>
    <h1>正在载入歌曲</h1>
    <RouterLink class="primary-button" to="/discover">返回音乐列表</RouterLink>
  </main>
  <main v-else class="not-found">
    <p class="eyebrow">{{ catalog.error ? 'CATALOG UNAVAILABLE' : '404 · TRACK NOT FOUND' }}</p>
    <h1>{{ catalog.error || (detailError ? detailError : '没有找到这首歌') }}</h1>
    <button v-if="!catalog.error && detailError" class="primary-button" @click="loadDetail(slug)">重新加载</button>
    <RouterLink v-else class="primary-button" to="/discover">返回音乐列表</RouterLink>
  </main>
</template>

<style scoped>
.track-page {
  position: relative;
  min-height: 100vh;
  overflow: hidden;
  isolation: isolate;
}

.track-page__atmosphere {
  position: absolute;
  inset: 0 0 auto;
  z-index: 0;
  height: 920px;
  overflow: hidden;
  pointer-events: none;
}

.track-page__ambient {
  position: absolute;
  inset: -120px;
  background-position: center;
  background-size: cover;
  filter: blur(90px) brightness(0.42) saturate(1.2);
  opacity: var(--ambient-opacity);
  transform: scale(var(--ambient-scale));
  transition: opacity 120ms linear, transform 120ms linear;
  will-change: opacity, transform;
}

.track-page__atmosphere-light {
  position: absolute;
  inset: 0;
  z-index: 1;
  background:
    radial-gradient(ellipse at 18% 32%, color-mix(in srgb, var(--track-accent) 16%, transparent), transparent 54%),
    radial-gradient(ellipse at 82% 8%, color-mix(in srgb, var(--track-surface) 42%, transparent), transparent 62%);
}

.track-page__atmosphere::after {
  position: absolute;
  inset: 0;
  z-index: 2;
  content: '';
  background: linear-gradient(to bottom, rgb(11 11 13 / 12%) 0%, rgb(11 11 13 / 40%) 48%, var(--bg) 96%);
}

.track-ambient-enter-active,
.track-ambient-leave-active {
  transition: opacity 380ms var(--ease);
}

.track-ambient-enter-from,
.track-ambient-leave-to {
  opacity: 0;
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
  perspective: 1200px;
  isolation: isolate;
}

.track-hero__artwork-glow {
  position: absolute;
  inset: 10%;
  z-index: -1;
  background-position: center;
  background-size: cover;
  filter: blur(var(--artwork-glow-size)) saturate(1.25);
  opacity: var(--artwork-glow-opacity);
  transform: translateY(20px);
  transition: opacity 120ms linear, filter 120ms linear;
  pointer-events: none;
}

.track-hero__artwork-frame {
  position: relative;
  border-radius: var(--radius-lg);
  transform: perspective(1200px) rotateX(var(--tilt-x)) rotateY(var(--tilt-y)) scale(var(--artwork-scale));
  transform-style: preserve-3d;
  transition: transform 120ms linear;
  will-change: transform;
}

.track-hero__artwork {
  position: relative;
  display: block;
  width: 100%;
  aspect-ratio: 1;
  object-fit: cover;
  border: 1px solid rgb(255 255 255 / 12%);
  border-radius: var(--radius-lg);
  box-shadow: 0 35px 90px rgb(0 0 0 / 44%);
}

.artwork-enter-active,
.artwork-leave-active {
  transition: opacity 180ms var(--ease);
}

.artwork-enter-from,
.artwork-leave-to {
  opacity: 0;
}

.track-hero__catalogue {
  position: absolute;
  right: -12px;
  bottom: 24px;
  z-index: 2;
  padding: 8px 12px;
  color: rgb(255 255 255 / 72%);
  font-size: 10px;
  letter-spacing: 0.12em;
  background: rgb(10 10 12 / 56%);
  border: 1px solid rgb(255 255 255 / 14%);
  border-radius: var(--radius-full);
  backdrop-filter: blur(14px);
}

.track-hero__playing {
  position: absolute;
  bottom: 24px;
  left: 24px;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  min-height: 30px;
  padding: 0 11px;
  color: rgb(255 255 255 / 78%);
  font-size: 10px;
  background: rgb(10 10 12 / 48%);
  border: 1px solid rgb(255 255 255 / 14%);
  border-radius: var(--radius-full);
  backdrop-filter: blur(14px);
}

.track-info-enter-active,
.track-info-leave-active {
  transition: opacity 180ms var(--ease), transform 180ms var(--ease);
}

.track-info-enter-from {
  opacity: 0;
  transform: translateY(8px);
}

.track-info-leave-to {
  opacity: 0;
  transform: translateY(-4px);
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

@media (prefers-reduced-motion: reduce) {
  .track-page__ambient {
    transform: scale(1.06);
  }

  .track-hero__artwork-frame {
    transform: none;
  }
}
</style>
