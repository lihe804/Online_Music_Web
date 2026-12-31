<script setup lang="ts">
import { computed, type CSSProperties } from 'vue'
import { useRouter, RouterLink } from 'vue-router'
import { ArrowRight, ArrowUpRight, Headphones } from '@lucide/vue'
import CoverFlow from '../components/carousel/CoverFlow.vue'
import TrackCard from '../components/music/TrackCard.vue'
import { useCatalogStore } from '../stores/catalog'
import { usePlayerStore } from '../stores/player'

const router = useRouter()
const catalog = useCatalogStore()
const player = usePlayerStore()
const tracks = computed(() => catalog.tracks)
const activeTrack = computed(() => player.currentTrack)
const heroStyle = computed<CSSProperties>(() => {
  const level = activeTrack.value && activeTrack.value.id === player.currentTrack?.id && player.isPlaying ? player.audioLevel : 0
  return {
    '--track-accent': activeTrack.value?.accent ?? '#75b7ff',
    '--track-surface': activeTrack.value?.surface ?? '#151c24',
    '--ambient-opacity': 0.23 + level * 0.07,
    '--ambient-scale': 1.15 + level * 0.018,
  }
})

function activateTrack(index: number) {
  const track = tracks.value[index]
  if (track) player.selectTrack(track)
}

function openTrack(slug: string) {
  void router.push(`/tracks/${slug}`)
}
</script>

<template>
  <main class="home" :style="heroStyle">
    <div class="home__ambient" aria-hidden="true">
      <Transition name="ambient">
        <div v-if="activeTrack" :key="activeTrack.id" class="home__ambient-image" :style="{ backgroundImage: `url(${activeTrack.coverUrl})` }" />
      </Transition>
    </div>

    <div class="home__content">
      <header class="hero-intro">
        <div class="hero-intro__title">
          <p class="eyebrow">SOUND EMOTION · MUSIC IN FOCUS</p>
          <h1>此刻<br /><span>只听这一首</span></h1>
        </div>
        <div class="hero-intro__copy">
          <span class="hero-intro__edition">FILM SCORE · PIANO · POP · JAZZ HIP-HOP</span>
          <p>从熟悉的旋律到没听过的声音<br />按自己的节奏选一首</p>
          <span class="hero-intro__hint"><Headphones :size="15" /> 戴上耳机会听得更清楚</span>
        </div>
      </header>

      <CoverFlow :active-index="player.currentIndex" @activate="activateTrack" @open="openTrack" />
      <div v-if="!tracks.length" class="catalog-state" role="status">
        <p>{{ catalog.loading ? '正在载入曲库…' : (catalog.error || '曲库暂时为空') }}</p>
        <button v-if="!catalog.loading" class="secondary-button" @click="catalog.fetchTracks(true)">重新加载</button>
      </div>

      <div v-if="activeTrack" class="hero-caption">
        <Transition name="caption" mode="out-in">
          <div :key="activeTrack.id" class="hero-caption__copy">
            <span>TRACK {{ String(player.currentIndex + 1).padStart(2, '0') }}</span>
            <p>{{ activeTrack.description }}</p>
          </div>
        </Transition>
        <RouterLink class="text-link" :to="`/tracks/${activeTrack.slug}`">
          查看歌曲详情 <ArrowUpRight :size="16" />
        </RouterLink>
      </div>

      <section class="manifesto" aria-label="音乐与情绪简介">
        <div class="manifesto__title">
          <p class="eyebrow">A CLOSER LISTEN</p>
          <h2>同一首歌<br />不同的感受</h2>
        </div>
        <div class="manifesto__body">
          <p>速度、音色与和声会影响我们对音乐的判断，熟悉的旋律还常常牵动个人记忆。绘画与科学在这里提供两种观看方式，帮助我们接近那些尚未被命名的感受。</p>
          <RouterLink class="text-link" to="/about">了解音乐与情绪 <ArrowUpRight :size="15" /></RouterLink>
        </div>
      </section>

      <section class="collection-section" aria-labelledby="collection-title">
        <div class="section-heading">
          <div>
            <p class="eyebrow">ALL TRACKS</p>
            <h2 id="collection-title">全部音乐</h2>
            <p>点击封面查看歌曲信息和评论</p>
          </div>
          <RouterLink class="text-link" to="/discover">搜索与筛选 <ArrowRight :size="15" /></RouterLink>
        </div>
        <div class="track-grid">
          <TrackCard v-for="(track, index) in tracks" :key="track.id" :track="track" :index="index" />
        </div>
      </section>

      <footer class="home-footer">
        <span>SOUND EMOTION · MUSIC IN FOCUS</span>
        <span>BUILT FOR UNINTERRUPTED LISTENING</span>
      </footer>
    </div>
  </main>
</template>

<style scoped>
.home {
  position: relative;
  min-height: 100vh;
  overflow: hidden;
}

.home__ambient {
  position: absolute;
  inset: 0 0 auto;
  height: 900px;
  overflow: hidden;
  pointer-events: none;
}

.home__ambient::after {
  position: absolute;
  inset: 0;
  content: '';
  background: linear-gradient(to bottom, rgb(11 11 13 / 24%) 0%, rgb(11 11 13 / 52%) 45%, var(--bg) 94%);
}

.home__ambient-image {
  position: absolute;
  inset: -100px;
  background-position: center 28%;
  background-size: cover;
  filter: blur(90px) saturate(1.15);
  opacity: var(--ambient-opacity);
  transform: scale(var(--ambient-scale));
  transition: opacity 140ms linear, transform 140ms linear;
}

.ambient-enter-active,
.ambient-leave-active {
  transition: opacity 300ms var(--ease);
}

