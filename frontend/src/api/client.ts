export interface ApiFieldError {
  field: string
  message: string
}

export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly details?: ApiFieldError[]
  readonly retryAfter?: number

  constructor(status: number, code: string, message: string, details?: ApiFieldError[], retryAfter?: number) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.details = details
    this.retryAfter = retryAfter
  }
}

const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api/v1'

interface ErrorEnvelope {
  error?: {
    code?: string
    message?: string
    details?: ApiFieldError[]
  }
}

function readCookie(name: string): string | null {
  const prefix = `${name}=`
  const row = document.cookie.split('; ').find((item) => item.startsWith(prefix))
  return row ? decodeURIComponent(row.slice(prefix.length)) : null
}

let csrfInitPromise: Promise<void> | null = null

export async function ensureCsrfToken(): Promise<void> {
  if (readCookie('XSRF-TOKEN')) return
  if (!csrfInitPromise) {
    csrfInitPromise = fetch(`${API_BASE}/auth/me`, {
      method: 'GET',
      credentials: 'same-origin',
      headers: { Accept: 'application/json' },
    })
      .then(() => undefined)
      .finally(() => {
        csrfInitPromise = null
      })
  }
  await csrfInitPromise
}

export async function apiRequest<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method ?? 'GET').toUpperCase()
  const isMutation = !['GET', 'HEAD', 'OPTIONS'].includes(method)
  if (isMutation) {
    try {
      await ensureCsrfToken()
    } catch {
      throw new ApiError(0, 'NETWORK_ERROR', '无法连接后端服务，请确认后端已启动')
    }
  }

  const headers = new Headers(init.headers)
  headers.set('Accept', 'application/json')
  if (init.body !== undefined && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  if (isMutation) {
    const token = readCookie('XSRF-TOKEN')
    if (token) headers.set('X-XSRF-TOKEN', token)
  }

  let response: Response
  try {
    response = await fetch(`${API_BASE}${path}`, {
      ...init,
      method,
      credentials: 'same-origin',
      headers,
    })
  } catch {
    throw new ApiError(0, 'NETWORK_ERROR', '无法连接后端服务，请确认后端已启动')
  }

  if (response.status === 204) {
    return undefined as T
  }

  const payload = (await response.json().catch(() => null)) as (ErrorEnvelope & Record<string, unknown>) | null
  if (!response.ok) {
    const error = payload?.error
    const retryHeader = response.headers.get('Retry-After')
    throw new ApiError(
      response.status,
      error?.code ?? `HTTP_${response.status}`,
      error?.message ?? '请求未能完成',
      error?.details,
      retryHeader ? Number.parseInt(retryHeader, 10) : undefined,
    )
  }

  return payload as T
}

export function friendlyErrorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    switch (error.code) {
      case 'EMAIL_ALREADY_EXISTS':
        return '该邮箱已注册，可以直接登录'
      case 'INVALID_CREDENTIALS':
        return '邮箱或密码错误'
      case 'UNAUTHORIZED':
        return '登录状态已失效，请重新登录'
      case 'FORBIDDEN':
        return '没有权限执行此操作'
      case 'CSRF_INVALID':
        return '安全校验已过期，请重试'
      case 'NETWORK_ERROR':
        return error.message
      case 'RATE_LIMITED':
        return error.retryAfter ? `操作过于频繁，请约 ${error.retryAfter} 秒后重试` : '操作过于频繁，请稍后再试'
      case 'VALIDATION_ERROR':
        return error.details?.[0]?.message || '输入内容未通过校验'
      case 'TRACK_NOT_FOUND':
        return '作品不存在或未发布'
      default:
        return error.message || '操作未完成，请稍后重试'
    }
  }
  return '操作未完成，请稍后重试'
}
