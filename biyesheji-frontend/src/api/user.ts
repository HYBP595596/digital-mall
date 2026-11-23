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

/** 登录响应 */
export interface LoginResult {
  token: string
  userInfo: UserInfo
}

export const userApi = {
  /** 登录，成功后自动把 token 存进 localStorage */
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
}

export const userRegister = (data: LoginDTO) => userApi.register(data)
export const userLogin = (data: LoginDTO) => userApi.login(data)