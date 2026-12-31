<script setup lang="ts">
import { computed, type CSSProperties } from 'vue'
import { RouterLink } from 'vue-router'
import { Maximize2, Pause, Play, Repeat1, SkipBack, SkipForward, Volume2, VolumeX } from '@lucide/vue'
import { formatTime, usePlayerStore } from '../../stores/player'
import { useUiStore } from '../../stores/ui'

const player = usePlayerStore()
const ui = useUiStore()
const progressPercent = computed(() => `${Math.min(100, player.progress * 100)}%`)
const volumePercent = computed(() => `${player.volume * 100}%`)
const playbackStyle = computed<CSSProperties>(() => {
  const level = player.isPlaying ? player.audioLevel : 0
  return {
    '--track-accent': player.currentTrack?.accent ?? '#75b7ff',
    '--player-aura-opacity': level > 0 ? 0.06 + level * 0.16 : 0,
    '--player-aura-scale': 0.98 + level * 0.05,
    '--player-cover-glow': `${8 + level * 20}px`,
    '--level-one': 0.35 + level * 0.65,
    '--level-two': 0.35 + level,
    '--level-three': 0.35 + level * 0.8,
  }
})

function handleSeek(event: Event) {
  player.seek(Number((event.target as HTMLInputElement).value))
}

function handleVolume(event: Event) {
  player.setVolume(Number((event.target as HTMLInputElement).value))
}
</script>

<template>
  <section v-if="player.currentTrack" class="player-shell" :class="{ 'is-playing': player.isPlaying }" :style="playbackStyle" aria-label="音乐播放器">
    <div class="player-shell__aura" aria-hidden="true" />
    <div class="player-bar">
      <div class="now-playing">
        <RouterLink :to="`/tracks/${player.currentTrack?.slug}`" class="now-playing__cover" aria-label="查看当前歌曲">
          <img :src="player.currentTrack?.coverUrl" alt="" />
        </RouterLink>
        <div class="now-playing__text">
          <strong>{{ player.currentTrack?.title }}</strong>
          <span>{{ player.currentTrack?.artist }}</span>
        </div>
        <span v-if="player.isPlaying" class="now-playing__live" aria-label="正在播放">
          <i /><i /><i />
        </span>
      </div>

      <div class="transport">
        <div class="transport__buttons">
          <button class="icon-button transport__skip" aria-label="上一首" @click="player.previous()"><SkipBack :size="17" fill="currentColor" /></button>
          <button class="transport__play" :aria-label="player.isPlaying ? '暂停' : '播放'" :title="player.error || undefined" @click="player.toggle()">
            <span v-if="player.isLoading" class="loading-spinner" aria-label="正在加载" />
            <Pause v-else-if="player.isPlaying" :size="19" fill="currentColor" />
            <Play v-else :size="19" fill="currentColor" />
          </button>
          <button class="icon-button transport__skip" aria-label="下一首" @click="player.next()"><SkipForward :size="17" fill="currentColor" /></button>
          <button
            class="icon-button transport__repeat"
            :class="{ 'is-active': player.repeatOne }"
            :aria-label="player.repeatOne ? '关闭单曲循环' : '开启单曲循环'"
            :aria-pressed="player.repeatOne"
            :title="player.repeatOne ? '单曲循环已开启' : '开启单曲循环'"
            @click="player.toggleRepeatOne()"
          >
            <Repeat1 :size="16" />
          </button>
        </div>
        <div class="timeline">
          <span>{{ formatTime(player.currentTime) }}</span>
          <input
            class="range timeline__range"
            type="range"
            min="0"
            max="1"
            step="0.001"
            :value="player.progress"
            :style="{ '--range-progress': progressPercent }"
            aria-label="播放进度"
            @input="handleSeek"
          />
          <span>{{ formatTime(player.duration) }}</span>
        </div>
      </div>

      <div class="player-actions">
        <button class="icon-button" :aria-label="player.volume === 0 ? '取消静音' : '静音'" @click="player.toggleMute()">
          <VolumeX v-if="player.volume === 0" :size="18" />
          <Volume2 v-else :size="18" />
        </button>
        <input
          class="range volume-range"
          type="range"
          min="0"
          max="1"
          step="0.01"
          :value="player.volume"
          :style="{ '--range-progress': volumePercent }"
          aria-label="音量"
          @input="handleVolume"
        />
        <button class="icon-button" aria-label="打开沉浸式播放" @click="ui.immersiveOpen = true"><Maximize2 :size="17" /></button>
      </div>
    </div>
    <input
      class="mobile-progress"
      type="range"
      min="0"
      max="1"
      step="0.001"
      :value="player.progress"
      aria-label="播放进度"
      @input="handleSeek"
    />
  </section>
