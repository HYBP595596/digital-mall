import { http } from './http'
import type { PageResult } from '@/api/category'
import type { Spu } from '@/api/spu'

/** 入驻申请，对应后端实体 UmsShopApply */
export interface ShopApply {
  id: number
  userId: number
  shopName: string
  idCard: string
  /** 0待审核 1通过 2驳回 */
  status: number
  remark?: string
  createTime?: string
  updateTime?: string
}

/** 提交入驻申请请求体 */
export interface ShopApplyPayload {
  shopName: string
  idCard: string
}

/** 入驻审核请求体 */
export interface ShopAuditPayload {
  /** 1 通过 / 2 驳回 */
  status: number
  remark?: string
}

/** 商品审核请求体 */
export interface SpuAuditPayload {
  /** 1 通过 / 2 驳回 */
  auditStatus: number
  auditReason?: string
}

/** 入驻申请状态中文名 */
export function shopApplyStatusLabel(status?: number): string {
  if (status === 0) return '待审核'
  if (status === 1) return '已通过'
  if (status === 2) return '已驳回'
  return '未知'
}

/** 入驻申请状态对应 el-tag 类型 */
export function shopApplyStatusTagType(status?: number): 'warning' | 'success' | 'danger' | 'info' {
  if (status === 0) return 'warning'
  if (status === 1) return 'success'
  if (status === 2) return 'danger'
  return 'info'
}

/** 商家入驻申请接口 */
export const shopApplyApi = {
  /** 提交入驻申请（任意登录用户） */
  apply(data: ShopApplyPayload): Promise<ShopApply> {
    return http.post<ShopApply>('/umsShopApply/apply', data)
  },

  /** 我的申请记录（任意登录用户） */
  my(): Promise<ShopApply[]> {
    return http.get<ShopApply[]>('/umsShopApply/my')
  },

  /** 管理端申请分页（仅 ADMIN） */
  adminPage(params: { current?: number; size?: number; status?: number } = {}): Promise<PageResult<ShopApply>> {
    const current = params.current ?? 1
    const size = params.size ?? 10
    const st = params.status != null ? `&status=${params.status}` : ''
    return http.get<PageResult<ShopApply>>(`/umsShopApply/admin/page?current=${current}&size=${size}${st}`)
  },

  /** 入驻审核（仅 ADMIN）：status=1 通过 / 2 驳回（驳回必须 remark） */
  audit(id: number, data: ShopAuditPayload): Promise<void> {
    return http.post<void>(`/umsShopApply/audit/${id}`, data)
  },
}

/** 商品审核接口（仅 ADMIN） */
export const spuAuditApi = {
  /** 待审商品分页（复用 admin/page?auditStatus=0） */
  pendingPage(params: { current?: number; size?: number } = {}): Promise<PageResult<Spu>> {
    const current = params.current ?? 1
    const size = params.size ?? 10
    return http.get<PageResult<Spu>>(`/pmsSpu/admin/page?current=${current}&size=${size}&auditStatus=0`)
  },

  /** 商品审核：auditStatus=1 通过（同时上架）/ 2 驳回（auditReason 必填） */
  audit(id: number, data: SpuAuditPayload): Promise<void> {
    return http.post<void>(`/pmsSpu/audit/${id}`, data)
  },
}