.ambient-enter-from,
.ambient-leave-to {
  opacity: 0;
}

.home__content {
  position: relative;
  z-index: 1;
  width: min(100% - 80px, 1440px);
  margin: auto;
  padding: 58px 0 0;
}

.hero-intro {
  display: grid;
  grid-template-columns: 1fr auto;
  align-items: end;
  gap: 48px;
  margin-bottom: 24px;
}

.hero-intro__title h1 {
  margin: 0;
  font-size: clamp(46px, 5.2vw, 74px);
  font-weight: 600;
  letter-spacing: -0.05em;
  line-height: 1.08;
}

.hero-intro__title h1 span {
  color: var(--text-body);
}

.hero-intro__copy {
  max-width: 310px;
  padding-bottom: 6px;
}

.hero-intro__edition {
  display: block;
  margin-bottom: 16px;
  color: var(--text-faint);
  font-size: 9px;
  font-weight: 600;
  letter-spacing: 0.13em;
}

.hero-intro__copy p {
  margin-bottom: 16px;
  color: var(--text-body);
  font-size: 15px;
  line-height: 1.8;
}

.hero-intro__hint {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: var(--text-muted);
  font-size: 11px;
}

.catalog-state {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 16px;
  min-height: 120px;
  margin: 24px auto 48px;
  padding: 24px;
  color: var(--text-muted);
  font-size: 13px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
}

.catalog-state p {
  margin: 0;
}

.hero-caption {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  width: min(100%, 850px);
  min-height: 64px;
  margin: 6px auto 0;
  padding-bottom: 42px;
}

.hero-caption__copy {
  display: flex;
  align-items: center;
  gap: 20px;
  min-width: 0;
}

.hero-caption__copy > span {
  flex: none;
  color: var(--text-faint);
  font-size: 9px;
  font-weight: 600;
  letter-spacing: 0.12em;
}

.hero-caption__copy p {
  margin: 0;
  color: var(--text-muted);
  font-size: 13px;
  line-height: 1.6;
}

.caption-enter-active,
.caption-leave-active {
  transition: opacity 180ms var(--ease), transform 180ms var(--ease);
}

.caption-enter-from {
  opacity: 0;
  transform: translateY(5px);
}

.caption-leave-to {
  opacity: 0;
}

.manifesto {
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  gap: clamp(48px, 8vw, 120px);
  margin: 70px 0 130px;
  padding: 70px 0;
  border-top: 1px solid var(--border);
  border-bottom: 1px solid var(--border);
}

.manifesto__title h2 {
  margin: 0;
  font-size: clamp(32px, 3.5vw, 48px);
  font-weight: 500;
  letter-spacing: -0.055em;
  line-height: 1.2;
}

.manifesto__body > p {
  max-width: 520px;
  margin-bottom: 24px;
  color: var(--text-muted);
  font-size: 15px;
  line-height: 1.9;
}

.manifesto__body .text-link {
  font-size: 13px;
}

.collection-section {
  padding-bottom: 100px;
}

.track-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 44px 24px;
}

.home-footer {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 28px 0 120px;
  color: var(--text-faint);
  font-size: 9px;
  letter-spacing: 0.1em;
  border-top: 1px solid var(--border);
}

@media (max-width: 1279px) {
  .home__content {
    width: calc(100% - 56px);
  }

  .track-grid {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }

  .manifesto {
    margin-bottom: 100px;
  }
}

@media (max-width: 1023px) {
  .home__content {
    padding-top: 48px;
  }

  .hero-intro__title h1 {
    font-size: 54px;
  }

  .track-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (min-width: 768px) and (max-height: 1000px) {
  .home__content {
    padding-top: 42px;
  }

  .hero-intro {
    margin-bottom: 16px;
  }

  .hero-caption {
    padding-bottom: 30px;
  }

  .manifesto {
    margin-top: 50px;
  }
}

@media (max-width: 767px) {
  .home__content {
    width: calc(100% - 36px);
    padding-top: 32px;
  }

  .home__ambient {
    height: 720px;
  }

  .hero-intro {
    grid-template-columns: 1fr;
    gap: 22px;
    margin-bottom: 24px;
  }

  .hero-intro__title h1 {
    font-size: clamp(42px, 12vw, 54px);
  }

  .hero-intro__copy {
    display: grid;
    grid-template-columns: 1fr auto;
    align-items: end;
    max-width: none;
  }

  .hero-intro__edition {
    display: none;
  }

  .hero-intro__copy p {
    margin: 0;
    font-size: 13px;
  }

  .hero-intro__hint {
    padding-bottom: 4px;
  }

  .hero-caption {
    align-items: start;
    gap: 16px;
    padding: 0 4px 40px;
  }

  .hero-caption__copy {
    display: grid;
    gap: 7px;
  }

  .hero-caption__copy p {
    display: -webkit-box;
    overflow: hidden;
    font-size: 12px;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }

  .hero-caption .text-link {
    padding-top: 20px;
    font-size: 11px;
  }

  .manifesto {
    grid-template-columns: 1fr;
    gap: 28px;
    margin: 44px 0 76px;
    padding: 44px 0;
  }

  .manifesto__title h2 {
    font-size: 32px;
  }

  .manifesto__body > p {
    margin-bottom: 28px;
    font-size: 14px;
  }

  .track-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 32px 14px;
  }

  .collection-section {
    padding-bottom: 64px;
  }

  .home-footer {
    display: grid;
    padding-bottom: 112px;
    line-height: 1.6;
  }
}
@media (prefers-reduced-motion: reduce) {
  .home__ambient-image {
    transform: scale(1.15);
  }
}
</style>
