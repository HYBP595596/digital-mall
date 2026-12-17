<template>
  <div class="cart-page">
    <header class="navbar">
      <el-button link type="primary" @click="router.push('/')">← 返回首页</el-button>
      <div class="brand">数码商城 · 购物车</div>
      <span class="spacer" />
      <span class="user">{{ userInfo.nickname || userInfo.username || '游客' }}</span>
    </header>

    <main v-loading="loading" class="content">
      <el-empty v-if="!loading && groups.length === 0" description="购物车是空的">
        <template #extra>
          <el-button type="primary" @click="router.push('/')">去逛逛</el-button>
        </template>
      </el-empty>

      <template v-else>
        <el-card v-for="g in groups" :key="g.shopId" shadow="never" class="shop-card">
          <template #header>
            <div class="shop-head">
              <span class="shop-name">{{ g.shopName }}</span>
              <el-tag v-if="g.shopStatus === 0" type="info" size="small">店铺已关闭</el-tag>
            </div>
          </template>

          <div
            v-for="it in g.items"
            :key="it.cartId"
            class="cart-row"
            :class="{ invalid: !it.valid }"
          >
            <div v-if="it.skuImage && !imgBroken[it.skuId]" class="thumb">
              <img :src="it.skuImage" alt="sku" @error="markBroken(it.skuId)" />
            </div>
            <div v-else class="thumb thumb-empty">无图</div>

            <div class="info">
              <div class="name">{{ it.spuName || '—' }} / {{ it.skuName || '—' }}</div>
              <div class="tags">
                <el-tag v-if="!it.valid" type="danger" size="small">已失效</el-tag>
                <el-tag v-if="(it.stock ?? 0) <= 0" type="info" size="small">已售罄</el-tag>
              </div>
            </div>

            <div class="price">¥{{ it.price ?? '-' }}</div>

            <el-input-number
              :model-value="it.quantity"
              :min="1"
              :max="it.stock ?? 1"
              :disabled="!it.valid"
              @change="(n: number | undefined) => onQtyChange(it, n)"
            />

            <div class="subtotal">¥{{ it.subtotal ?? '-' }}</div>

            <el-button link type="danger" @click="onRemove(it.cartId)">删除</el-button>
          </div>
        </el-card>

        <div class="cart-footer">
          <span class="total">
            共 {{ totalQuantity }} 件，合计
            <span class="total-price">¥{{ totalAmount }}</span>
          </span>
          <div class="footer-right">
            <span v-if="hasInvalid" class="invalid-tip">购物车含失效商品，请先移除后再结算</span>
            <el-button @click="onClear">清空购物车</el-button>
            <el-button type="primary" :disabled="!canCheckout" @click="router.push('/checkout')">
              去结算
            </el-button>
          </div>
        </div>
      </template>
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { cartApi, type CartItem, type CartShopGroup } from '@/api/cart'
import { handleErr } from '@/utils/error'
import { getUserInfo, type CurrentUser } from '@/utils/auth'

const route = useRoute()
const router = useRouter()
const userInfo = ref<Partial<CurrentUser>>(getUserInfo())

// 401 时跳登录并带上回跳当前购物车页
const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

const loading = ref(false)
const groups = ref<CartShopGroup[]>([])
const imgBroken = reactive<Record<number, boolean>>({})

const allItems = computed(() => groups.value.flatMap((g) => g.items))
const validItems = computed(() => allItems.value.filter((it) => it.valid))
const hasInvalid = computed(() => allItems.value.some((it) => !it.valid))
const canCheckout = computed(() => validItems.value.length > 0 && !hasInvalid.value)
const totalQuantity = computed(() =>
  validItems.value.reduce((sum, it) => sum + (it.quantity ?? 0), 0),
)
const totalAmount = computed(() =>
  validItems.value.reduce((sum, it) => sum + (it.subtotal ?? 0), 0).toFixed(2),
)

const markBroken = (skuId: number) => {
  imgBroken[skuId] = true
}

const load = async () => {
  loading.value = true
  try {
    groups.value = await cartApi.list()
  } catch (e) {
    handleErr(e, goLogin)
  } finally {
    loading.value = false
  }
}

const onQtyChange = async (it: CartItem, n: number | undefined) => {
  if (n == null || n === it.quantity) return
  try {
    await cartApi.update(it.cartId, n)
    await load()
  } catch (e) {
    if (handleErr(e, goLogin)) return
    // 失败后重新加载，复位输入框显示
    await load()
  }
}

const onRemove = async (cartId: number) => {
  try {
    await ElMessageBox.confirm('确定删除这项？', '提示')
  } catch {
    return
  }
  try {
    await cartApi.remove(cartId)
    ElMessage.success('已删除')
    await load()
  } catch (e) {
    handleErr(e, goLogin)
  }
}

const onClear = async () => {
  try {
    await ElMessageBox.confirm('清空购物车？', '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await cartApi.clear()
    ElMessage.success('已清空')
    await load()
  } catch (e) {
    handleErr(e, goLogin)
  }
}

onMounted(load)
</script>

<style scoped>
.cart-page {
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
  max-width: 1000px;
  margin: 0 auto;
  padding: 16px 24px 32px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.shop-card :deep(.el-card__header) {
  padding: 10px 16px;
}
.shop-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.shop-name {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.cart-row {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 0;
  border-bottom: 1px solid #f0f0f0;
}
.cart-row:last-child {
  border-bottom: none;
}
.cart-row.invalid {
  opacity: 0.65;
}
.thumb {
  width: 60px;
  height: 60px;
  flex-shrink: 0;
  border-radius: 4px;
  overflow: hidden;
  background: #f5f7fa;
}
.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.thumb-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #c0c4cc;
  font-size: 12px;
  background: #f5f7fa;
}
.info {
  flex: 1;
  min-width: 0;
}
.name {
  font-size: 14px;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.tags {
  margin-top: 6px;
  display: flex;
  gap: 6px;
}
.price {
  width: 90px;
  font-size: 14px;
  color: #606266;
  text-align: right;
}
.subtotal {
  width: 100px;
  font-size: 14px;
  font-weight: 600;
  color: #f56c6c;
  text-align: right;
}
.cart-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  background: #fff;
  border-radius: 4px;
}
.footer-right {
  display: flex;
  align-items: center;
  gap: 10px;
}
.invalid-tip {
  font-size: 12px;
  color: #e6a23c;
}
.total {
  font-size: 13px;
  color: #606266;
}
.total-price {
  font-size: 18px;
  font-weight: 600;
  color: #f56c6c;
}
</style>
