<template>
  <div class="portal">
    <header class="navbar">
      <div class="brand" @click="router.push('/')">数码商城</div>
      <div class="search-box">
        <el-input
          v-model="keyword"
          placeholder="搜索商品 / 参数 / 标签"
          clearable
          @keyup.enter="doSearch"
        />
        <el-button type="primary" :loading="loading" @click="doSearch">搜索</el-button>
      </div>
      <div class="nav-right">
        <el-button link @click="goCart">购物车</el-button>
        <el-button link @click="goOrders">我的订单</el-button>
        <el-button v-if="!isBackOffice()" link @click="goShopApply">申请入驻</el-button>
        <span class="user">{{ userInfo.nickname || userInfo.username || '游客' }}</span>
        <el-button v-if="isBackOffice()" type="primary" link @click="router.push('/admin')">
          进入办公区
        </el-button>
        <el-button v-if="loggedIn" type="danger" link @click="logout">退出登录</el-button>
        <el-button v-else type="primary" link @click="goLogin">登录</el-button>
      </div>
    </header>

    <el-alert v-if="!loggedIn" class="tip" type="info" :closable="false" show-icon>
      <template #title>
        当前为游客浏览：可查看商品与详情；分类、参数、标签筛选和关键词搜索需要登录后使用。
        <el-button type="primary" link @click="goLogin">去登录</el-button>
      </template>
    </el-alert>

    <main class="layout">
      <aside class="sidebar">
        <el-card shadow="never" class="side-card">
          <template #header>商品分类</template>
          <div v-if="categories.length === 0" class="empty-tip">暂无分类</div>
          <div
            v-for="c in categories"
            :key="c.id"
            class="cat-item"
            :class="{
              active: selectedCategoryId === c.id,
              child: c.parentId && c.parentId !== 0,
            }"
            @click="selectCategory(c)"
          >
            {{ c.name }}
          </div>
        </el-card>

        <el-card v-if="loggedIn" shadow="never" class="side-card">
          <template #header>
            <span>筛选条件</span>
            <el-button link type="primary" size="small" style="float: right" @click="resetFilter">
              重置
            </el-button>
          </template>
          <div v-if="panelItems.length === 0" class="empty-tip">
            {{ selectedCategoryId === null ? '选择分类后展示参数筛选' : '该分类暂无筛选条件' }}
          </div>
          <div v-for="p in panelItems" :key="p.name" class="filter-item">
            <div class="filter-label">{{ p.name }}</div>
            <el-select
              v-model="selectedParams[p.name]"
              clearable
              placeholder="不限"
              style="width: 100%"
              @change="applyFilter"
            >
              <el-option v-for="o in p.options" :key="o" :label="o" :value="o" />
            </el-select>
          </div>
          <div class="filter-item">
            <div class="filter-label">标签关键词</div>
            <el-select
              v-model="tagKeyword"
              filterable
              remote
              clearable
              placeholder="输入标签名搜索"
              :remote-method="searchTags"
              :loading="tagLoading"
              style="width: 100%"
              @change="applyFilter"
            >
              <el-option v-for="t in tagOptions" :key="t.id" :label="t.name" :value="t.name" />
            </el-select>
          </div>
        </el-card>
      </aside>

      <section class="list-area">
        <div v-loading="loading" class="spu-grid">
          <el-card
            v-for="s in products"
            :key="s.id"
            shadow="hover"
            class="spu-card"
            @click="router.push(`/spu/${s.id}`)"
          >
            <div class="spu-cover">{{ s.name?.slice(0, 2) || '数码' }}</div>
            <div class="spu-name">{{ s.name }}</div>
            <div class="spu-sub">{{ s.subtitle || '—' }}</div>
            <div class="spu-price">{{ priceText(s) }}</div>
            <div class="spu-sales">销量 {{ s.sales ?? 0 }}</div>
          </el-card>
          <el-empty
            v-if="!loading && products.length === 0"
            description="暂无商品"
            style="grid-column: 1 / -1"
          />
        </div>
        <div class="pager">
          <el-pagination
            background
            layout="total, prev, pager, next"
            :total="total"
            :page-size="size"
            :current-page="current"
            @current-change="onPageChange"
          />
        </div>
      </section>
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ApiError } from '@/api/http'
import { categoryApi, type Category } from '@/api/category'
import {
  spuApi,
  type ParamCond,
  type ParamPanelItem,
  type Spu,
} from '@/api/spu'
import { tagApi, type Tag } from '@/api/tag'
import { userApi, type UserInfo } from '@/api/user'
import { clearSession, getUserInfo, isBackOffice, isLoggedIn } from '@/utils/auth'

