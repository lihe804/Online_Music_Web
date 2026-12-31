<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onBeforeUpdate, onMounted, ref, watch, type CSSProperties } from 'vue'
import { Pause, Play, Repeat1, SkipBack, SkipForward, X } from '@lucide/vue'
import { formatTime, usePlayerStore } from '../../stores/player'
import { useLyricsStore } from '../../stores/lyrics'
import { useUiStore } from '../../stores/ui'

const player = usePlayerStore()
const lyricsStore = useLyricsStore()
const ui = useUiStore()
const canvas = ref<HTMLCanvasElement | null>(null)
const lyricListRef = ref<HTMLElement | null>(null)
const lineRefs = ref<HTMLElement[]>([])
const mobileLyricsOpen = ref(false)
let animationFrame = 0
let frequencyData: Uint8Array<ArrayBuffer> | null = null

const immersiveStyle = computed<CSSProperties>(() => {
  const level = player.isPlaying ? player.audioLevel : 0
  return {
    '--track-accent': player.currentTrack?.accent ?? '#75b7ff',
    '--immersive-bg-scale': 1.12 + level * 0.025,
    '--artwork-scale': 1 + level * 0.012,
    '--artwork-glow': `${level * 60}px`,
  }
})

const currentSlug = computed(() => player.currentTrack?.slug ?? '')
const lyricData = computed(() => (currentSlug.value ? lyricsStore.bySlug[currentSlug.value] : undefined))
const isInstrumental = computed(() => Boolean(player.currentTrack?.instrumental || lyricData.value?.instrumental))
const lyricLines = computed(() => (isInstrumental.value ? [] : lyricData.value?.lines ?? []))
const lyricLoading = computed(() => Boolean(currentSlug.value && lyricsStore.loadingSlugs[currentSlug.value]))
const lyricError = computed(() => (currentSlug.value ? lyricsStore.errors[currentSlug.value] : ''))

const activeLineIndex = computed(() => {
  const nowMs = player.currentTime * 1000
  const lines = lyricLines.value
  let active = -1
  for (let index = 0; index < lines.length; index += 1) {
    const timeMs = lines[index]!.timeMs
    if (timeMs !== null && timeMs <= nowMs) active = index
    else if (timeMs !== null) break
  }
  return active
})

function setLineRef(el: unknown, index: number) {
  if (el instanceof HTMLElement) lineRefs.value[index] = el
}

onBeforeUpdate(() => {
  lineRefs.value = []
})

function scrollToLine(index: number, smooth = true) {
  const list = lyricListRef.value
  const item = lineRefs.value[index]
  if (!list || !item) return
  const top = item.offsetTop - list.clientHeight / 2 + item.offsetHeight / 2
  list.scrollTo({ top: Math.max(0, top), behavior: smooth ? 'smooth' : 'auto' })
}

watch(activeLineIndex, (index) => {
  if (index >= 0) scrollToLine(index, true)
})

watch(() => [ui.immersiveOpen, currentSlug.value] as const, ([open, slug]) => {
  mobileLyricsOpen.value = false
  if (!open || !slug || player.currentTrack?.instrumental) return
  void lyricsStore.fetchLyric(slug).then(() => {
    void nextTick(() => {
      const idx = activeLineIndex.value
      if (idx >= 0) scrollToLine(idx, false)
    })
  })
}, { immediate: true })

function seekToLine(timeMs: number | null) {
  if (timeMs === null) return
  player.seekSeconds(timeMs / 1000)
}

function hexToRgb(hex: string) {
  const value = hex.replace('#', '')
  const number = Number.parseInt(value, 16)
  return { r: (number >> 16) & 255, g: (number >> 8) & 255, b: number & 255 }
}

