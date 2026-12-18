import { http } from './http'
import type { PageResult } from './category'

/** 退款记录（订单详情 refundRecord 与列表共用；列表带 orderNo/shopName） */
export interface RefundRecord {
  id: number
  refundNo: string
  subOrderNo: string
  refundAmount: number
  reason?: string
  /** 0待商家审核 1商家同意 2商家拒绝 3待平台介入 4平台同意 5平台拒绝 6已关闭 */
  status: number
  /** 申请前子单状态（1已发货 2已收货） */
  prevSubStatus?: number | null
  merchantReply?: string | null
  appealReason?: string | null
  adminReply?: string | null
  createTime?: string
  /** 所属主订单号（列表返回，孤儿数据为 null） */
  orderNo?: string | null
  /** 所属店铺名（列表返回，孤儿数据为 null） */
  shopName?: string | null
}

/** 退款状态中文名（5=平台已拒绝为系统终态，后续申诉走人工客服） */
export function refundStatusLabel(status?: number): string {
  switch (status) {
    case 0:
      return '待商家审核'
    case 1:
      return '商家同意退款'
    case 2:
      return '商家已拒绝'
    case 3:
      return '待平台介入'
    case 4:
      return '平台同意退款'
    case 5:
      return '平台已拒绝（如需申诉请联系客服）'
    case 6:
      return '已关闭'
    default:
      return '未知'
  }
}

/** 退款状态对应的 el-tag 类型 */
export function refundStatusTagType(status?: number): 'warning' | 'success' | 'info' | 'danger' {
  if (status === 0 || status === 3) return 'warning'
  if (status === 1 || status === 4) return 'success'
  if (status === 2 || status === 5) return 'danger'
  return 'info'
}

/** 退款接口：apply/close/appeal/my 任意登录；audit 仅 MERCHANT；platform 仅 ADMIN；adminPage 管理端 */
export const refundApi = {
  /** 买家对子单申请退款 */
  apply(data: { subId: number; reason: string }): Promise<void> {
    return http.post<void>('/omsRefundRecord/apply', data)
  },

  /** 买家关闭退款申请：撤销待审核(0) / 接受商家拒绝(2) */
  close(id: number): Promise<void> {
    return http.post<void>(`/omsRefundRecord/close/${id}`)
  },

  /** 买家申诉（商家拒绝后申请平台介入） */
  appeal(id: number, appealReason: string): Promise<void> {
    return http.post<void>(`/omsRefundRecord/appeal/${id}`, { appealReason })
  },

  /** 商家审核（仅 MERCHANT，本店子单）：status 1 同意 / 2 拒绝（拒绝必填 merchantReply） */
  audit(id: number, data: { status: 1 | 2; merchantReply?: string }): Promise<void> {
    return http.post<void>(`/omsRefundRecord/audit/${id}`, data)
  },

  /** 平台裁决（仅 ADMIN）：status 4 同意 / 5 拒绝（拒绝必填 adminReply） */
  platform(id: number, data: { status: 4 | 5; adminReply?: string }): Promise<void> {
    return http.post<void>(`/omsRefundRecord/platform/${id}`, data)
  },

  /** 我的退款记录分页 */
  my(params: { current?: number; size?: number } = {}): Promise<PageResult<RefundRecord>> {
    const current = params.current ?? 1
    const size = params.size ?? 10
    return http.get<PageResult<RefundRecord>>(`/omsRefundRecord/my?current=${current}&size=${size}`)
  },

  /** 管理端退款分页（ADMIN 全部；MERCHANT 仅本店；status 可选过滤） */
  adminPage(
    params: { current?: number; size?: number; status?: number } = {},
  ): Promise<PageResult<RefundRecord>> {
    const current = params.current ?? 1
    const size = params.size ?? 10
    const st = params.status != null ? `&status=${params.status}` : ''
    return http.get<PageResult<RefundRecord>>(
      `/omsRefundRecord/admin/page?current=${current}&size=${size}${st}`,
    )
  },
}
