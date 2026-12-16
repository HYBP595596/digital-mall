import { http, setToken } from './http'

/** 登录请求参数 */
export interface LoginDTO {
  username: string
  password: string
}

/** 后端返回的用户信息（不含密码） */
export interface UserInfo {
  id: number
  username: string
  nickname?: string
  phone?: string
  avatar?: string
  status?: number
  createTime?: string
}

/** 角色编码 */
export type RoleCode = 'ADMIN' | 'MERCHANT' | 'USER'

/** 登录响应：token + 用户信息 + 角色 */
export interface LoginResult {
  token: string
  userInfo: UserInfo
  role: RoleCode
}

export const userApi = {
  /**
   * 登录。
   * <p>
   * 只负责调接口并把 token 写进 localStorage；
   * userInfo / role 的保存与跳转由 Login.vue 交给 utils/auth 处理。
   */
  async login(data: LoginDTO): Promise<LoginResult> {
    const result = await http.post<LoginResult>('/sysUser/login', data)
    if (result?.token) {
      setToken(result.token)
    }
    return result
  },

  /** 注册 */
  register(data: LoginDTO): Promise<UserInfo> {
    return http.post<UserInfo>('/sysUser/register', data)
  },

  /** 当前登录用户信息（需要 token） */
  info(): Promise<UserInfo> {
    return http.get<UserInfo>('/sysUser/info')
  },
}

export const userRegister = (data: LoginDTO) => userApi.register(data)
export const userLogin = (data: LoginDTO) => userApi.login(data)
export const userInfoApi = () => userApi.info()
