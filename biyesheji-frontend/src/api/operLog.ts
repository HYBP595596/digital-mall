import { http } from './http'
import type { PageResult } from '@/api/category'

/** 操作日志，对应后端实体 SysOperLog */
export interface OperLog {
  id: number
  title: string
  /** 0其它 1新增 2修改 3删除 4审核 7支付 */
  businessType?: number
  method?: string
  requestMethod?: string
  operName?: string
  operUrl?: string
  operIp?: string
  operTime?: string
}

/** 操作类型中文名 */
export function operLogTypeLabel(type?: number): string {
  switch (type) {
    case 0:
      return '其它'
    case 1:
      return '新增'
    case 2:
      return '修改'
    case 3:
      return '删除'
    case 4:
      return '审核'
    case 7:
      return '支付'
    default:
      return '其它'
  }
}

/** 操作日志接口（仅 ADMIN） */
export const operLogApi = {
  page(params: { current?: number; size?: number; title?: string; operName?: string } = {}): Promise<PageResult<OperLog>> {
    const current = params.current ?? 1
    const size = params.size ?? 10
    let q = `current=${current}&size=${size}`
    if (params.title) q += `&title=${encodeURIComponent(params.title)}`
    if (params.operName) q += `&operName=${encodeURIComponent(params.operName)}`
    return http.get<PageResult<OperLog>>(`/sysOperLog/page?${q}`)
  },
}
