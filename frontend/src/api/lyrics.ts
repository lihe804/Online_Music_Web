import { apiRequest } from './client'
import type { TrackLyric } from '../types/music'

interface DataEnvelope<T> {
  data: T
}

export async function fetchTrackLyricFromApi(slug: string): Promise<TrackLyric> {
  const result = await apiRequest<DataEnvelope<TrackLyric>>(`/tracks/${encodeURIComponent(slug)}/lyric`)
  return result.data
}
