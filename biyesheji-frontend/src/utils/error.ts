import { ElMessage } from 'element-plus'
import { ApiError } from '@/api/http'

/**
 * 统一错误处理（Cart.vue 用；SpuDetail 的 loadDetail 有自己的 notFound 语义，不调用本函数）。
 *
 * @returns true = 已按 401 处理（调用方应提前 return，不要再继续后续逻辑）
 */
export function handleErr(e: unknown, onUnauthorized: () => void): boolean {
  if (e instanceof ApiError) {
    if (e.code === 401) {
      onUnauthorized()
      return true
    }
    ElMessage.error(e.message || '操作失败')
    return false
  }
  ElMessage.error(e instanceof Error ? e.message : '操作失败')
  return false
}
