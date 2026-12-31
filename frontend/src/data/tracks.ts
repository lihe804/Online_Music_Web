import type { Track } from '../types/music'

// 曲库数据统一由后端接口返回（见 src/stores/catalog.ts），这里只保留纯函数筛选工具。

export function allGenresFrom(tracks: readonly Track[]): string[] {
  return ['全部', ...new Set(tracks.flatMap((track) => track.genres))]
}

export function filterTracks(items: readonly Track[], query: string, genre = '全部'): Track[] {
  const keyword = query.trim().toLowerCase()
  return items.filter((track) => {
    const matchesGenre = genre === '全部' || track.genres.includes(genre)
    const matchesQuery = !keyword || [track.title, track.originalTitle, track.artist, track.album, ...track.moods]
      .filter(Boolean)
      .some((value) => value!.toLowerCase().includes(keyword))
    return matchesGenre && matchesQuery
  })
}
