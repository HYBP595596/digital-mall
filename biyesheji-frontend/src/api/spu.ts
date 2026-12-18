import { http } from './http'
import type { PageResult } from './category'

/** 商品 SPU，对应后端实体 PmsSpu */
export interface Spu {
  id: number
  shopId: number
  categoryId: number
  brandId?: number
  name: string
  subtitle?: string
  mainImage?: string
  images?: string
  description?: string
  minPrice?: number
  maxPrice?: number
  sales?: number
  auditStatus?: number
  auditReason?: string
  status?: number
  createTime?: string
  updateTime?: string
}

/** 筛选面板的一项：参数项 + 官方选项，对应后端 ParamPanelVO */
export interface ParamPanelItem {
  paramItemId: number
  name: string
  options: string[]
  isGeneric?: number
}

/** 详情页参数值，对应后端 SpuParamValueVO */
export interface SpuParamValue {
  paramItemId: number
  name: string
  paramValue: string
  /** true = 不在官方选项里的自定义值 */
  isCustom: boolean
}

/** 发布商品 - SKU 输入 */
export interface SkuInput {
  skuCode?: string
  skuName: string
  /** 规格 JSON 字符串，如 {"颜色":"黑色","内存":"12+256G"} */
  specJson: string
  image?: string
  price: number
  stock: number
}

/** 发布商品 - 参数值输入 */
export interface ParamValueInput {
  paramItemId: number
  paramValue: string
}

/** 发布商品请求体，对应后端 SpuPublishDTO */
export interface SpuPublishPayload {
  name: string
  subtitle?: string
  categoryId: number
  brandId?: number
  mainImage?: string
  images?: string
  description?: string
  /** 仅 ADMIN 使用；商家忽略（自动取自己店铺） */
  shopId?: number
  skuList: SkuInput[]
  paramValues?: ParamValueInput[]
  featureTags?: string[]
}

/** 商品 SKU，对应后端实体 PmsSku */
export interface Sku {
  id: number
  spuId: number
  shopId: number
  skuCode?: string
  skuName?: string
  specJson?: string
  image?: string | null
  price?: number
  stock?: number
}

/** 品牌，对应后端实体 PmsBrand */
export interface Brand {
  id: number
  name: string
  logo?: string
}

/** 单个参数筛选条件，对应后端 SpuFilterRequest.ParamCond */
export interface ParamCond {
  paramItemName: string
  value: string
}

/** 商品筛选请求体 */
export interface SpuFilterRequest {
  categoryId?: number | null
  params?: ParamCond[]
  tagKeyword?: string
  current?: number
  size?: number
}

/** 商品搜索请求体 */
export interface SearchRequest {
  keyword?: string
  current?: number
  size?: number
}

/** 商品相关接口 */
export const spuApi = {
  /** 分页 + 关键字搜索（公开；只返回已审核上架；只匹配 name） */
  page(current = 1, size = 10, keyword?: string): Promise<PageResult<Spu>> {
    const kw = keyword ? `&keyword=${encodeURIComponent(keyword)}` : ''
    return http.get<PageResult<Spu>>(`/pmsSpu/page?current=${current}&size=${size}${kw}`)
  },

  /** 商品详情（公开） */
  detail(id: number): Promise<Spu> {
    return http.get<Spu>(`/pmsSpu/${id}`)
  },

  /** 筛选面板：某分类下的参数项 + 官方选项（公开） */
  paramPanel(categoryId: number): Promise<ParamPanelItem[]> {
    return http.get<ParamPanelItem[]>(`/pmsParamItem/panel/${categoryId}`)
  },

  /** 某商品的参数值 + 参数名（公开） */
  paramValues(spuId: number): Promise<SpuParamValue[]> {
    return http.get<SpuParamValue[]>(`/pmsSpuParamValue/spu/${spuId}`)
  },

  /** 全部品牌（公开） */
  brands(): Promise<Brand[]> {
    return http.get<Brand[]>('/pmsBrand')
  },

  /** 品牌详情（公开） */
  brandDetail(id: number): Promise<Brand> {
    return http.get<Brand>(`/pmsBrand/${id}`)
  },

  /** 商品筛选（需登录；只返回已审核通过且上架的商品） */
  filter(req: SpuFilterRequest): Promise<PageResult<Spu>> {
    return http.post<PageResult<Spu>>('/pmsSpu/filter', req)
  },

  /** 商品搜索（需登录；关键词可空格分词，匹配名称/副标题/分类名/参数值/标签） */
  search(req: SearchRequest): Promise<PageResult<Spu>> {
    return http.post<PageResult<Spu>>('/pmsSpu/search', req)
  },

  /** 发布商品（商家/管理员；一次提交 SPU+SKU+参数值+标签；强制待审、下架、销量归零） */
  publish(payload: SpuPublishPayload): Promise<Spu> {
    return http.post<Spu>('/pmsSpu/publish', payload)
  },
}

/** SKU 相关接口 */
export const skuApi = {
  /** 某商品的 SKU 列表（公开；父商品未公开返回空列表） */
  skus(spuId: number): Promise<Sku[]> {
    return http.get<Sku[]>(`/pmsSku/spu/${spuId}`)
  },
}
