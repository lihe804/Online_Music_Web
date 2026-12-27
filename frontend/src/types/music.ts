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

export interface CommentItem {
  id: string
  trackId: string
  author: string
  content: string
  createdAt: string
  local?: boolean
}
