import { http } from './http'

/** 购物车列表的一项，对应后端 CartItemVO */
export interface CartItem {
  cartId: number
  spuId: number
  shopId: number
  skuId: number
  skuCode?: string
  skuName?: string
  skuImage?: string | null
  spuName?: string
  price?: number
  quantity: number
  stock?: number
  subtotal?: number
  /** false = 已失效（下架/删/售罄/超库存），前端打标并禁止下单 */
  valid: boolean
}

/** 购物车按店铺分组，对应后端 CartShopGroup */
export interface CartShopGroup {
  shopId: number
  shopName: string
  shopStatus?: number
  items: CartItem[]
}

/** 加购结果，对应后端 CartAddResult */
export interface CartAddResult {
  cartId: number
  quantity: number
  adjusted: boolean
  message?: string
}

/** 购物车接口（均需登录，userId 由后端从 JWT 取） */
export const cartApi = {
  /** 加购（超库存封顶，返回 adjusted/quantity） */
  add(data: { skuId: number; quantity?: number }): Promise<CartAddResult> {
    return http.post<CartAddResult>('/omsCart', data)
  },

  /** 我的购物车列表（按店铺分组） */
  list(): Promise<CartShopGroup[]> {
    return http.get<CartShopGroup[]>('/omsCart')
  },

  /** 改数量 */
  update(id: number, quantity: number): Promise<void> {
    return http.put<void>(`/omsCart/${id}`, { quantity })
  },

  /** 删单项（逻辑删除） */
  remove(id: number): Promise<void> {
    return http.delete<void>(`/omsCart/${id}`)
  },

  /** 清空购物车（逻辑删除） */
  clear(): Promise<void> {
    return http.delete<void>('/omsCart')
  },
}