const route = useRoute()
const router = useRouter()

const userInfo = ref<Partial<UserInfo>>(getUserInfo())
const loggedIn = ref(isLoggedIn())

// ---------------- 分类 ----------------
const categories = ref<Category[]>([])

// ---------------- 列表状态 ----------------
const products = ref<Spu[]>([])
const total = ref(0)
const current = ref(1)
const size = ref(8)
const loading = ref(false)

/** page=公开分页；filter=筛选；search=关键词搜索（后两者需登录） */
type ListMode = 'page' | 'filter' | 'search'
const mode = ref<ListMode>('page')

// ---------------- 筛选条件 ----------------
const selectedCategoryId = ref<number | null>(null)
const panelItems = ref<ParamPanelItem[]>([])
const selectedParams = reactive<Record<string, string>>({})
const tagKeyword = ref('')
const tagOptions = ref<Tag[]>([])
const tagLoading = ref(false)

// ---------------- 搜索关键词 ----------------
const keyword = ref('')

// ---------------- 工具 ----------------
const clearParams = () => {
  Object.keys(selectedParams).forEach((k) => {
    delete selectedParams[k]
  })
}

const buildParams = (): ParamCond[] => {
  const conds: ParamCond[] = []
  Object.entries(selectedParams).forEach(([paramItemName, value]) => {
    if (value) conds.push({ paramItemName, value })
  })
  return conds
}

const priceText = (s: Spu): string => {
  if (s.minPrice == null && s.maxPrice == null) return '价格待定'
  const min = s.minPrice ?? s.maxPrice
  const max = s.maxPrice ?? s.minPrice
  return min === max ? `¥${min}` : `¥${min} ~ ¥${max}`
}

// ---------------- 筛选面板 ----------------
const loadPanel = async (categoryId: number) => {
  try {
    const items = await spuApi.paramPanel(categoryId)
    // 同名参数项合并选项，避免重复渲染
    const map = new Map<string, Set<string>>()
    items.forEach((it) => {
      const set = map.get(it.name) ?? new Set<string>()
      ;(it.options ?? []).forEach((o) => set.add(o))
      map.set(it.name, set)
    })
    panelItems.value = [...map.entries()].map(([name, set]) => ({
      paramItemId: 0,
      name,
      options: [...set],
    }))
  } catch (e) {
    panelItems.value = []
    ElMessage.error((e as Error).message || '加载筛选面板失败')
  }
}

// ---------------- 列表加载 ----------------
const loadList = async (retryAfter401 = true) => {
  loading.value = true
  try {
    let page
    if (!loggedIn.value) {
      // 游客只能走公开分页接口
      const kw = mode.value === 'search' ? keyword.value.trim() : undefined
      page = await spuApi.page(current.value, size.value, kw)
    } else if (mode.value === 'search') {
      page = await spuApi.search({
        keyword: keyword.value.trim(),
        current: current.value,
        size: size.value,
      })
    } else {
      page = await spuApi.filter({
        categoryId: selectedCategoryId.value,
        params: buildParams(),
        tagKeyword: tagKeyword.value || undefined,
        current: current.value,
        size: size.value,
      })
    }
    products.value = page.records ?? []
    total.value = page.total ?? 0
  } catch (e) {
    if (retryAfter401 && e instanceof ApiError && e.code === 401) {
      // token 过期：http.ts 已清 token，降级为游客浏览
      loggedIn.value = false
      mode.value = 'page'
      ElMessage.warning('登录已过期，已切换为游客浏览')
      await loadList(false)
      return
    }
    products.value = []
    total.value = 0
    ElMessage.error((e as Error).message || '加载商品失败')
  } finally {
    loading.value = false
  }
}

const onPageChange = (page: number) => {
  current.value = page
  loadList()
}

