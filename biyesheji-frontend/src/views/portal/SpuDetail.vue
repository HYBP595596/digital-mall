<template>
  <div class="detail-page">
    <header class="navbar">
      <el-button link type="primary" @click="router.push('/')">← 返回首页</el-button>
      <div class="brand">数码商城 · 商品详情</div>
      <span class="spacer" />
      <el-button link @click="goCart">购物车</el-button>
      <el-button link @click="goOrders">我的订单</el-button>
      <el-button v-if="!isBackOffice()" link @click="goShopApply">申请入驻</el-button>
      <span class="user">{{ userInfo.nickname || userInfo.username || '游客' }}</span>
    </header>

    <main v-loading="loading" class="content">
      <el-result
        v-if="notFound"
        icon="warning"
        title="商品不存在"
        sub-title="该商品可能已下架或被删除"
      >
        <template #extra>
          <el-button type="primary" @click="router.push('/')">返回首页</el-button>
        </template>
      </el-result>

      <template v-else-if="spu">
        <!-- 区块 1：基本信息 -->
        <el-card shadow="never" class="block">
          <template #header><span class="block-title">基本信息</span></template>
          <div class="head-row">
            <div class="cover">{{ spu.name?.slice(0, 2) || '数码' }}</div>
            <div class="meta">
              <h2 class="title">{{ spu.name }}</h2>
              <p class="subtitle">{{ spu.subtitle || '—' }}</p>
              <p class="price">{{ priceText }}</p>
              <p class="desc">{{ spu.description || '暂无商品描述' }}</p>
              <div class="facts">
                <span>分类：{{ categoryName || '—' }}</span>
                <span>品牌：{{ brand?.name || '—' }}</span>
                <span>销量：{{ spu.sales ?? 0 }}</span>
                <span>状态：{{ spuStatusText }}</span>
              </div>
            </div>
          </div>
        </el-card>

        <!-- 区块 2：选择规格 + 加入购物车 -->
        <el-card v-if="skuLoading" shadow="never" class="block sku-area">
          <template #header><span class="block-title">选择规格</span></template>
          <el-skeleton :rows="3" animated />
        </el-card>
        <el-card v-else-if="skus.length" shadow="never" class="block sku-area">
          <template #header><span class="block-title">选择规格</span></template>
          <div class="sku-list">
            <el-radio-group v-model="selectedSkuId">
              <el-radio-button
                v-for="s in skus"
                :key="s.id"
                :value="s.id"
                :disabled="(s.stock ?? 0) <= 0"
              >
                {{ s.skuName || `SKU#${s.id}` }}
                <span v-if="(s.stock ?? 0) <= 0" class="sold-out">（售罄）</span>
              </el-radio-button>
            </el-radio-group>
          </div>
          <div v-if="selectedSku" class="sku-info">
            <span class="sku-price">¥{{ selectedSku.price ?? '-' }}</span>
            <span class="sku-stock">库存 {{ selectedSku.stock ?? 0 }}</span>
          </div>
          <div class="qty-row">
            <span class="qty-label">数量</span>
            <el-input-number v-model="qty" :min="1" :max="selectedSku?.stock ?? 1" />
            <el-button
              type="primary"
              :disabled="!selectedSku || (selectedSku.stock ?? 0) <= 0"
              @click="onAddCart"
            >
              加入购物车
            </el-button>
          </div>
        </el-card>
        <el-card v-else shadow="never" class="block sku-area">
          <template #header><span class="block-title">选择规格</span></template>
          <el-empty description="暂无可选规格" :image-size="60" />
        </el-card>

        <!-- 区块 3：商品参数（官方选项值 / 自定义值） -->
        <el-card shadow="never" class="block">
          <template #header><span class="block-title">商品参数</span></template>
          <div v-if="paramValues.length === 0" class="empty-tip">暂无参数信息</div>
          <table v-else class="param-table">
            <tbody>
              <tr v-for="(p, idx) in paramValues" :key="idx">
                <td class="param-name">{{ p.name || '—' }}</td>
                <td class="param-value">
                  <span>{{ p.paramValue }}</span>
                  <el-tag
                    v-if="p.isCustom"
                    size="small"
                    type="warning"
                    effect="plain"
                    class="custom-tag"
                  >
                    自定义
                  </el-tag>
                </td>
              </tr>
            </tbody>
          </table>
        </el-card>

        <!-- 区块 4：商品标签 -->
        <el-card shadow="never" class="block">
          <template #header><span class="block-title">商品标签</span></template>
          <div v-if="tags.length === 0" class="empty-tip">暂无标签</div>
          <div v-else class="tag-list">
            <el-tag
              v-for="t in tags"
              :key="t.id"
              :type="tagType(t.sourceType)"
              effect="plain"
            >
              {{ t.name }}
              <span class="tag-src">· {{ tagSourceLabel(t.sourceType) }}</span>
            </el-tag>
          </div>
        </el-card>

        <!-- 区块 5：品牌信息 -->
        <el-card shadow="never" class="block">
          <template #header><span class="block-title">品牌信息</span></template>
          <div v-if="!brand" class="empty-tip">暂无品牌信息</div>
          <div v-else class="brand-row">
            <img v-if="brand.logo" :src="brand.logo" alt="brand logo" class="brand-logo" />
            <div v-else class="brand-logo placeholder">{{ brand.name?.slice(0, 1) || '品' }}</div>
            <div>
              <div class="brand-name">{{ brand.name }}</div>
              <div class="brand-id">品牌 ID：{{ brand.id }}</div>
            </div>
          </div>
        </el-card>
      </template>
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ApiError } from '@/api/http'
import { categoryApi } from '@/api/category'
import { skuApi, spuApi, type Brand, type Sku, type Spu, type SpuParamValue } from '@/api/spu'
import { tagApi, tagSourceLabel, type Tag } from '@/api/tag'
import { cartApi } from '@/api/cart'
import { handleErr } from '@/utils/error'
import { getUserInfo, isBackOffice, isLoggedIn, type CurrentUser } from '@/utils/auth'

