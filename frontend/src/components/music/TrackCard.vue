<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { Pause, Play } from '@lucide/vue'
import type { Track } from '../../types/music'
import { usePlayerStore } from '../../stores/player'

const props = defineProps<{
  track: Track
  index: number
}>()

const player = usePlayerStore()
const isCurrent = computed(() => player.currentTrack?.id === props.track.id)
const isPlaying = computed(() => isCurrent.value && player.isPlaying)
</script>

<template>
  <article class="track-card" :class="{ 'is-playing': isPlaying }">
    <RouterLink :to="`/tracks/${track.slug}`" class="track-card__cover" :aria-label="`查看 ${track.title} 歌曲详情`">
      <img :src="track.coverUrl" :alt="`${track.title} — ${track.artist} 专辑封面`" loading="lazy" />
      <span class="track-card__number">{{ String(index + 1).padStart(2, '0') }}</span>
      <span v-if="isPlaying" class="playing-bars" aria-label="正在播放">
        <i /><i /><i />
      </span>
      <button
        class="track-card__play"
        :aria-label="isPlaying ? `暂停 ${track.title}` : `播放 ${track.title}`"
        @click.prevent.stop="player.playTrack(track)"
      >
        <Pause v-if="isPlaying" :size="19" fill="currentColor" />
        <Play v-else :size="19" fill="currentColor" />
      </button>
    </RouterLink>
    <RouterLink class="track-card__info" :to="`/tracks/${track.slug}`">
      <h3>{{ track.title }}</h3>
      <p>{{ track.artist }}</p>
      <span>{{ track.genres.join(' · ') }}</span>
    </RouterLink>
  </article>
</template>

<style scoped>
.track-card {
  min-width: 0;
}

.track-card__cover {
  position: relative;
  display: block;
  overflow: hidden;
  aspect-ratio: 1;
  background: var(--surface-raised);
  border: 1px solid rgb(255 255 255 / 6%);
  border-radius: var(--radius-md);
  isolation: isolate;
}

.track-card__cover::after {
  position: absolute;
  inset: 0;
  z-index: 1;
  content: '';
  background: linear-gradient(to bottom, transparent 55%, rgb(0 0 0 / 45%));
  opacity: 0;
  transition: opacity 200ms var(--ease);
}

.track-card__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 300ms var(--ease), filter 200ms var(--ease);
}

.track-card:hover .track-card__cover img {
  transform: scale(1.025);
}

.track-card:hover .track-card__cover::after,
.track-card__cover:focus-within::after {
  opacity: 1;
}

.track-card__number {
  position: absolute;
  top: 12px;
  left: 12px;
  z-index: 2;
  display: grid;
  place-items: center;
  min-width: 32px;
  height: 24px;
  padding: 0 8px;
  color: rgb(255 255 255 / 86%);
  font-size: 10px;
  font-variant-numeric: tabular-nums;
  background: rgb(0 0 0 / 30%);
  border: 1px solid rgb(255 255 255 / 12%);
  border-radius: var(--radius-full);
  backdrop-filter: blur(10px);
}

.track-card__play {
  position: absolute;
  right: 14px;
  bottom: 14px;
  z-index: 3;
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  padding: 0;
  color: #fff;
  background: rgb(22 22 24 / 66%);
  border: 1px solid rgb(255 255 255 / 18%);
  border-radius: 50%;
  opacity: 0;
  transform: translateY(6px);
  backdrop-filter: blur(16px);
  transition: opacity 180ms var(--ease), transform 180ms var(--ease), background-color 180ms var(--ease);
}

.track-card__play svg:not(.lucide-pause) {
  margin-left: 2px;
}

.track-card:hover .track-card__play,
.track-card__play:focus-visible,
.track-card.is-playing .track-card__play {
  opacity: 1;
  transform: translateY(0);
}

.track-card__play:hover {
  background: rgb(50 50 54 / 85%);
}

.playing-bars {
  position: absolute;
  bottom: 20px;
  left: 16px;
  z-index: 2;
  display: flex;
  align-items: end;
  gap: 3px;
  height: 18px;
}

.playing-bars i {
  width: 3px;
  height: 100%;
  background: white;
  border-radius: 3px;
  transform-origin: bottom;
  animation: bars 700ms ease-in-out infinite alternate;
}

.playing-bars i:nth-child(2) {
  height: 65%;
  animation-delay: -300ms;
}

.playing-bars i:nth-child(3) {
  height: 82%;
  animation-delay: -500ms;
}

@keyframes bars {
  from { transform: scaleY(0.25); }
  to { transform: scaleY(1); }
}

.track-card__info {
  display: block;
  padding: 14px 2px 0;
}

.track-card__info h3 {
  overflow: hidden;
  margin-bottom: 5px;
  color: var(--text-body);
  font-size: 15px;
  font-weight: 500;
  line-height: 1.4;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 150ms var(--ease);
}

.track-card__info:hover h3 {
  color: var(--text);
}

.track-card__info p {
  overflow: hidden;
  margin-bottom: 6px;
  color: var(--text-muted);
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.track-card__info > span {
  color: var(--text-faint);
  font-size: 11px;
}

@media (hover: none) {
  .track-card__play {
    opacity: 1;
    transform: none;
  }
}
</style>
