<script setup lang="ts">
import { computed, ref, type CSSProperties } from 'vue'
import { ChevronLeft, ChevronRight, Pause, Play } from '@lucide/vue'
import { useCatalogStore } from '../../stores/catalog'
import { usePlayerStore } from '../../stores/player'

const props = defineProps<{ activeIndex: number }>()
const emit = defineEmits<{
  activate: [index: number]
  open: [slug: string]
}>()

const catalog = useCatalogStore()
const player = usePlayerStore()
const tracks = computed(() => catalog.tracks)
const activeTrack = computed(() => tracks.value[props.activeIndex] ?? tracks.value[0])
const pointerStart = ref<number | null>(null)

function hexToRgba(hex: string, alpha: number) {
  const value = hex.replace('#', '')
  const number = Number.parseInt(value, 16)
  return `rgba(${(number >> 16) & 255}, ${(number >> 8) & 255}, ${number & 255}, ${alpha})`
}

const audioStyle = computed<CSSProperties>(() => {
  const isActivePlaying = Boolean(player.currentTrack && activeTrack.value && player.currentTrack.id === activeTrack.value.id && player.isPlaying)
  const level = isActivePlaying ? player.audioLevel : 0
  return {
    '--audio-glow': `${28 + level * 54}px`,
    '--audio-glow-color': hexToRgba(activeTrack.value?.accent ?? '#75b7ff', 0.12 + level * 0.24),
    '--level-one': 0.35 + level * 0.65,
    '--level-two': 0.35 + level,
    '--level-three': 0.35 + level * 0.8,
  }
})

function relativeOffset(index: number) {
  if (!tracks.value.length) return 0
  let offset = index - props.activeIndex
  const half = tracks.value.length / 2
  if (offset > half) offset -= tracks.value.length
  if (offset < -half) offset += tracks.value.length
  return offset
}

function cardStyle(index: number): CSSProperties {
  const offset = relativeOffset(index)
  const distance = Math.abs(offset)
  return {
    zIndex: 20 - distance,
    opacity: distance === 0 ? 1 : distance === 1 ? 0.7 : 0.32,
    pointerEvents: distance > 1 ? 'none' : 'auto',
    transform: `translateX(-50%) translateX(calc(${offset} * var(--spread))) translateY(${distance * 22}px) translateZ(${-distance * 170}px) rotateY(${offset * -16}deg) scale(${1 - distance * 0.13})`,
  }
}

function activate(index: number) {
  if (!tracks.value.length) return
  emit('activate', (index + tracks.value.length) % tracks.value.length)
}

function step(direction: number) {
  activate(player.currentIndex + direction)
}

function handleCardClick(index: number) {
  const track = tracks.value[index]
  if (!track) return
  if (index === props.activeIndex) emit('open', track.slug)
  else activate(index)
}

function handlePointerDown(event: PointerEvent) {
  pointerStart.value = event.clientX
}

function handlePointerUp(event: PointerEvent) {
  if (pointerStart.value === null) return
  const distance = event.clientX - pointerStart.value
  pointerStart.value = null
  if (Math.abs(distance) < 45) return
  step(distance < 0 ? 1 : -1)
}
</script>

