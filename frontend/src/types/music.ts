export interface Credit {
  role: string
  name: string
}

export interface Track {
  id: string
  slug: string
  title: string
  originalTitle?: string
  artist: string
  album: string
  coverUrl: string
  audioUrl: string
  duration?: number
  instrumental?: boolean
  genres: string[]
  moods: string[]
  accent: string
  accentSoft: string
  surface: string
  description: string
  statement: string
  credits: Credit[]
  year: string
  effect: 'waves' | 'spectrum' | 'orbit' | 'particles'
}

export interface LyricLine {
  timeMs: number | null
  text: string
  translation?: string
}

export interface TrackLyric {
  slug: string
  instrumental: boolean
  synced: boolean
  lines: LyricLine[]
}

export interface CommentAuthor {
  id: string
  displayName: string
  avatarUrl: string | null
}

export interface CommentItem {
  id: string
  trackId: string
  content: string
  author: CommentAuthor
  createdAt: string
  canDelete: boolean
}
