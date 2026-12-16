import { http } from './http'

/** 商品分类，对应后端实体 PmsCategory */
export interface Category {
  id: number
  parentId: number
  name: string
  level: number
  icon?: string
  sort?: number
  createTime?: string
  updateTime?: string
}

/** 分页结构，对应 MyBatis-Plus 的 IPage */
export interface PageResult<T> {
  records: T[]
  total: number
  size: number
  current: number
  pages: number
}

/** 分类相关接口 */
export const categoryApi = {
  /** 全部未删除分类（按 sort 升序） */
  list(): Promise<Category[]> {
    return http.get<Category[]>('/categories')
  },

  /** 分页查询 */
  page(current = 1, size = 10): Promise<PageResult<Category>> {
    return http.get<PageResult<Category>>(`/categories/page?current=${current}&size=${size}`)
  },

  /** 按 id 查询 */
  detail(id: number): Promise<Category> {
    return http.get<Category>(`/categories/${id}`)
  },

  /**
   * 新增或更新分类。
   * 后端用一个接口同时处理：带 id 就是更新，不带 id 就是新增。
   */
  save(data: Partial<Category>): Promise<Category> {
    return http.post<Category>('/categories', data)
  },
}