// ---------------- 登录 / 购物车入口 ----------------
// 动作类操作被拦截时，登录成功后回跳当前页
const goLogin = () => {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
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

// ---------------- 用户操作 ----------------
const selectCategory = async (cat: Category) => {
  if (!loggedIn.value) {
    // 动作类操作约定：游客提示后跳登录页（登录成功回跳当前页）
    ElMessage.warning('登录后才能按分类筛选商品')
    goLogin()
    return
  }
  if (selectedCategoryId.value === cat.id) {
    // 再次点击已选分类 → 取消选择
    selectedCategoryId.value = null
    clearParams()
    panelItems.value = []
  } else {
    selectedCategoryId.value = cat.id
    clearParams()
    await loadPanel(cat.id)
  }
  applyFilter()
}

const applyFilter = async () => {
  if (!loggedIn.value) return
  mode.value = 'filter'
  current.value = 1
  await loadList()
}

const searchTags = async (query: string) => {
  if (!query) {
    tagOptions.value = []
    return
  }
  tagLoading.value = true
  try {
    tagOptions.value = await tagApi.search(query, 10)
  } catch {
    tagOptions.value = []
  } finally {
    tagLoading.value = false
  }
}

const doSearch = async () => {
  if (!loggedIn.value) {
    // 动作类操作约定：游客提示后跳登录页（登录成功回跳当前页）
    ElMessage.warning('登录后才能搜索商品')
    goLogin()
    return
  }
  mode.value = 'search'
  selectedCategoryId.value = null
  panelItems.value = []
  clearParams()
  tagKeyword.value = ''
  current.value = 1
  await loadList()
}

const resetFilter = async () => {
  selectedCategoryId.value = null
  panelItems.value = []
  clearParams()
  tagKeyword.value = ''
  keyword.value = ''
  mode.value = loggedIn.value ? 'filter' : 'page'
  current.value = 1
  await loadList()
}

const logout = () => {
  clearSession()
  loggedIn.value = false
  userInfo.value = {}
  selectedCategoryId.value = null
  panelItems.value = []
  clearParams()
  tagKeyword.value = ''
  keyword.value = ''
  mode.value = 'page'
  current.value = 1
  ElMessage.success('已退出登录')
  loadList()
}

onMounted(async () => {
  try {
    categories.value = await categoryApi.list()
  } catch (e) {
    ElMessage.error((e as Error).message || '加载分类失败')
  }
  if (loggedIn.value) {
    try {
      userInfo.value = await userApi.info()
    } catch {
      // token 失效时保持游客状态
      loggedIn.value = isLoggedIn()
      if (!loggedIn.value) {
        selectedCategoryId.value = null
        panelItems.value = []
        clearParams()
        mode.value = 'page'
      }
    }
  }
  await loadList(false)
})
</script>

<style scoped>
.portal {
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
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  cursor: pointer;
  white-space: nowrap;
}
.search-box {
  display: flex;
  gap: 8px;
  flex: 1;
  max-width: 520px;
}
.nav-right {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-left: auto;
  white-space: nowrap;
}
.user {
  color: #606266;
  font-size: 14px;
}
.tip {
  margin: 12px 24px 0;
}
.layout {
  display: flex;
  gap: 16px;
  padding: 16px 24px 24px;
  align-items: flex-start;
}
.sidebar {
  width: 240px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.side-card :deep(.el-card__header) {
  padding: 10px 14px;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.side-card :deep(.el-card__body) {
  padding: 10px 14px 14px;
}
.cat-item {
  padding: 8px 10px;
  border-radius: 4px;
  font-size: 14px;
  color: #606266;
  cursor: pointer;
}
.cat-item:hover {
  background: #f0f5ff;
  color: #409eff;
}
.cat-item.active {
  background: #409eff;
  color: #fff;
}
.cat-item.child {
  padding-left: 24px;
  font-size: 13px;
}
.empty-tip {
  color: #909399;
  font-size: 13px;
  padding: 4px 0;
}
.filter-item {
  margin-bottom: 12px;
}
.filter-label {
  font-size: 13px;
  color: #606266;
  margin-bottom: 6px;
}
.list-area {
  flex: 1;
  min-width: 0;
}
.spu-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 14px;
  min-height: 200px;
}
.spu-card {
  cursor: pointer;
}
.spu-cover {
  height: 110px;
  border-radius: 4px;
  background: linear-gradient(135deg, #e8f1ff, #d3e3ff);
  color: #4a7dd6;
  font-size: 22px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 10px;
}
.spu-name {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.spu-sub {
  font-size: 12px;
  color: #909399;
  margin: 4px 0 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.spu-price {
  font-size: 15px;
  font-weight: 600;
  color: #f56c6c;
}
.spu-sales {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}
.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
