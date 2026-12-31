import { computed, ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { useCatalogStore } from './catalog'
import type { Track } from '../types/music'

export function formatTime(value: number) {
  if (!Number.isFinite(value) || value < 0) return '0:00'
  const minutes = Math.floor(value / 60)
  const seconds = Math.floor(value % 60).toString().padStart(2, '0')
  return `${minutes}:${seconds}`
}

export const usePlayerStore = defineStore('player', () => {
  const catalog = useCatalogStore()
  const tracks = computed(() => catalog.tracks)

  const audio = new Audio()
  audio.preload = 'auto'

  const currentIndex = ref(0)
  const currentTrack = computed<Track | null>(() => tracks.value[currentIndex.value] ?? tracks.value[0] ?? null)
  const isPlaying = ref(false)
  const isLoading = ref(false)
  const currentTime = ref(0)
  const duration = ref(0)
  const volume = ref(0.78)
  const repeatOne = ref(localStorage.getItem('sound-emotion-repeat-one') === 'true')
  audio.loop = repeatOne.value
  const error = ref('')
  const progress = computed(() => (duration.value > 0 ? currentTime.value / duration.value : 0))
  const audioLevel = ref(0)

  let audioContext: AudioContext | null = null
  let sourceNode: MediaElementAudioSourceNode | null = null
  let analyserNode: AnalyserNode | null = null
  let energyFrame = 0
  let lastEnergyUpdate = 0
  let energyData: Uint8Array<ArrayBuffer> | null = null
  let playbackRevision = 0
  let trackSwitchTimer: number | null = null
  let pendingAutoplay = false
  let loadedTrackId: string | null = null
  const trackSwitchDelay = 160

  audio.volume = volume.value

  function updateMediaSession() {
    if (!('mediaSession' in navigator)) return
    const track = currentTrack.value
    if (!track) {
      navigator.mediaSession.metadata = null
      return
    }
    navigator.mediaSession.metadata = new MediaMetadata({
      title: track.title,
      artist: track.artist,
      album: track.album,
      artwork: [{ src: new URL(track.coverUrl, window.location.origin).href }],
    })
    navigator.mediaSession.setActionHandler('play', () => void play())
    navigator.mediaSession.setActionHandler('pause', pause)
    navigator.mediaSession.setActionHandler('previoustrack', () => previous())
    navigator.mediaSession.setActionHandler('nexttrack', () => next())
  }

  async function prepareAnalyser() {
    if (audioContext) {
      if (audioContext.state === 'suspended') await audioContext.resume()
      return
    }
    const AudioContextClass = window.AudioContext
    audioContext = new AudioContextClass()
    sourceNode = audioContext.createMediaElementSource(audio)
    analyserNode = audioContext.createAnalyser()
    analyserNode.fftSize = 256
    analyserNode.smoothingTimeConstant = 0.82
    sourceNode.connect(analyserNode)
    analyserNode.connect(audioContext.destination)
  }

  function stopEnergyLoop() {
    cancelAnimationFrame(energyFrame)
    energyFrame = 0
    audioLevel.value = 0
  }

  function updateEnergy(time: number) {
    if (!isPlaying.value) {
      stopEnergyLoop()
      return
    }
    energyFrame = requestAnimationFrame(updateEnergy)
    if (time - lastEnergyUpdate < 1000 / 30) return
    lastEnergyUpdate = time

    if (!analyserNode) return
    if (!energyData || energyData.length !== analyserNode.frequencyBinCount) {
      energyData = new Uint8Array(new ArrayBuffer(analyserNode.frequencyBinCount))
    }
    analyserNode.getByteFrequencyData(energyData)

    const sampleCount = Math.min(72, energyData.length)
    let weightedSum = 0
    let totalWeight = 0
    for (let index = 0; index < sampleCount; index += 1) {
      const weight = 1 - (index / sampleCount) * 0.35
      weightedSum += (energyData[index]! / 255) * weight
      totalWeight += weight
    }
    const average = totalWeight > 0 ? weightedSum / totalWeight : 0
    const target = Math.min(1, Math.max(0, (average - 0.025) * 2.1))
    audioLevel.value += (target - audioLevel.value) * 0.22
  }

  function startEnergyLoop() {
    if (energyFrame) return
    lastEnergyUpdate = 0
    energyFrame = requestAnimationFrame(updateEnergy)
  }

  async function startPlayback() {
    const track = currentTrack.value
    if (!track) {
      void catalog.fetchTracks()
      return
    }
    if (loadedTrackId !== track.id || !audio.src) {
      loadedTrackId = track.id
      audio.src = track.audioUrl
      audio.load()
    }
    const revision = playbackRevision
    error.value = ''
    isLoading.value = true
    try {
      await prepareAnalyser()
      if (revision !== playbackRevision) return
      await audio.play()
    } catch (err) {
      if (revision !== playbackRevision) return
      error.value = err instanceof Error ? err.message : '音频暂时无法播放'
      isPlaying.value = false
    } finally {
      if (revision === playbackRevision) isLoading.value = false
    }
  }

  async function play() {
    if (trackSwitchTimer !== null) {
      loadTrack(currentIndex.value, true)
      return
    }
    await startPlayback()
  }

  function pause() {
    if (trackSwitchTimer !== null) {
      loadTrack(currentIndex.value, false)
      return
    }
    playbackRevision += 1
    isLoading.value = false
    isPlaying.value = false
    error.value = ''
    stopEnergyLoop()
    audio.pause()
  }

  function toggle() {
    if (!currentTrack.value) {
      void play()
      return
    }
    if (isPlaying.value || isLoading.value) pause()
    else void play()
  }

  function resetTrackState(index: number, autoplay: boolean) {
    const list = tracks.value
    if (!list.length) return
    const normalized = (index + list.length) % list.length
    playbackRevision += 1
    audio.pause()
    isPlaying.value = false
    isLoading.value = autoplay
    stopEnergyLoop()
    currentIndex.value = normalized
    currentTime.value = 0
    duration.value = 0
    error.value = ''
    updateMediaSession()
  }

  function loadTrack(index: number, autoplay = false) {
    const track = tracks.value[(index + tracks.value.length) % tracks.value.length]
    if (!track) return
    if (trackSwitchTimer !== null) {
      window.clearTimeout(trackSwitchTimer)
      trackSwitchTimer = null
    }
    resetTrackState(index, autoplay)
    loadedTrackId = track.id
    audio.src = track.audioUrl
    audio.load()
    if (autoplay) void startPlayback()
  }

  function queueTrack(index: number, autoplay: boolean) {
    if (!tracks.value.length) return
    if (trackSwitchTimer !== null) window.clearTimeout(trackSwitchTimer)
    resetTrackState(index, autoplay)
    pendingAutoplay = autoplay
    trackSwitchTimer = window.setTimeout(() => {
      trackSwitchTimer = null
      loadTrack(currentIndex.value, pendingAutoplay)
    }, trackSwitchDelay)
  }

  function playTrack(track: Track) {
    const index = tracks.value.findIndex((item) => item.id === track.id)
    if (index < 0) return
    if (index === currentIndex.value) toggle()
    else loadTrack(index, true)
  }

  function selectTrack(track: Track) {
    const index = tracks.value.findIndex((item) => item.id === track.id)
    if (index >= 0 && index !== currentIndex.value) queueTrack(index, isPlaying.value || isLoading.value)
  }

  function next(autoplay = isPlaying.value || isLoading.value) {
    if (!tracks.value.length) return
    queueTrack(currentIndex.value + 1, autoplay)
  }

  function previous(autoplay = isPlaying.value || isLoading.value) {
    if (!tracks.value.length) return
    if (currentTime.value > 4) {
      audio.currentTime = 0
      return
    }
    queueTrack(currentIndex.value - 1, autoplay)
  }

  function seek(ratio: number) {
    if (trackSwitchTimer !== null || !Number.isFinite(audio.duration)) return
    audio.currentTime = Math.min(1, Math.max(0, ratio)) * audio.duration
  }

  function seekSeconds(seconds: number) {
    if (trackSwitchTimer !== null || !Number.isFinite(seconds)) return
    const max = Number.isFinite(audio.duration) && audio.duration > 0 ? audio.duration : seconds
    const target = Math.min(max, Math.max(0, seconds))
    audio.currentTime = target
    currentTime.value = target
  }

  function setVolume(value: number) {
    volume.value = Math.min(1, Math.max(0, value))
    audio.volume = volume.value
    audio.muted = volume.value === 0
  }

  function toggleMute() {
    if (volume.value > 0) {
      setVolume(0)
    } else {
      setVolume(0.7)
    }
  }

  function toggleRepeatOne() {
    repeatOne.value = !repeatOne.value
    audio.loop = repeatOne.value
    localStorage.setItem('sound-emotion-repeat-one', String(repeatOne.value))
  }

  // 曲库首次返回或后台刷新后，按歌曲 ID 对齐播放器队列，尽量不打断当前播放。
  watch(tracks, (list) => {
    if (!list.length) return
    const preservedIndex = loadedTrackId ? list.findIndex((item) => item.id === loadedTrackId) : -1
    if (preservedIndex >= 0) {
      currentIndex.value = preservedIndex
    } else if (currentIndex.value >= list.length) {
      currentIndex.value = 0
    }
    const target = list[currentIndex.value] ?? list[0]!
    if (loadedTrackId !== target.id || !audio.src) {
      if (trackSwitchTimer !== null) {
        window.clearTimeout(trackSwitchTimer)
        trackSwitchTimer = null
      }
      const shouldResume = isPlaying.value
      resetTrackState(currentIndex.value, shouldResume)
      loadedTrackId = target.id
      audio.src = target.audioUrl
      audio.load()
      updateMediaSession()
      if (shouldResume) void startPlayback()
    } else {
      updateMediaSession()
    }
  }, { immediate: true })

  audio.addEventListener('play', () => {
    if (trackSwitchTimer !== null) {
      audio.pause()
      return
    }
    isPlaying.value = true
    error.value = ''
    startEnergyLoop()
  })
  audio.addEventListener('pause', () => {
    isPlaying.value = false
    stopEnergyLoop()
  })
  audio.addEventListener('waiting', () => {
    if (trackSwitchTimer === null) isLoading.value = true
  })
  audio.addEventListener('canplay', () => {
    if (trackSwitchTimer === null) isLoading.value = false
  })
  audio.addEventListener('loadedmetadata', () => {
    if (trackSwitchTimer === null) duration.value = audio.duration
  })
  audio.addEventListener('durationchange', () => {
    if (trackSwitchTimer === null) duration.value = Number.isFinite(audio.duration) ? audio.duration : 0
  })
  audio.addEventListener('timeupdate', () => {
    if (trackSwitchTimer === null) currentTime.value = audio.currentTime
  })
  audio.addEventListener('ended', () => {
    if (trackSwitchTimer === null && !repeatOne.value) next(true)
  })
  audio.addEventListener('error', () => {
    if (trackSwitchTimer !== null || !audio.src) return
    isLoading.value = false
    isPlaying.value = false
    stopEnergyLoop()
    error.value = '音频加载失败，请确认后端媒体服务可用'
  })

  return {
    currentTrack,
    currentIndex,
    isPlaying,
    isLoading,
    currentTime,
    duration,
    volume,
    repeatOne,
    error,
    progress,
    audioLevel,
    play,
    pause,
    toggle,
    playTrack,
    selectTrack,
    next,
    previous,
    seek,
    seekSeconds,
    setVolume,
    toggleMute,
    toggleRepeatOne,
    getAnalyser: () => analyserNode,
  }
})
