/**
 * 统一请求封装。
 *
 * 使用浏览器原生 fetch，不依赖 axios，因此无需额外安装依赖。
 * 后端所有接口返回统一结构 { code, msg, data }，
 * 这里负责拆包：成功返回 data，失败抛出 ApiError。
 *
 * token 存在 localStorage.token，请求时自动带 Authorization: Bearer xxx，
 * 收到 401 时抛出 ApiError(401)，由调用方决定是否跳登录页。
 *
 * 开发期请求路径是 /api/**，由 vite.config.ts 里的 proxy 去掉 /api 前缀后
 * 转发到 http://localhost:8081（后端端口），因此不存在跨域问题。
 */

/** 后端统一返回结构，对应 Java 的 Result<T> */
export interface ApiResult<T> {
  code: number
  msg: string
  data: T
}

/** 接口异常 */
export class ApiError extends Error {
  readonly code: number

  constructor(message: string, code: number) {
    super(message)
    this.name = 'ApiError'
    this.code = code
  }
}

const BASE_URL = '/api'
const TOKEN_KEY = 'token'

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token: string) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
}

/** 解析 JWT 的 payload（不校验签名，只用于前端判断 token 是否带 role claim） */
function readTokenPayload(): Record<string, unknown> | null {
  const token = getToken()
  if (!token) return null
  const parts = token.split('.')
  // 必须是 header.payload.signature 三段，否则直接当非法 token
  if (parts.length !== 3 || !parts[1]) return null
  try {
    // Base64URL → Base64，并补齐 padding
    const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/')
    const padded = base64 + '='.repeat((4 - (base64.length % 4)) % 4)
    const json = new TextDecoder().decode(
      Uint8Array.from(atob(padded), (c) => c.charCodeAt(0)),
    )
    const payload: unknown = JSON.parse(json)
    // 只接受对象（JWT payload 一定是对象），避免 localStorage 被塞成字符串/数字时出错
    return payload && typeof payload === 'object'
      ? (payload as Record<string, unknown>)
      : null
  } catch {
    // atob / TextDecoder / JSON.parse 任何一步失败都返回 null，不影响正常请求
    return null
  }
}

/** 当前 token 是否带 role claim（角色校验上线前签发的旧 token 没有） */
function hasRoleClaim(): boolean {
  const payload = readTokenPayload()
  return !!payload && typeof payload.role === 'string' && payload.role.length > 0
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    // 显式声明只接受 JSON，避免服务端内容协商失败返回 406
    Accept: 'application/json',
    ...((init.headers as Record<string, string>) ?? {}),
  }
  const token = getToken()
  if (token) {
    headers['Authorization'] = `Bearer ${token}`
  }

  const response = await fetch(`${BASE_URL}${path}`, { ...init, headers })

  if (response.status === 401) {
    clearToken()
    throw new ApiError('登录已过期，请重新登录', 401)
  }
  // 403 且 token 没有 role claim：属于角色校验上线前签发的旧 token，
  // 清掉本地会话并回登录页重新登录（新 token 会带 role）
  if (response.status === 403 && !hasRoleClaim()) {
    clearToken()
    localStorage.removeItem('userInfo')
    localStorage.removeItem('role')
    window.location.href = '/login'
    throw new ApiError('登录状态已失效，请重新登录', 401)
  }
  if (!response.ok) {
    // 403 等情况：尝试解析后端统一结构里的 msg（body 只能读一次，这里提前读掉）
    const errBody = (await response.json().catch(() => null)) as ApiResult<T> | null
    throw new ApiError(
      errBody?.msg || `请求失败：HTTP ${response.status}`,
      errBody?.code ?? response.status,
    )
  }

  const body = (await response.json()) as ApiResult<T>
  if (body.code !== 200) {
    throw new ApiError(body.msg || '业务处理失败', body.code)
  }
  return body.data
}

/** 文件上传结果（/file/upload 返回） */
export interface UploadResult {
  url: string
  filename: string
}

/**
 * 上传图片（FormData）。
 * 不能走 request()/http.post —— 那里固定 Content-Type: application/json 并 JSON.stringify；
 * FormData 必须让浏览器自动带 multipart boundary，所以这里直接用 fetch。
 */
export async function uploadFile(file: File): Promise<UploadResult> {
  const fd = new FormData()
  fd.append('file', file)
  const headers: Record<string, string> = {}
  const token = getToken()
  if (token) {
    headers['Authorization'] = `Bearer ${token}`
  }
  const response = await fetch(`${BASE_URL}/file/upload`, {
    method: 'POST',
    headers,
    body: fd,
  })
  if (response.status === 401) {
    clearToken()
    throw new ApiError('登录已过期，请重新登录', 401)
  }
  if (!response.ok) {
    const errBody = (await response.json().catch(() => null)) as ApiResult<unknown> | null
    throw new ApiError(
      errBody?.msg || `上传失败：HTTP ${response.status}`,
      errBody?.code ?? response.status,
    )
  }
  const body = (await response.json()) as ApiResult<UploadResult>
  if (body.code !== 200) {
    throw new ApiError(body.msg || '上传失败', body.code)
  }
  return body.data
}

export const http = {
  get<T>(path: string): Promise<T> {
    return request<T>(path)
  },
  post<T>(path: string, data?: unknown): Promise<T> {
    return request<T>(path, { method: 'POST', body: JSON.stringify(data ?? {}) })
  },
  put<T>(path: string, data?: unknown): Promise<T> {
    return request<T>(path, { method: 'PUT', body: JSON.stringify(data ?? {}) })
  },
  delete<T>(path: string): Promise<T> {
    return request<T>(path, { method: 'DELETE' })
  },
}
