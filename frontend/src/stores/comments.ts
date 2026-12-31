import { ref } from 'vue'
import { defineStore } from 'pinia'
import { apiRequest, friendlyErrorMessage } from '../api/client'
import type { CommentItem } from '../types/music'

interface CommentListResponse {
  data: CommentItem[]
  meta: {
    nextCursor: string | null
    hasMore: boolean
  }
}

export const useCommentStore = defineStore('comments', () => {
  const itemsByTrack = ref<Record<string, CommentItem[]>>({})
  const cursorByTrack = ref<Record<string, string | null>>({})
  const hasMoreByTrack = ref<Record<string, boolean>>({})
  const loadingByTrack = ref<Record<string, boolean>>({})
  const errorByTrack = ref<Record<string, string>>({})

  function commentsFor(trackId: string) {
    return itemsByTrack.value[trackId] ?? []
  }

  function hasMoreFor(trackId: string) {
    return hasMoreByTrack.value[trackId] ?? false
  }

  function loadingFor(trackId: string) {
    return loadingByTrack.value[trackId] ?? false
  }

  function errorFor(trackId: string) {
    return errorByTrack.value[trackId] ?? ''
  }

  async function fetchComments(trackId: string, append = false) {
    if (loadingByTrack.value[trackId]) return
    loadingByTrack.value = { ...loadingByTrack.value, [trackId]: true }
    errorByTrack.value = { ...errorByTrack.value, [trackId]: '' }

    try {
      const query = new URLSearchParams({ limit: '20' })
      const cursor = append ? cursorByTrack.value[trackId] : null
      if (cursor) query.set('cursor', cursor)

      const result = await apiRequest<CommentListResponse>(
        `/tracks/${encodeURIComponent(trackId)}/comments?${query.toString()}`,
      )
      const existing = append ? (itemsByTrack.value[trackId] ?? []) : []
      const merged = [...existing]
      const seen = new Set(existing.map((item) => item.id))
      for (const item of result.data) {
        if (!seen.has(item.id)) {
          seen.add(item.id)
          merged.push(item)
        }
      }

      itemsByTrack.value = { ...itemsByTrack.value, [trackId]: merged }
      cursorByTrack.value = { ...cursorByTrack.value, [trackId]: result.meta?.nextCursor ?? null }
      hasMoreByTrack.value = {
        ...hasMoreByTrack.value,
        [trackId]: Boolean(result.meta?.hasMore && result.meta?.nextCursor),
      }
    } catch (error) {
      errorByTrack.value = { ...errorByTrack.value, [trackId]: friendlyErrorMessage(error) }
    } finally {
      loadingByTrack.value = { ...loadingByTrack.value, [trackId]: false }
    }
  }

  async function addComment(trackId: string, content: string) {
    const result = await apiRequest<{ data: CommentItem }>(
      `/tracks/${encodeURIComponent(trackId)}/comments`,
      { method: 'POST', body: JSON.stringify({ content }) },
    )
    const current = itemsByTrack.value[trackId] ?? []
    if (!current.some((item) => item.id === result.data.id)) {
      itemsByTrack.value = { ...itemsByTrack.value, [trackId]: [result.data, ...current] }
    }
    return result.data
  }

  async function deleteComment(comment: Pick<CommentItem, 'id' | 'trackId'>) {
    try {
      await apiRequest<void>(`/comments/${encodeURIComponent(comment.id)}`, { method: 'DELETE' })
    } catch (error) {
      if (!(error instanceof Error && 'status' in error && error.status === 404)) {
        throw error
      }
    }
    const remaining = (itemsByTrack.value[comment.trackId] ?? []).filter((item) => item.id !== comment.id)
    itemsByTrack.value = { ...itemsByTrack.value, [comment.trackId]: remaining }
  }

  return {
    commentsFor,
    hasMoreFor,
    loadingFor,
    errorFor,
    fetchComments,
    addComment,
    deleteComment,
  }
})