function draw() {
  const element = canvas.value
  if (!element || !ui.immersiveOpen || !player.currentTrack) return
  const context = element.getContext('2d')
  if (!context) return
  const ratio = Math.min(window.devicePixelRatio || 1, 2)
  const width = element.clientWidth
  const height = element.clientHeight
  if (element.width !== width * ratio || element.height !== height * ratio) {
    element.width = width * ratio
    element.height = height * ratio
  }
  context.setTransform(ratio, 0, 0, ratio, 0, 0)
  context.clearRect(0, 0, width, height)

  const analyser = player.getAnalyser()
  if (analyser) {
    if (!frequencyData || frequencyData.length !== analyser.frequencyBinCount) {
      frequencyData = new Uint8Array(new ArrayBuffer(analyser.frequencyBinCount))
    }
    analyser.getByteFrequencyData(frequencyData)
  }

  const color = hexToRgb(player.currentTrack?.accent ?? '#75b7ff')
  const bars = 72
  const gap = 4
  const barWidth = Math.max(2, (width - gap * (bars - 1)) / bars)
  const baseline = height * 0.86
  const maxHeight = height * 0.22
  for (let index = 0; index < bars; index += 1) {
    const sourceIndex = Math.floor((index / bars) * (frequencyData?.length ?? bars) * 0.72)
    const level = frequencyData ? frequencyData[sourceIndex]! / 255 : 0.035
    const shaped = Math.pow(level, 1.45)
    const barHeight = Math.max(2, shaped * maxHeight)
    const x = index * (barWidth + gap)
    const gradient = context.createLinearGradient(0, baseline - barHeight, 0, baseline + barHeight)
    gradient.addColorStop(0, `rgba(${color.r}, ${color.g}, ${color.b}, 0)`)
    gradient.addColorStop(0.5, `rgba(${color.r}, ${color.g}, ${color.b}, ${0.15 + shaped * 0.6})`)
    gradient.addColorStop(1, `rgba(${color.r}, ${color.g}, ${color.b}, 0)`)
    context.fillStyle = gradient
    context.fillRect(x, baseline - barHeight, barWidth, barHeight * 2)
  }
  animationFrame = requestAnimationFrame(draw)
}

watch(() => ui.immersiveOpen, (open) => {
  cancelAnimationFrame(animationFrame)
  if (open) animationFrame = requestAnimationFrame(draw)
})

onMounted(() => {
  if (ui.immersiveOpen) animationFrame = requestAnimationFrame(draw)
})

onBeforeUnmount(() => cancelAnimationFrame(animationFrame))
</script>