</template>

<style scoped>
.player-shell {
  position: fixed;
  right: 22px;
  bottom: max(16px, env(safe-area-inset-bottom));
  left: calc(var(--sidebar-width) + 22px);
  z-index: 300;
  max-width: 1180px;
  margin: auto;
  transition: left 240ms var(--ease);
}

.player-shell__aura {
  position: absolute;
  inset: -52px 9% -34px;
  z-index: -1;
  pointer-events: none;
  background: radial-gradient(ellipse at center, var(--track-accent), transparent 68%);
  filter: blur(34px);
  opacity: var(--player-aura-opacity);
  transform: scale(var(--player-aura-scale));
  transition: opacity 180ms var(--ease);
}

.player-bar {
  display: grid;
  grid-template-columns: minmax(180px, 0.85fr) minmax(340px, 1.5fr) minmax(180px, 0.85fr);
  align-items: center;
  gap: 24px;
  min-height: var(--player-height);
  padding: 10px 16px;
  background: rgb(28 28 31 / 72%);
  border: 1px solid rgb(255 255 255 / 10%);
  border-radius: var(--radius-lg);
  box-shadow: 0 12px 40px rgb(0 0 0 / 24%);
  backdrop-filter: blur(28px) saturate(150%);
}

.now-playing {
  display: flex;
  align-items: center;
  gap: 11px;
  min-width: 0;
}

.now-playing__cover {
  flex: none;
  overflow: hidden;
  width: 52px;
  height: 52px;
  border-radius: var(--radius-md);
  transition: box-shadow 120ms linear;
}

.player-shell.is-playing .now-playing__cover {
  box-shadow: 0 0 var(--player-cover-glow) color-mix(in srgb, var(--track-accent) 38%, transparent);
}

.now-playing__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.now-playing__text {
  display: grid;
  flex: 1;
  gap: 5px;
  min-width: 0;
}

.now-playing__text strong,
.now-playing__text span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.now-playing__text strong {
  color: var(--text-body);
  font-size: 13px;
  font-weight: 500;
}

.now-playing__text span {
  color: var(--text-muted);
  font-size: 11px;
}

.now-playing__live {
  display: flex;
  align-items: center;
  flex: none;
  gap: 2px;
  height: 14px;
  color: var(--track-accent);
}

.now-playing__live i {
  width: 2px;
  height: 12px;
  background: currentColor;
  border-radius: var(--radius-full);
  transition: transform 90ms linear;
}

.now-playing__live i:nth-child(1) { transform: scaleY(var(--level-one)); }
.now-playing__live i:nth-child(2) { transform: scaleY(var(--level-two)); }
.now-playing__live i:nth-child(3) { transform: scaleY(var(--level-three)); }

.transport {
  display: grid;
  gap: 5px;
}

.transport__buttons {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
}

.transport__buttons .icon-button {
  width: 32px;
  height: 28px;
}

.transport__repeat {
  color: var(--text-muted);
  border-radius: var(--radius-md);
}

.transport__repeat.is-active {
  color: var(--track-accent);
  background: rgb(255 255 255 / 8%);
}

.transport__play {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  padding: 0;
  color: var(--text);
  background: transparent;
  border-radius: 50%;
}

