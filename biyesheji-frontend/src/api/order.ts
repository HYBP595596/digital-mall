import { http } from './http'
import type { PageResult } from './category'

/** 收货地址，对应后端实体 UmsAddress */
export interface Address {
  id: number
  userId: number
  receiver: string
  phone: string
  province?: string
  city?: string
  detailAddress: string
  isDefault?: number
}

/** 提交订单请求体 */
export interface OrderSubmitPayload {
  addressId: number
  remark?: string
}

/** 提交订单结果 */
export interface OrderSubmitResult {
  mainId: number
  orderNo: string
  payAmount: number
}

/** 模拟支付结果 */
export interface OrderPayResult {
  orderNo: string
  status: number
  payStatus: number
  payTime?: string
}

/** 主订单，对应后端实体 OmsOrderMain（只声明前端用到的字段） */
export interface OrderMain {
  id: number
  orderNo: string
  userId?: number
  totalAmount: number
  freightAmount?: number
  discountAmount?: number
  payAmount: number
  refundAmount?: number
  status: number
  payStatus: number
  payTime?: string
  closeTime?: string
  addressSnapshot?: string
  remark?: string
  createTime?: string
  updateTime?: string
}

/** 订单明细，对应后端实体 OmsOrderItem */
export interface OrderItem {
  id: number
  mainId: number
  subId: number
  skuId: number
  spuId: number
  skuName: string
  skuImage?: string
  specJson?: string
  price: number
  quantity: number
  realAmount: number
}

/** 子订单 + 明细，对应后端 OrderSubVO */
export interface OrderSub {
  subId: number
  subOrderNo: string
  shopId: number
  shopName?: string
  status: number
  items: OrderItem[]
}

/** 订单详情，对应后端 OrderDetailVO：{ main, subs } */
export interface OrderDetail {
  main: OrderMain
  subs: OrderSub[]
}

/** 主订单状态中文名（0待付款 1待发货 2部分发货 3已发货 4已完成 5已取消） */
export function orderStatusLabel(status?: number): string {
  switch (status) {
    case 0:
      return '待付款'
    case 1:
      return '待发货'
    case 2:
      return '部分发货'
    case 3:
      return '已发货'
    case 4:
      return '已完成'
    case 5:
      return '已取消'
    default:
      return '未知'
  }
}

/** 主订单状态对应的 el-tag 类型 */
export function orderStatusTagType(status?: number): 'warning' | 'success' | 'info' | 'danger' {
  if (status === 0) return 'warning'
  if (status === 1 || status === 4) return 'success'
  if (status === 5) return 'info'
  return 'danger'
}

/** 我的收货地址接口 */
export const addressApi = {
  list(): Promise<Address[]> {
    return http.get<Address[]>('/umsAddress/my')
  },
}

/** 订单接口（均需登录，userId 由后端从 JWT 取） */
export const orderApi = {
  /** 提交订单：整车结算（购物车全部项） */
  submit(data: OrderSubmitPayload): Promise<OrderSubmitResult> {
    return http.post<OrderSubmitResult>('/omsOrderMain/submit', data)
  },

  /** 模拟支付 */
  pay(orderNo: string, payMethod = 'SIMULATED'): Promise<OrderPayResult> {
    return http.post<OrderPayResult>('/omsOrderMain/pay', { orderNo, payMethod })
  },

  /** 我的订单分页（仅主订单） */
  my(params: { current?: number; size?: number } = {}): Promise<PageResult<OrderMain>> {
    const current = params.current ?? 1
    const size = params.size ?? 10
    return http.get<PageResult<OrderMain>>(`/omsOrderMain/my?current=${current}&size=${size}`)
  },

  /** 订单详情（主单 + 子单 + 明细；非本人 404） */
  detail(orderNo: string): Promise<OrderDetail> {
    return http.get<OrderDetail>(`/omsOrderMain/${orderNo}`)
  },

  /** 取消未支付订单（回补库存） */
  cancel(orderNo: string): Promise<void> {
    return http.post<void>(`/omsOrderMain/cancel/${orderNo}`)
  },

  /** 管理端订单分页（ADMIN 全部；MERCHANT 仅含本店子单的订单；status 可选过滤） */
  adminPage(params: { current?: number; size?: number; status?: number } = {}): Promise<PageResult<OrderMain>> {
    const current = params.current ?? 1
    const size = params.size ?? 10
    const st = params.status != null ? `&status=${params.status}` : ''
    return http.get<PageResult<OrderMain>>(`/omsOrderMain/admin/page?current=${current}&size=${size}${st}`)
  },

  /** 管理端订单详情（ADMIN 全部子单；MERCHANT 只返回本店子单/明细，无本店子单 404） */
  adminDetail(orderNo: string): Promise<OrderDetail> {
    return http.get<OrderDetail>(`/omsOrderMain/admin/${orderNo}`)
  },
}
