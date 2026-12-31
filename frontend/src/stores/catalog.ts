import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { fetchTrackDetailFromApi, fetchTracksFromApi } from '../api/tracks'
import { friendlyErrorMessage } from '../api/client'
import { allGenresFrom } from '../data/tracks'
import type { Track } from '../types/music'

export const useCatalogStore = defineStore('catalog', () => {
  const tracks = ref<Track[]>([])
  const detailsBySlug = ref<Record<string, Track>>({})
  const loading = ref(false)
  const loaded = ref(false)
  const error = ref('')

  const allGenres = computed(() => allGenresFrom(tracks.value))

  let tracksPromise: Promise<Track[]> | null = null
  const detailPromises = new Map<string, Promise<Track>>()

  function trackBySlug(slug: string) {
    return tracks.value.find((track) => track.slug === slug)
  }

  function trackById(id: string) {
    return tracks.value.find((track) => track.id === id)
  }

  function detailBySlug(slug: string) {
    return detailsBySlug.value[slug]
  }

  function fetchTracks(force = false): Promise<Track[]> {
    if (tracksPromise) return tracksPromise
    if (loaded.value && !force) return Promise.resolve(tracks.value)

    loading.value = true
    error.value = ''
    tracksPromise = fetchTracksFromApi()
      .then((list) => {
        tracks.value = list
        loaded.value = true
        return list
      })
      .catch((err: unknown) => {
        error.value = friendlyErrorMessage(err)
        return tracks.value
      })
      .finally(() => {
        loading.value = false
        tracksPromise = null
      })
    return tracksPromise
  }

  function fetchTrackDetail(slug: string, force = false): Promise<Track> {
    const pending = detailPromises.get(slug)
    if (pending) return pending
    if (!force && detailsBySlug.value[slug]) return Promise.resolve(detailsBySlug.value[slug]!)

    const request = fetchTrackDetailFromApi(slug)
      .then((detail) => {
        detailsBySlug.value = { ...detailsBySlug.value, [slug]: detail }
        return detail
      })
      .finally(() => {
        detailPromises.delete(slug)
      })
    detailPromises.set(slug, request)
    return request
  }

  return {
    tracks,
    detailsBySlug,
    allGenres,
    loading,
    loaded,
    error,
    trackBySlug,
    trackById,
    detailBySlug,
    fetchTracks,
    fetchTrackDetail,
  }
})
