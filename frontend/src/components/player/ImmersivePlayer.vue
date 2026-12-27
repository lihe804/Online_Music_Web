<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch, type CSSProperties } from 'vue'
import { Pause, Play, Repeat1, SkipBack, SkipForward, X } from '@lucide/vue'
import { formatTime, usePlayerStore } from '../../stores/player'
import { useUiStore } from '../../stores/ui'

const player = usePlayerStore()
const ui = useUiStore()
const canvas = ref<HTMLCanvasElement | null>(null)
let animationFrame = 0
let frequencyData: Uint8Array<ArrayBuffer> | null = null

const immersiveStyle = computed<CSSProperties>(() => {
  const level = player.isPlaying ? player.audioLevel : 0
  return {
    '--track-accent': player.currentTrack.accent,
    '--immersive-bg-scale': 1.12 + level * 0.025,
    '--artwork-scale': 1 + level * 0.012,
    '--artwork-glow': `${level * 60}px`,
  }
})

function hexToRgb(hex: string) {
  const value = hex.replace('#', '')
  const number = Number.parseInt(value, 16)
  return { r: (number >> 16) & 255, g: (number >> 8) & 255, b: number & 255 }
}

function draw() {
  const element = canvas.value
  if (!element || !ui.immersiveOpen) return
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

  const color = hexToRgb(player.currentTrack.accent)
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
      <section v-if="ui.immersiveOpen" class="immersive-player" :style="immersiveStyle" aria-label="沉浸式播放器">
        <div class="immersive-player__background" :style="{ backgroundImage: `url(${player.currentTrack.coverUrl})` }" />
        <div class="immersive-player__veil" />
        <canvas ref="canvas" class="immersive-player__canvas" aria-hidden="true" />

        <header class="immersive-player__header">
          <span>NOW PLAYING · SOUND EMOTION</span>
          <button class="icon-button" aria-label="关闭沉浸式播放" @click="ui.immersiveOpen = false"><X :size="23" /></button>
        </header>

        <div class="immersive-player__content">
          <div class="immersive-player__artwork-wrap">
            <img class="immersive-player__artwork" :src="player.currentTrack.coverUrl" :alt="`${player.currentTrack.title} 封面`" />
          </div>
          <div class="immersive-player__info">
            <p>{{ player.currentTrack.genres.join(' · ') }}</p>
            <h1>{{ player.currentTrack.title }}</h1>
            <h2>{{ player.currentTrack.artist }}</h2>
            <span>{{ player.currentTrack.album }}</span>
            <div class="immersive-player__moods" aria-label="歌曲情绪标签">
              <span v-for="mood in player.currentTrack.moods" :key="mood">{{ mood }}</span>
            </div>
          </div>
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
  grid-template-columns: minmax(280px, 440px) minmax(300px, 520px);
  align-items: center;
  justify-content: center;
  gap: clamp(48px, 7vw, 110px);
  min-height: calc(100dvh - 260px);
  padding: 20px 48px 90px;
}

.immersive-player__artwork-wrap {
  perspective: 1200px;
}

.immersive-player__artwork {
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
  margin-bottom: 18px;
  color: rgb(255 255 255 / 55%);
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.immersive-player__info h1 {
  margin-bottom: 18px;
  font-size: clamp(44px, 5.8vw, 82px);
  font-weight: 600;
  letter-spacing: -0.06em;
  line-height: 1.02;
}

.immersive-player__info h2 {
  margin-bottom: 10px;
  color: rgb(255 255 255 / 82%);
  font-size: 22px;
  font-weight: 400;
}

.immersive-player__info > span {
  color: rgb(255 255 255 / 46%);
  font-size: 14px;
}

.immersive-player__moods {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 22px;
}

.immersive-player__moods span {
  padding: 6px 10px;
  color: rgb(255 255 255 / 68%);
  font-size: 11px;
  background: rgb(255 255 255 / 6%);
  border: 1px solid rgb(255 255 255 / 10%);
  border-radius: var(--radius-full);
  backdrop-filter: blur(12px);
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

@media (max-width: 767px) {
  .immersive-player__header {
    height: 68px;
    padding: 0 16px;
  }

  .immersive-player__content {
    grid-template-columns: 1fr;
    align-content: center;
    gap: 28px;
    min-height: calc(100dvh - 210px);
    padding: 12px 36px 100px;
    text-align: center;
  }

  .immersive-player__artwork {
    width: min(68vw, 340px);
    margin: auto;
  }

  .immersive-player__info p {
    margin-bottom: 10px;
  }

  .immersive-player__info h1 {
    margin-bottom: 10px;
    font-size: 34px;
  }

  .immersive-player__info h2 {
    margin-bottom: 6px;
    font-size: 17px;
  }

  .immersive-player__info > span {
    font-size: 12px;
  }

  .immersive-player__moods {
    justify-content: center;
  }

  .immersive-player__controls {
    bottom: 18px;
  }
}
</style>
