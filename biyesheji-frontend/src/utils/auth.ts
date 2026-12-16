/**
 * 登录会话工具。
 *
 * 统一管理 localStorage 里的三个键：token / userInfo / role，
 * 避免各组件到处硬编码 key、读写不一致。
 */
import { clearToken, getToken, setToken } from '@/api/http'

const USER_KEY = 'userInfo'
const ROLE_KEY = 'role'

export type UserRole = 'ADMIN' | 'MERCHANT' | 'USER'

export interface CurrentUser {
  id?: number
  username?: string
  nickname?: string
  phone?: string
  avatar?: string
  status?: number
}

/** 登录成功后保存整个会话 */
export function saveSession(token: string, userInfo: CurrentUser, role: string) {
  setToken(token)
  localStorage.setItem(USER_KEY, JSON.stringify(userInfo ?? {}))
  localStorage.setItem(ROLE_KEY, role || 'USER')
}

/** 取当前角色，没有则按普通用户处理 */
export function getRole(): UserRole {
  const role = localStorage.getItem(ROLE_KEY)
  return role === 'ADMIN' || role === 'MERCHANT' ? role : 'USER'
}

/** 取缓存的用户信息（可能为空对象） */
export function getUserInfo(): CurrentUser {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) return {}
  try {
    return JSON.parse(raw) as CurrentUser
  } catch {
    return {}
  }
}

/** 是否已登录（有 token 即视为登录过，真正有效性由后端校验） */
export function isLoggedIn(): boolean {
  return !!getToken()
}

/** 是否后台用户（管理员 / 商家） */
export function isBackOffice(): boolean {
  return getRole() === 'ADMIN' || getRole() === 'MERCHANT'
}

/** 角色中文名 */
export function roleLabel(role: string = getRole()): string {
  if (role === 'ADMIN') return '管理员'
  if (role === 'MERCHANT') return '商家'
  return '普通用户'
}

/** 退出登录：清空 token / userInfo / role */
export function clearSession() {
  clearToken()
  localStorage.removeItem(USER_KEY)
  localStorage.removeItem(ROLE_KEY)
}