const route = useRoute()
const router = useRouter()
const userInfo = ref<Partial<CurrentUser>>(getUserInfo())

const loading = ref(false)
const notFound = ref(false)
const spu = ref<Spu | null>(null)
const paramValues = ref<SpuParamValue[]>([])
const tags = ref<Tag[]>([])
const brand = ref<Brand | null>(null)
const categoryName = ref('')

// SKU 选择区状态
const skus = ref<Sku[]>([])
const skuLoading = ref(false)
const selectedSkuId = ref<number | undefined>(undefined)
const qty = ref(1)

const selectedSku = computed(
  () => skus.value.find((s) => s.id === selectedSkuId.value) ?? null,
)

const spuId = computed(() => Number(route.params.id))

const priceText = computed(() => {
  const s = spu.value
  if (!s) return ''
  if (s.minPrice == null && s.maxPrice == null) return '价格待定'
  const min = s.minPrice ?? s.maxPrice
  const max = s.maxPrice ?? s.minPrice
  return min === max ? `¥${min}` : `¥${min} ~ ¥${max}`
})

const spuStatusText = computed(() => {
  const s = spu.value
  if (!s) return '—'
  const audit =
    s.auditStatus === 1 ? '已通过' : s.auditStatus === 0 ? '待审核' : s.auditStatus === 2 ? '已驳回' : '未知'
  const status = s.status === 1 ? '已上架' : s.status === 0 ? '已下架' : '未知'
  return `${audit} / ${status}`
})

const tagType = (sourceType?: number): 'success' | 'warning' | 'info' => {
  if (sourceType === 1) return 'success'
  if (sourceType === 2) return 'warning'
  return 'info'
}

const loadCategoryName = async (categoryId?: number) => {
  if (categoryId == null) return
  try {
    const c = await categoryApi.detail(categoryId)
    categoryName.value = c?.name || ''
  } catch {
    try {
      const list = await categoryApi.list()
      categoryName.value = list.find((x) => x.id === categoryId)?.name || ''
    } catch {
      categoryName.value = ''
    }
  }
}

const loadDetail = async () => {
  const id = spuId.value
  if (!Number.isFinite(id) || id <= 0) {
    notFound.value = true
    return
  }

  loading.value = true
  notFound.value = false
  skuLoading.value = true

  // 加载前清空旧状态（切 SPU 不残留）
  spu.value = null
  paramValues.value = []
  tags.value = []
  brand.value = null
  categoryName.value = ''
  skus.value = []
  selectedSkuId.value = undefined
  qty.value = 1

  try {
    // SKU 只依赖 id，一并并行加载；类型相关的接口失败不影响主体展示
    const [detail, values, tagList, skuList] = await Promise.all([
      spuApi.detail(id),
      spuApi.paramValues(id).catch(() => [] as SpuParamValue[]),
      tagApi.spuTags(id).catch(() => [] as Tag[]),
      skuApi.skus(id).catch(() => [] as Sku[]),
    ])
    spu.value = detail
    paramValues.value = values
    tags.value = tagList
    skus.value = skuList

    // 补充信息：分类名 / 品牌详情（brandId 要等 detail 返回后才拿得到）
    void loadCategoryName(detail.categoryId)
    if (detail.brandId != null) {
      brand.value = await spuApi.brandDetail(detail.brandId).catch(() => null)
    } else {
      brand.value = null
    }

    // 默认选第一个有库存的 SKU
    const first = skuList.find((s) => (s.stock ?? 0) > 0)
    selectedSkuId.value = first?.id
  } catch (e) {
    if (e instanceof ApiError && e.code === 401) {
      router.push({ path: '/login', query: { redirect: route.fullPath } })
      return
    }
    notFound.value = true
    ElMessage.warning(e instanceof Error ? e.message : '商品不存在')
  } finally {
    loading.value = false
    skuLoading.value = false
  }
}

