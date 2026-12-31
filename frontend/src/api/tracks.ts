import { apiRequest } from './client'
import type { Credit, Track } from '../types/music'

export interface TrackVisualPayload {
  accentColor: string
  secondaryColor: string
  surfaceColor: string
  effect: string
}

export interface TrackSummaryPayload {
  id: string
  slug: string
  title: string
  subtitle: string | null
  artist: { id: string; name: string }
  album?: string | null
  coverUrl: string
  audioUrl: string
  duration: number
  instrumental?: boolean
  releaseYear?: number | null
  genres: string[]
  moods: string[]
  featuredOrder: number
  visual: TrackVisualPayload
  commentCount: number
  description?: string
}

export interface TrackDetailPayload extends TrackSummaryPayload {
  statement?: string | null
  credits?: Credit[] | null
  releaseDate?: string | null
  waveformPeaks?: number[] | null
  publishedAt: string
}

interface ListEnvelope<T> {
  data: T[]
  meta?: { total?: number }
}

interface DataEnvelope<T> {
  data: T
}

const VALID_EFFECTS = new Set(['waves', 'spectrum', 'orbit', 'particles'])

function toEffect(value: string): Track['effect'] {
  return VALID_EFFECTS.has(value) ? (value as Track['effect']) : 'waves'
}

type AnyTrackPayload = TrackSummaryPayload & Partial<Omit<TrackDetailPayload, keyof TrackSummaryPayload>>

export function toTrack(payload: AnyTrackPayload): Track {
  const releaseYear = payload.releaseYear ?? (payload.releaseDate ? Number.parseInt(payload.releaseDate.slice(0, 4), 10) : null)
  return {
    id: payload.id,
    slug: payload.slug,
    title: payload.title,
    originalTitle: payload.subtitle ?? undefined,
    artist: payload.artist.name,
    album: payload.album ?? '',
    coverUrl: payload.coverUrl,
    audioUrl: payload.audioUrl,
    duration: payload.duration,
    instrumental: payload.instrumental ?? false,
    genres: [...payload.genres],
    moods: [...payload.moods],
    accent: payload.visual.accentColor,
    accentSoft: payload.visual.secondaryColor,
    surface: payload.visual.surfaceColor,
    description: payload.description ?? '',
    statement: payload.statement ?? payload.description ?? '',
    credits: payload.credits ? [...payload.credits] : [],
    year: releaseYear ? String(releaseYear) : '',
    effect: toEffect(payload.visual.effect),
  }
}

export async function fetchTracksFromApi(): Promise<Track[]> {
  const result = await apiRequest<ListEnvelope<TrackSummaryPayload>>('/tracks')
  return result.data.map(toTrack)
}

export async function fetchTrackDetailFromApi(slug: string): Promise<Track> {
  const result = await apiRequest<DataEnvelope<TrackDetailPayload>>(`/tracks/${encodeURIComponent(slug)}`)
  return toTrack(result.data)
}