.transport__play svg:not(.lucide-pause) {
  margin-left: 2px;
}

.loading-spinner {
  width: 16px;
  height: 16px;
  border: 2px solid rgb(255 255 255 / 25%);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 700ms linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.timeline {
  display: grid;
  grid-template-columns: 30px 1fr 30px;
  align-items: center;
  gap: 8px;
  color: var(--text-muted);
  font-size: 9px;
  font-variant-numeric: tabular-nums;
}

.timeline > span:last-child {
  text-align: right;
}

.range {
  --range-progress: 0%;
  width: 100%;
  height: 14px;
  margin: 0;
  padding: 0;
  cursor: pointer;
  appearance: none;
  background: transparent;
}

.range::-webkit-slider-runnable-track {
  height: 3px;
  background: linear-gradient(to right, var(--text-body) var(--range-progress), rgb(255 255 255 / 16%) var(--range-progress));
  border-radius: var(--radius-full);
}

.range::-moz-range-track {
  height: 3px;
  background: linear-gradient(to right, var(--text-body) var(--range-progress), rgb(255 255 255 / 16%) var(--range-progress));
  border-radius: var(--radius-full);
}

.range::-webkit-slider-thumb {
  width: 9px;
  height: 9px;
  margin-top: -3px;
  appearance: none;
  background: var(--text);
  border: 0;
  border-radius: 50%;
  opacity: 0;
  transition: opacity 150ms var(--ease);
}

.range::-moz-range-thumb {
  width: 9px;
  height: 9px;
  background: var(--text);
  border: 0;
  border-radius: 50%;
  opacity: 0;
}

.range:hover::-webkit-slider-thumb,
.range:focus-visible::-webkit-slider-thumb,
.range:hover::-moz-range-thumb,
.range:focus-visible::-moz-range-thumb {
  opacity: 1;
}

.player-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 4px;
}

.player-actions .icon-button {
  width: 36px;
  height: 36px;
}

.volume-range {
  width: 74px;
}

.mobile-progress {
  display: none;
}

@media (max-width: 1279px) {
  .player-bar {
    grid-template-columns: minmax(160px, 0.8fr) minmax(300px, 1.5fr) auto;
    gap: 12px;
  }

  .volume-range {
    display: none;
  }
}

@media (max-width: 767px) {
  .player-shell {
    right: 12px;
    bottom: max(10px, env(safe-area-inset-bottom));
    left: 12px;
    overflow: hidden;
    border-radius: var(--radius-lg);
  }

  .player-bar {
    grid-template-columns: minmax(0, 1fr) auto;
    min-height: 68px;
    padding: 8px 10px;
    border-radius: var(--radius-lg) var(--radius-lg) 0 0;
  }

  .now-playing__cover {
    width: 48px;
    height: 48px;
  }

  .now-playing__live,
  .timeline,
  .transport__skip:first-child,
  .player-actions > .icon-button:first-child {
    display: none;
  }

  .transport {
    display: block;
  }

  .transport__buttons {
    gap: 4px;
  }

  .transport__buttons .icon-button {
    width: 36px;
    height: 40px;
  }

  .transport__repeat {
    display: inline-grid;
  }

  .transport__play {
    width: 40px;
    height: 40px;
  }

  .player-actions {
    display: none;
  }

  .mobile-progress {
    position: absolute;
    right: 0;
    bottom: 0;
    left: 0;
    display: block;
    width: 100%;
    height: 3px;
    margin: 0;
    appearance: none;
    background: rgb(255 255 255 / 12%);
  }

  .mobile-progress::-webkit-slider-thumb {
    width: 0;
    height: 0;
    appearance: none;
  }
}
@media (max-width: 767px) {
  .player-shell__aura {
    display: none;
  }
}

@media (prefers-reduced-motion: reduce) {
  .player-shell__aura {
    display: none;
  }

  .player-shell.is-playing .now-playing__cover {
    box-shadow: none;
  }

  .now-playing__live i {
    transform: scaleY(0.65);
  }
}
</style>