<template>
  <Teleport to="body">
    <Transition name="immersive">
      <section v-if="ui.immersiveOpen && player.currentTrack" class="immersive-player" :style="immersiveStyle" aria-label="沉浸式播放器">
        <div class="immersive-player__background" :style="{ backgroundImage: `url(${player.currentTrack?.coverUrl})` }" />
        <div class="immersive-player__veil" />
        <canvas ref="canvas" class="immersive-player__canvas" aria-hidden="true" />

        <header class="immersive-player__header">
          <span>NOW PLAYING · SOUND EMOTION</span>
          <button class="icon-button" aria-label="关闭沉浸式播放" @click="ui.immersiveOpen = false"><X :size="23" /></button>
        </header>

        <div class="immersive-player__content">
          <div class="immersive-player__stage">
            <div class="immersive-player__artwork-wrap" :class="{ 'is-hidden-mobile': mobileLyricsOpen }">
              <img class="immersive-player__artwork" :src="player.currentTrack?.coverUrl" :alt="`${player.currentTrack?.title} 封面`" />
            </div>
            <div class="immersive-player__info">
              <p>{{ player.currentTrack?.genres.join(' · ') }}</p>
              <h1>{{ player.currentTrack?.title }}</h1>
              <h2>{{ player.currentTrack?.artist }}</h2>
              <span v-if="player.currentTrack?.album">{{ player.currentTrack.album }}</span>
              <div class="immersive-player__moods" aria-label="歌曲情绪标签">
                <span v-for="mood in player.currentTrack?.moods" :key="mood">{{ mood }}</span>
                <button
                  type="button"
                  class="immersive-player__lyric-toggle"
                  :aria-expanded="mobileLyricsOpen"
                  @click="mobileLyricsOpen = !mobileLyricsOpen"
                >
                  {{ mobileLyricsOpen ? '封面' : '歌词' }}
                </button>
              </div>
            </div>
          </div>

          <section
            class="immersive-player__lyrics"
            :class="{ 'is-mobile-open': mobileLyricsOpen }"
            aria-label="歌词"
            data-testid="immersive-lyrics"
          >
            <div
              v-if="isInstrumental"
              class="immersive-player__lyric-state"
              data-testid="lyric-instrumental"
            >
              <p>纯音乐 · 请欣赏</p>
            </div>

            <div
              v-else-if="lyricLoading && !lyricData"
              class="immersive-player__lyric-state"
              data-testid="lyric-loading"
            >
              <p class="is-muted">歌词加载中…</p>
            </div>

            <div
              v-else-if="lyricError && !lyricData"
              class="immersive-player__lyric-state"
              data-testid="lyric-error"
            >
              <p class="is-muted">{{ lyricError || '歌词暂时不可用' }}</p>
              <button type="button" class="immersive-player__lyric-retry" @click="lyricsStore.fetchLyric(currentSlug, true)">重试</button>
            </div>

            <div
              v-else-if="!lyricLines.length"
              class="immersive-player__lyric-state"
              data-testid="lyric-empty"
            >
              <p class="is-muted">暂无歌词</p>
            </div>

            <div
              v-else
              ref="lyricListRef"
              class="immersive-player__lyric-scroll"
              data-testid="lyric-scroll"
            >
              <template v-for="(line, index) in lyricLines" :key="`${line.timeMs ?? 'p'}-${index}`">
                <div
                  v-if="!line.text"
                  :ref="(el) => setLineRef(el, index)"
                  class="immersive-player__lyric-gap"
                  aria-hidden="true"
                />
                <button
                  v-else
                  :ref="(el) => setLineRef(el, index)"
                  type="button"
                  class="immersive-lyric"
                  :class="{ 'is-active': index === activeLineIndex }"
                  :data-time-ms="line.timeMs ?? undefined"
                  :aria-current="index === activeLineIndex ? 'true' : undefined"
                  @click="seekToLine(line.timeMs)"
                >
                  <span class="immersive-lyric__primary">{{ line.text }}</span>
                  <span v-if="line.translation" class="immersive-lyric__translation">{{ line.translation }}</span>
                </button>
              </template>
            </div>
          </section>
        </div>

        <footer class="immersive-player__controls">
          <div class="immersive-player__time">
            <span>{{ formatTime(player.currentTime) }}</span>
            <div><i :style="{ width: `${player.progress * 100}%` }" /></div>
            <span>{{ formatTime(player.duration) }}</span>
          </div>
          <div class="immersive-player__buttons">
            <button
              class="icon-button"
              :class="{ 'is-repeat-active': player.repeatOne }"
              :aria-label="player.repeatOne ? '关闭单曲循环' : '开启单曲循环'"
              :aria-pressed="player.repeatOne"
              title="单曲循环"
              @click="player.toggleRepeatOne()"
            >
              <Repeat1 :size="20" />
            </button>
            <button class="icon-button" aria-label="上一首" @click="player.previous()"><SkipBack :size="22" fill="currentColor" /></button>
            <button class="immersive-player__play" :aria-label="player.isPlaying ? '暂停' : '播放'" @click="player.toggle()">
              <Pause v-if="player.isPlaying" :size="25" fill="currentColor" />
              <Play v-else :size="25" fill="currentColor" />
            </button>
            <button class="icon-button" aria-label="下一首" @click="player.next()"><SkipForward :size="22" fill="currentColor" /></button>
          </div>
        </footer>
      </section>
    </Transition>
  </Teleport>
</template>

<style scoped>
.immersive-player {
  position: fixed;
  inset: 0;
  z-index: 1100;
  overflow: hidden;
  background: #09090b;
}

.immersive-player__background {
  position: absolute;
  inset: -70px;
  background-position: center;
  background-size: cover;
  filter: blur(70px) brightness(0.38) saturate(1.25);
  transform: scale(var(--immersive-bg-scale));
  transition: transform 140ms linear;
}

.immersive-player__veil {
  position: absolute;
  inset: 0;
  background: radial-gradient(circle at 50% 45%, transparent, rgb(5 5 7 / 58%) 78%), linear-gradient(to bottom, rgb(5 5 7 / 18%), rgb(5 5 7 / 74%));
}

.immersive-player__canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}

.immersive-player__header {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 84px;
  padding: 0 32px;
}

.immersive-player__header > span {
  color: rgb(255 255 255 / 58%);
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.16em;
}

.immersive-player__header .icon-button {
  color: white;
  background: rgb(255 255 255 / 8%);
}

.immersive-player__content {
  position: relative;
  z-index: 2;
  display: grid;
  grid-template-columns: minmax(260px, 340px) minmax(320px, 580px);
  align-items: center;
  justify-content: center;
  gap: clamp(56px, 8vw, 120px);
  min-height: calc(100dvh - 240px);
  padding: 12px 48px 170px;
}

