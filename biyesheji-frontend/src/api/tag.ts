import { http } from './http'

/** 标签，对应后端实体 PmsTag */
export interface Tag {
  id: number
  name: string
  /** 1=官方参数值 2=商家自定义参数值 3=商家特点标签 */
  sourceType?: number
  createTime?: string
}

/** 标签来源中文名 */
export function tagSourceLabel(sourceType?: number): string {
  if (sourceType === 1) return '官方参数'
  if (sourceType === 2) return '自定义参数'
  if (sourceType === 3) return '特点标签'
  return '标签'
}

/** 标签相关接口 */
export const tagApi = {
  /** 标签模糊搜索（公开；自动补全用） */
  search(keyword: string, limit = 10): Promise<Tag[]> {
    return http.get<Tag[]>(`/pmsTag/search?keyword=${encodeURIComponent(keyword)}&limit=${limit}`)
  },

  /** 某商品的全部标签（公开） */
  spuTags(spuId: number): Promise<Tag[]> {
    return http.get<Tag[]>(`/pmsSpuTag/spu/${spuId}`)
  },
}
