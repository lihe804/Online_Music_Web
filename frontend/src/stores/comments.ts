import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import type { CommentItem } from '../types/music'

const STORAGE_KEY = 'soundfield-demo-comments'

const seededComments: CommentItem[] = [
  {
    id: 'seed-lemon-1',
    trackId: 'trk_lemon',
    author: '白昼漫游',
    content: '副歌出来之前一直很克制，后面的情绪释放就显得特别自然。',
    createdAt: '2026-12-20T10:30:00Z',
  },
  {
    id: 'seed-lemon-2',
    trackId: 'trk_lemon',
    author: '木漏日光',
    content: '封面很亮，但歌里的情绪并不单薄，越到后面越能听出层次。',
    createdAt: '2026-12-22T14:10:00Z',
  },
  {
    id: 'seed-rain-1',
    trackId: 'trk_rainy_morning',
    author: '庭院信笺',
    content: '钢琴进入以后，弦乐把清晨的感觉慢慢铺开，确实很适合当开场。',
    createdAt: '2026-12-24T08:20:00Z',
  },
]

function readLocalComments(): CommentItem[] {
  try {
    const value = localStorage.getItem(STORAGE_KEY)
    return value ? JSON.parse(value) : []
  } catch {
    return []
  }
}

export const useCommentStore = defineStore('comments', () => {
  const localComments = ref<CommentItem[]>(readLocalComments())
  const allComments = computed(() => [...localComments.value, ...seededComments])

  function commentsFor(trackId: string) {
    return allComments.value
      .filter((comment) => comment.trackId === trackId)
      .sort((a, b) => b.createdAt.localeCompare(a.createdAt))
  }

  function addComment(trackId: string, author: string, content: string) {
    const comment: CommentItem = {
      id: `local-${crypto.randomUUID()}`,
      trackId,
      author,
      content: content.trim(),
      createdAt: new Date().toISOString(),
      local: true,
    }
    localComments.value.unshift(comment)
    localStorage.setItem(STORAGE_KEY, JSON.stringify(localComments.value))
    return comment
  }

  function deleteComment(id: string) {
    localComments.value = localComments.value.filter((comment) => comment.id !== id)
    localStorage.setItem(STORAGE_KEY, JSON.stringify(localComments.value))
  }

  return { commentsFor, addComment, deleteComment }
})