.immersive-player__stage {
  display: flex;
  flex-direction: column;
  gap: 26px;
  min-width: 0;
}

.immersive-player__artwork-wrap {
  width: min(100%, 35dvh, 320px);
  perspective: 1200px;
}

.immersive-player__artwork {
  display: block;
  width: 100%;
  aspect-ratio: 1;
  object-fit: cover;
  border: 1px solid rgb(255 255 255 / 16%);
  border-radius: var(--radius-lg);
  box-shadow: 0 45px 100px rgb(0 0 0 / 48%), 0 0 var(--artwork-glow) color-mix(in srgb, var(--track-accent) 28%, transparent);
  transform: scale(var(--artwork-scale));
  transition: transform 120ms linear, box-shadow 120ms linear;
}

.immersive-player__info p {
  margin-bottom: 12px;
  color: rgb(255 255 255 / 55%);
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.immersive-player__info h1 {
  margin-bottom: 10px;
  font-size: clamp(28px, 2.6vw, 38px);
  font-weight: 600;
  letter-spacing: -0.04em;
  line-height: 1.08;
}

.immersive-player__info h2 {
  margin-bottom: 8px;
  color: rgb(255 255 255 / 82%);
  font-size: 18px;
  font-weight: 400;
}

.immersive-player__info > span {
  color: rgb(255 255 255 / 46%);
  font-size: 13px;
}

.immersive-player__moods {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 18px;
}

.immersive-player__moods span {
  padding: 5px 10px;
  color: rgb(255 255 255 / 68%);
  font-size: 11px;
  background: rgb(255 255 255 / 6%);
  border: 1px solid rgb(255 255 255 / 10%);
  border-radius: var(--radius-full);
  backdrop-filter: blur(12px);
}

.immersive-player__lyric-toggle {
  display: none;
  padding: 5px 12px;
  color: rgb(255 255 255 / 82%);
  font-size: 11px;
  background: rgb(255 255 255 / 10%);
  border: 1px solid rgb(255 255 255 / 18%);
  border-radius: var(--radius-full);
  cursor: pointer;
}

.immersive-player__lyrics {
  display: flex;
  align-items: center;
  width: 100%;
  height: min(54dvh, 520px);
  min-height: 240px;
}

.immersive-player__lyric-scroll {
  position: relative;
  width: 100%;
  max-height: 100%;
  padding: 180px 8px 180px 0;
  overflow-y: auto;
  scrollbar-width: none;
  mask-image: linear-gradient(to bottom, transparent 0%, #000 15%, #000 84%, transparent 100%);
  -webkit-mask-image: linear-gradient(to bottom, transparent 0%, #000 15%, #000 84%, transparent 100%);
}

.immersive-player__lyric-scroll::-webkit-scrollbar {
  display: none;
}

.immersive-lyric {
  display: block;
  width: 100%;
  padding: 11px 0;
  text-align: left;
  background: transparent;
  border: 0;
  cursor: pointer;
}

.immersive-lyric__primary {
  display: block;
  color: rgb(255 255 255 / 34%);
  font-size: clamp(18px, 1.65vw, 24px);
  font-weight: 500;
  letter-spacing: 0.01em;
  line-height: 1.45;
  transition: color 260ms var(--ease), text-shadow 260ms var(--ease);
}

.immersive-lyric__translation {
  display: block;
  margin-top: 5px;
  color: rgb(255 255 255 / 26%);
  font-size: 14px;
  line-height: 1.5;
  transition: color 260ms var(--ease);
}

.immersive-lyric:hover .immersive-lyric__primary {
  color: rgb(255 255 255 / 68%);
}

.immersive-lyric.is-active .immersive-lyric__primary {
  color: #ffffff;
  text-shadow: 0 0 28px color-mix(in srgb, var(--track-accent) 32%, transparent);
}

.immersive-lyric.is-active .immersive-lyric__translation {
  color: rgb(255 255 255 / 72%);
}

.immersive-player__lyric-gap {
  height: 26px;
}

.immersive-player__lyric-state {
  width: 100%;
  text-align: left;
}

.immersive-player__lyric-state p {
  margin: 0;
  color: rgb(255 255 255 / 80%);
  font-size: clamp(20px, 1.9vw, 26px);
  font-weight: 400;
  letter-spacing: 0.14em;
}

.immersive-player__lyric-state p.is-muted {
  color: rgb(255 255 255 / 44%);
  font-size: 15px;
  letter-spacing: 0.06em;
}

.immersive-player__lyric-retry {
  margin-top: 16px;
  padding: 6px 14px;
  color: rgb(255 255 255 / 80%);
  font-size: 12px;
  background: rgb(255 255 255 / 8%);
  border: 1px solid rgb(255 255 255 / 16%);
  border-radius: var(--radius-full);
  cursor: pointer;
}

.immersive-player__controls {
  position: absolute;
  right: 0;
  bottom: 26px;
  left: 0;
  z-index: 3;
  display: grid;
  justify-items: center;
  gap: 10px;
}

.immersive-player__time {
  display: grid;
  grid-template-columns: 36px minmax(220px, 420px) 36px;
  align-items: center;
  gap: 12px;
  width: min(90%, 520px);
  color: rgb(255 255 255 / 55%);
  font-size: 10px;
  font-variant-numeric: tabular-nums;
}

.immersive-player__time > div {
  overflow: hidden;
  height: 2px;
  background: rgb(255 255 255 / 18%);
  border-radius: 2px;
}

.immersive-player__time i {
  display: block;
  height: 100%;
  background: rgb(255 255 255 / 75%);
}

.immersive-player__buttons {
  display: flex;
  align-items: center;
  gap: 22px;
}

.immersive-player__buttons .icon-button {
  color: white;
}

.immersive-player__buttons .icon-button.is-repeat-active {
  color: var(--track-accent);
  background: rgb(255 255 255 / 12%);
}

.immersive-player__play {
  display: grid;
  place-items: center;
  width: 58px;
  height: 58px;
  padding: 0;
  color: #111;
  background: white;
  border-radius: 50%;
}

.immersive-player__play svg:not(.lucide-pause) {
  margin-left: 3px;
}

.immersive-enter-active,
.immersive-leave-active {
  transition: opacity 300ms var(--ease);
}

.immersive-enter-active .immersive-player__content,
.immersive-leave-active .immersive-player__content {
  transition: transform 300ms var(--ease), opacity 300ms var(--ease);
}

.immersive-enter-from,
.immersive-leave-to,
.immersive-enter-from .immersive-player__content,
.immersive-leave-to .immersive-player__content {
  opacity: 0;
}

.immersive-enter-from .immersive-player__content,
.immersive-leave-to .immersive-player__content {
  transform: translateY(18px) scale(0.985);
}

@media (prefers-reduced-motion: reduce) {
  .immersive-player__background {
    transform: scale(1.12);
  }

  .immersive-player__artwork {
    box-shadow: 0 45px 100px rgb(0 0 0 / 48%);
    transform: none;
  }
}

@media (max-width: 959px) {
  .immersive-player__header {
    height: 68px;
    padding: 0 16px;
  }

  .immersive-player__content {
    grid-template-columns: 1fr;
    align-content: center;
    gap: 22px;
    min-height: calc(100dvh - 200px);
    padding: 10px 28px 128px;
    text-align: center;
  }

  .immersive-player__stage {
    align-items: center;
    gap: 16px;
  }

  .immersive-player__artwork {
    width: min(48vw, 220px);
    margin: auto;
  }

  .immersive-player__artwork-wrap {
    width: auto;
  }

  .immersive-player__artwork-wrap.is-hidden-mobile {
    display: none;
  }

  .immersive-player__info p {
    margin-bottom: 6px;
    font-size: 10px;
  }

  .immersive-player__info h1 {
    margin-bottom: 6px;
    font-size: 26px;
  }

  .immersive-player__info h2 {
    margin-bottom: 4px;
    font-size: 16px;
  }

  .immersive-player__info > span {
    font-size: 12px;
  }

  .immersive-player__moods {
    justify-content: center;
    margin-top: 12px;
  }

  .immersive-player__lyric-toggle {
    display: inline-block;
  }

  .immersive-player__lyrics {
    display: none;
    height: min(34dvh, 320px);
    min-height: 180px;
    text-align: left;
  }

  .immersive-player__lyrics.is-mobile-open {
    display: flex;
  }

  .immersive-player__lyric-state {
    text-align: center;
  }

  .immersive-player__controls {
    bottom: 18px;
  }
}
</style>