const goCart = () => {
  if (!isLoggedIn()) {
    ElMessage.info('请先登录')
    router.push({ path: '/login', query: { redirect: '/cart' } })
    return
  }
  router.push('/cart')
}

const goOrders = () => {
  if (!isLoggedIn()) {
    ElMessage.info('请先登录')
    router.push({ path: '/login', query: { redirect: '/orders' } })
    return
  }
  router.push('/orders')
}

const goShopApply = () => {
  if (!isLoggedIn()) {
    ElMessage.info('请先登录')
    router.push({ path: '/login', query: { redirect: '/shop-apply' } })
    return
  }
  router.push('/shop-apply')
}

const onAddCart = async () => {
  if (!isLoggedIn()) {
    ElMessage.warning('请先登录')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (!selectedSkuId.value) return
  try {
    const r = await cartApi.add({ skuId: selectedSkuId.value, quantity: qty.value })
    if (r.adjusted) ElMessage.warning(r.message || '库存不足，已调整数量')
    else ElMessage.success('已加入购物车')
  } catch (e) {
    handleErr(e, () => router.push('/login'))
  }
}

watch(
  () => route.params.id,
  () => {
    if (route.name === 'SpuDetail') loadDetail()
  },
)

// 切换 SKU 时把数量夹取到新 SKU 的库存范围
watch(selectedSkuId, () => {
  qty.value = Math.min(qty.value, selectedSku.value?.stock ?? 1)
  if (qty.value < 1) qty.value = 1
})

onMounted(loadDetail)
</script>

<style scoped>
.detail-page {
  min-height: 100vh;
  background: #f5f7fa;
}
.navbar {
  height: 60px;
  padding: 0 24px;
  background: #fff;
  border-bottom: 1px solid #e6e6e6;
  display: flex;
  align-items: center;
  gap: 16px;
}
.brand {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}
.spacer {
  flex: 1;
}
.user {
  color: #606266;
  font-size: 14px;
}
.content {
  max-width: 900px;
  margin: 0 auto;
  padding: 16px 24px 32px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.block :deep(.el-card__header) {
  padding: 10px 16px;
}
.block-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.head-row {
  display: flex;
  gap: 20px;
}
.cover {
  width: 180px;
  height: 180px;
  flex-shrink: 0;
  border-radius: 6px;
  background: linear-gradient(135deg, #e8f1ff, #d3e3ff);
  color: #4a7dd6;
  font-size: 34px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
}
.meta {
  flex: 1;
  min-width: 0;
}
.title {
  margin: 0 0 6px;
  font-size: 20px;
  color: #303133;
}
.subtitle {
  margin: 0 0 8px;
  color: #909399;
  font-size: 13px;
}
.price {
  margin: 0 0 10px;
  font-size: 20px;
  font-weight: 600;
  color: #f56c6c;
}
.desc {
  margin: 0 0 10px;
  color: #606266;
  font-size: 13px;
  line-height: 1.6;
}
.facts {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 20px;
  color: #606266;
  font-size: 13px;
}
.empty-tip {
  color: #909399;
  font-size: 13px;
}
.sku-list {
  margin-bottom: 12px;
}
.sold-out {
  color: #909399;
  font-size: 12px;
}
.sku-info {
  display: flex;
  align-items: baseline;
  gap: 16px;
  margin-bottom: 12px;
}
.sku-price {
  font-size: 18px;
  font-weight: 600;
  color: #f56c6c;
}
.sku-stock {
  font-size: 13px;
  color: #606266;
}
.qty-row {
  display: flex;
  align-items: center;
  gap: 12px;
}
.qty-label {
  font-size: 13px;
  color: #606266;
}
.param-table {
  width: 100%;
  border-collapse: collapse;
}
.param-table td {
  padding: 9px 12px;
  border: 1px solid #ebeef5;
  font-size: 13px;
  color: #303133;
}
.param-name {
  width: 220px;
  background: #fafafa;
  color: #606266;
}
.custom-tag {
  margin-left: 8px;
}
.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.tag-src {
  color: #909399;
  font-size: 12px;
  margin-left: 3px;
}
.brand-row {
  display: flex;
  align-items: center;
  gap: 14px;
}
.brand-logo {
  width: 48px;
  height: 48px;
  border-radius: 6px;
  object-fit: cover;
  background: #e8f1ff;
  color: #4a7dd6;
  font-size: 20px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
}
.brand-logo.placeholder {
  display: flex;
}
.brand-name {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.brand-id {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}
</style>