<template>
  <section v-if="activeTrack && tracks.length" class="coverflow" aria-label="精选音乐封面轮播" :style="audioStyle">
    <div
      class="coverflow__stage"
      tabindex="0"
      role="group"
      aria-roledescription="轮播"
      :aria-label="`${activeTrack.title}，第 ${activeIndex + 1} 首，共 ${tracks.length} 首。使用左右方向键切换。`"
      @keydown.left.prevent="step(-1)"
      @keydown.right.prevent="step(1)"
      @pointerdown="handlePointerDown"
      @pointerup="handlePointerUp"
      @pointercancel="pointerStart = null"
    >
      <div
        v-for="(track, index) in tracks"
        :key="track.id"
        v-show="Math.abs(relativeOffset(index)) <= 2"
        class="coverflow__card"
        :class="{
          'is-active': index === activeIndex,
          'is-playing': index === activeIndex && player.currentTrack?.id === track.id && player.isPlaying,
        }"
        :style="cardStyle(index)"
        :aria-hidden="index !== activeIndex"
        @click="handleCardClick(index)"
      >
        <img class="coverflow__image" :src="track.coverUrl" :alt="index === activeIndex ? `${track.title} 封面` : ''" draggable="false" />
        <span class="coverflow__shade" />
        <div v-if="index === activeIndex" class="coverflow__content">
          <span class="coverflow__count">{{ String(index + 1).padStart(2, '0') }} / {{ tracks.length }}</span>
          <span v-if="player.currentTrack?.id === track.id && player.isPlaying" class="coverflow__playing">
            <span class="coverflow__playing-bars" aria-hidden="true"><i /><i /><i /></span>
            正在播放
          </span>
          <div class="coverflow__meta">
            <p>{{ track.genres[0] }} · {{ track.moods[0] }}</p>
            <h2>{{ track.title }}</h2>
            <span>{{ track.artist }}</span>
          </div>
          <button
            class="coverflow__play"
            :aria-label="player.currentTrack?.id === track.id && player.isPlaying ? `暂停 ${track.title}` : `播放 ${track.title}`"
            @click.stop="player.playTrack(track)"
          >
            <Pause v-if="player.currentTrack?.id === track.id && player.isPlaying" :size="24" fill="currentColor" />
            <Play v-else :size="24" fill="currentColor" />
          </button>
        </div>
      </div>
    </div>

    <div class="coverflow__controls">
      <button class="icon-button" aria-label="上一张封面" @click="step(-1)"><ChevronLeft :size="20" /></button>
      <div class="coverflow__pagination" aria-label="选择歌曲">
        <button
          v-for="(track, index) in tracks"
          :key="track.id"
          :class="{ active: index === activeIndex }"
          :aria-label="`显示 ${track.title}`"
          :aria-current="index === activeIndex ? 'true' : undefined"
          @click="activate(index)"
        />
      </div>
      <button class="icon-button" aria-label="下一张封面" @click="step(1)"><ChevronRight :size="20" /></button>
    </div>
  </section>
</template>

<style scoped>
.coverflow {
  --card-size: clamp(310px, 35vw, 470px);
  --spread: clamp(235px, 25vw, 350px);
  width: 100%;
}

.coverflow__stage {
  position: relative;
  height: calc(var(--card-size) + 104px);
  outline: none;
  perspective: 1500px;
  transform-style: preserve-3d;
  touch-action: pan-y;
  user-select: none;
}

.coverflow__stage:focus-visible::after {
  position: absolute;
  inset: 0 10%;
  content: '';
  border: 1px solid rgb(64 156 255 / 55%);
  border-radius: var(--radius-lg);
  pointer-events: none;
}

.coverflow__card {
  position: absolute;
  top: 24px;
  left: 50%;
  overflow: hidden;
  width: var(--card-size);
  aspect-ratio: 1;
  cursor: pointer;
  background: var(--surface);
  border: 1px solid rgb(255 255 255 / 9%);
  border-radius: var(--radius-lg);
  box-shadow: 0 20px 60px rgb(0 0 0 / 30%);
  transform-style: preserve-3d;
  transition: transform 300ms var(--ease), opacity 300ms var(--ease), filter 300ms var(--ease);
  will-change: transform, opacity;
}

.coverflow__card:not(.is-active) {
  filter: brightness(0.68) saturate(0.8);
}

.coverflow__card.is-active {
  cursor: default;
  box-shadow: 0 32px 90px rgb(0 0 0 / 48%);
  transition: transform 300ms var(--ease), opacity 300ms var(--ease), filter 300ms var(--ease), box-shadow 180ms var(--ease);
}

.coverflow__card.is-active.is-playing {
  box-shadow: 0 32px 90px rgb(0 0 0 / 48%), 0 0 var(--audio-glow) var(--audio-glow-color);
}

.coverflow__image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  pointer-events: none;
}

.coverflow__shade {
  position: absolute;
  inset: 0;
  background: linear-gradient(to bottom, rgb(0 0 0 / 8%) 30%, transparent 48%, rgb(0 0 0 / 76%) 100%);
  opacity: 0;
}

.is-active .coverflow__shade {
  opacity: 1;
}

.coverflow__content {
  position: absolute;
  inset: 0;
  color: white;
  pointer-events: none;
}

.coverflow__count {
  position: absolute;
  top: 20px;
  left: 20px;
  padding: 7px 11px;
  font-size: 10px;
  font-variant-numeric: tabular-nums;
  letter-spacing: 0.08em;
  background: rgb(0 0 0 / 25%);
  border: 1px solid rgb(255 255 255 / 15%);
  border-radius: var(--radius-full);
  backdrop-filter: blur(12px);
}

.coverflow__playing {
  position: absolute;
  top: 20px;
  right: 20px;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  min-height: 29px;
  padding: 0 10px;
  color: rgb(255 255 255 / 82%);
  font-size: 10px;
  background: rgb(0 0 0 / 28%);
  border: 1px solid rgb(255 255 255 / 15%);
  border-radius: var(--radius-full);
  backdrop-filter: blur(12px);
}

