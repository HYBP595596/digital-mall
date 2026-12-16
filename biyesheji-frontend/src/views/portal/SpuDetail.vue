<template>
  <div class="detail-page">
    <header class="navbar">
      <el-button link type="primary" @click="router.push('/')">← 返回首页</el-button>
      <div class="brand">数码商城 · 商品详情</div>
      <span class="spacer" />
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

        <!-- 区块 2：商品参数（官方选项值 / 自定义值） -->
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

        <!-- 区块 3：商品标签 -->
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

        <!-- 区块 4：品牌信息 -->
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
import { categoryApi } from '@/api/category'
import { spuApi, type Brand, type Spu, type SpuParamValue } from '@/api/spu'
import { tagApi, tagSourceLabel, type Tag } from '@/api/tag'
import { getUserInfo, type CurrentUser } from '@/utils/auth'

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
  spu.value = null
  paramValues.value = []
  tags.value = []
  brand.value = null
  categoryName.value = ''
  try {
    const [detail, values, spuTags] = await Promise.all([
      spuApi.detail(id),
      spuApi.paramValues(id).catch(() => [] as SpuParamValue[]),
      tagApi.spuTags(id).catch(() => [] as Tag[]),
    ])
    spu.value = detail
    paramValues.value = values
    tags.value = spuTags
    // 分类名、品牌详情属于补充信息，失败不影响主体展示
    void loadCategoryName(detail.categoryId)
    if (detail.brandId != null) {
      spuApi
        .brandDetail(detail.brandId)
        .then((b) => {
          brand.value = b
        })
        .catch(() => {
          brand.value = null
        })
    }
  } catch (e) {
    notFound.value = true
    ElMessage.warning((e as Error).message || '商品不存在')
  } finally {
    loading.value = false
  }
}

watch(
  () => route.params.id,
  () => {
    if (route.name === 'SpuDetail') loadDetail()
  },
)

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
