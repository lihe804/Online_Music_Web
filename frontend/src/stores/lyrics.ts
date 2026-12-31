import { ref } from 'vue'
import { defineStore } from 'pinia'
import { fetchTrackLyricFromApi } from '../api/lyrics'
import { friendlyErrorMessage } from '../api/client'
import type { TrackLyric } from '../types/music'

export const useLyricsStore = defineStore('lyrics', () => {
  const bySlug = ref<Record<string, TrackLyric>>({})
  const loadingSlugs = ref<Record<string, boolean>>({})
  const errors = ref<Record<string, string>>({})
  const inflight = new Map<string, Promise<void>>()

  function fetchLyric(slug: string, force = false): Promise<void> {
    if (!slug) return Promise.resolve()
    if (!force && bySlug.value[slug]) return Promise.resolve()
    const pending = inflight.get(slug)
    if (pending && !force) return pending

    const task = (async () => {
      loadingSlugs.value = { ...loadingSlugs.value, [slug]: true }
      errors.value = { ...errors.value, [slug]: '' }
      try {
        const data = await fetchTrackLyricFromApi(slug)
        bySlug.value = { ...bySlug.value, [slug]: data }
      } catch (err) {
        errors.value = { ...errors.value, [slug]: friendlyErrorMessage(err) }
      } finally {
        loadingSlugs.value = { ...loadingSlugs.value, [slug]: false }
        inflight.delete(slug)
      }
    })()
    inflight.set(slug, task)
    return task
  }

  return {
    bySlug,
    loadingSlugs,
    errors,
    fetchLyric,
  }
})