.coverflow__playing-bars {
  display: flex;
  align-items: center;
  gap: 2px;
  height: 12px;
}

.coverflow__playing-bars i {
  width: 2px;
  height: 10px;
  background: currentColor;
  border-radius: var(--radius-full);
  transform-origin: center;
  transition: transform 90ms linear;
}

.coverflow__playing-bars i:nth-child(1) { transform: scaleY(var(--level-one)); }
.coverflow__playing-bars i:nth-child(2) { transform: scaleY(var(--level-two)); }
.coverflow__playing-bars i:nth-child(3) { transform: scaleY(var(--level-three)); }

.coverflow__meta {
  position: absolute;
  right: 86px;
  bottom: 26px;
  left: 26px;
  min-width: 0;
}

.coverflow__meta p {
  margin-bottom: 8px;
  color: rgb(255 255 255 / 68%);
  font-size: 10px;
  font-weight: 500;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.coverflow__meta h2 {
  display: -webkit-box;
  overflow: hidden;
  margin-bottom: 6px;
  font-size: clamp(24px, 2.6vw, 36px);
  font-weight: 600;
  letter-spacing: -0.045em;
  line-height: 1.08;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.coverflow__meta > span {
  color: rgb(255 255 255 / 72%);
  font-size: 13px;
}

.coverflow__play {
  position: absolute;
  right: 24px;
  bottom: 26px;
  display: grid;
  place-items: center;
  width: 54px;
  height: 54px;
  padding: 0;
  color: white;
  pointer-events: auto;
  background: rgb(20 20 22 / 45%);
  border: 1px solid rgb(255 255 255 / 24%);
  border-radius: 50%;
  backdrop-filter: blur(18px) saturate(140%);
  transition: background-color 150ms var(--ease), transform 150ms var(--ease);
}

.coverflow__play:hover {
  background: rgb(55 55 60 / 68%);
  transform: translateY(-2px);
}

.coverflow__play svg:not(.lucide-pause) {
  margin-left: 3px;
}

.coverflow__controls {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 22px;
  margin-top: -10px;
}

.coverflow__pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
}

.coverflow__pagination button {
  width: 20px;
  height: 20px;
  padding: 0;
  background: transparent;
  border-radius: 50%;
}

.coverflow__pagination button::after {
  display: block;
  width: 4px;
  height: 4px;
  margin: auto;
  content: '';
  background: #49494e;
  border-radius: 50%;
  transition: width 200ms var(--ease), background-color 200ms var(--ease), border-radius 200ms var(--ease);
}

.coverflow__pagination button:hover::after {
  background: var(--text-muted);
}

.coverflow__pagination button.active::after {
  width: 20px;
  background: var(--text-body);
  border-radius: var(--radius-full);
}

@media (max-width: 1279px) {
  .coverflow {
    --card-size: clamp(310px, 40vw, 420px);
    --spread: clamp(220px, 29vw, 300px);
  }
}

@media (min-width: 1280px) and (max-height: 1000px) {
  .coverflow {
    --card-size: clamp(380px, 30vw, 420px);
    --spread: clamp(280px, 23vw, 330px);
  }

  .coverflow__stage {
    height: calc(var(--card-size) + 84px);
  }
}

@media (min-width: 768px) and (max-width: 1279px) and (max-height: 950px) {
  .coverflow {
    --card-size: min(38vw, 360px);
    --spread: clamp(220px, 28vw, 280px);
  }

  .coverflow__stage {
    height: calc(var(--card-size) + 76px);
  }
}

@media (max-width: 767px) {
  .coverflow {
    --card-size: min(78vw, 360px);
    --spread: 68vw;
  }

  .coverflow__stage {
    height: calc(var(--card-size) + 76px);
  }

  .coverflow__card {
    top: 12px;
  }

  .coverflow__meta {
    right: 76px;
    bottom: 22px;
    left: 22px;
  }

  .coverflow__meta h2 {
    font-size: 26px;
  }

  .coverflow__play {
    right: 20px;
    bottom: 22px;
    width: 48px;
    height: 48px;
  }

  .coverflow__controls {
    margin-top: 0;
  }
}
@media (prefers-reduced-motion: reduce) {
  .coverflow__card.is-active.is-playing {
    box-shadow: 0 32px 90px rgb(0 0 0 / 48%);
  }

  .coverflow__playing-bars i {
    transform: scaleY(0.65);
  }
}
</style>
