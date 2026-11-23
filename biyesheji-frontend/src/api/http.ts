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
  if (!response.ok) {
    throw new ApiError(`请求失败：HTTP ${response.status}`, response.status)
  }

  const body = (await response.json()) as ApiResult<T>
  if (body.code !== 200) {
    throw new ApiError(body.msg || '业务处理失败', body.code)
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
