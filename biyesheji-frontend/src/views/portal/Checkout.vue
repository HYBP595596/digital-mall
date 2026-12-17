<template>
  <div class="checkout-page">
    <header class="navbar">
      <el-button link type="primary" @click="router.push('/cart')">← 返回购物车</el-button>
      <div class="brand">数码商城 · 确认订单</div>
      <span class="spacer" />
      <el-button link @click="router.push('/orders')">我的订单</el-button>
      <span class="user">{{ userInfo.nickname || userInfo.username || '游客' }}</span>
    </header>

    <main v-loading="loading" class="content">
      <el-result
        v-if="!loading && groups.length === 0"
        icon="info"
        title="购物车为空"
        sub-title="先去挑选商品再来结算"
      >
        <template #extra>
          <el-button type="primary" @click="router.push('/')">去逛逛</el-button>
        </template>
      </el-result>

      <template v-else>
        <el-alert
          v-if="hasInvalid"
          type="warning"
          :closable="false"
          show-icon
          class="tip"
          title="购物车中含失效商品（已下架/售罄），请先回购物车移除后再结算"
        />
        <el-alert
          v-if="addresses.length === 0"
          type="warning"
          :closable="false"
          show-icon
          class="tip"
          title="暂无收货地址，无法下单（当前版本暂不支持新增地址）"
        />

        <!-- 收货地址 -->
        <el-card shadow="never" class="block">
          <template #header><span class="block-title">收货地址</span></template>
          <div v-if="addresses.length === 0" class="empty-tip">暂无收货地址</div>
          <div v-else class="address-row">
            <el-select v-model="addressId" placeholder="请选择收货地址" style="width: 480px">
              <el-option
                v-for="a in addresses"
                :key="a.id"
                :value="a.id"
                :label="`${a.receiver} ${a.phone} · ${a.province ?? ''}${a.city ?? ''}${a.detailAddress}`"
              />
            </el-select>
            <div v-if="selectedAddress" class="addr-detail">
              <div>{{ selectedAddress.receiver }} {{ selectedAddress.phone }}</div>
              <div class="addr-line">
                {{ selectedAddress.province ?? '' }}{{ selectedAddress.city ?? '' }}{{ selectedAddress.detailAddress }}
              </div>
            </div>
          </div>
        </el-card>

        <!-- 商品清单（整车结算） -->
        <el-card shadow="never" class="block">
          <template #header><span class="block-title">商品清单（整车结算）</span></template>
          <div v-for="g in groups" :key="g.shopId" class="shop-group">
            <div class="shop-name">{{ g.shopName }}</div>
            <div
              v-for="it in g.items"
              :key="it.cartId"
              class="item-row"
              :class="{ invalid: !it.valid }"
            >
              <div class="item-thumb">
                <img v-if="it.skuImage" :src="it.skuImage" alt="sku" />
                <span v-else>无图</span>
              </div>
              <div class="item-name">
                {{ it.spuName || '—' }} / {{ it.skuName || '—' }}
                <el-tag v-if="!it.valid" type="danger" size="small">已失效</el-tag>
              </div>
              <div class="item-price">¥{{ it.price ?? '-' }}</div>
              <div class="item-qty">×{{ it.quantity }}</div>
              <div class="item-subtotal">¥{{ it.subtotal ?? '-' }}</div>
            </div>
          </div>
        </el-card>

        <!-- 备注 -->
        <el-card shadow="never" class="block">
          <template #header><span class="block-title">订单备注</span></template>
          <el-input
            v-model="remark"
            type="textarea"
            :rows="2"
            maxlength="255"
            show-word-limit
            placeholder="选填，最多 255 字"
          />
        </el-card>

        <div class="footer">
          <span class="total">
            共 {{ totalQuantity }} 件，合计
            <span class="total-price">¥{{ totalAmount }}</span>
          </span>
          <el-button
            type="primary"
            size="large"
            :loading="submitting"
            :disabled="!canSubmit"
            @click="onSubmit"
          >
            提交订单
          </el-button>
        </div>
      </template>
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { addressApi, orderApi, type Address } from '@/api/order'
import { cartApi, type CartShopGroup } from '@/api/cart'
import { handleErr } from '@/utils/error'
import { getUserInfo, type CurrentUser } from '@/utils/auth'

const route = useRoute()
const router = useRouter()
const userInfo = ref<Partial<CurrentUser>>(getUserInfo())
const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

const loading = ref(false)
const submitting = ref(false)
const addresses = ref<Address[]>([])
const addressId = ref<number | undefined>(undefined)
const groups = ref<CartShopGroup[]>([])
const remark = ref('')

const allItems = computed(() => groups.value.flatMap((g) => g.items))
const validItems = computed(() => allItems.value.filter((it) => it.valid))
const hasInvalid = computed(() => allItems.value.some((it) => !it.valid))
const totalQuantity = computed(() =>
  validItems.value.reduce((sum, it) => sum + (it.quantity ?? 0), 0),
)
const totalAmount = computed(() =>
  validItems.value.reduce((sum, it) => sum + (it.subtotal ?? 0), 0).toFixed(2),
)
const selectedAddress = computed(
  () => addresses.value.find((a) => a.id === addressId.value) ?? null,
)
const canSubmit = computed(
  () =>
    addresses.value.length > 0 &&
    addressId.value != null &&
    validItems.value.length > 0 &&
    !hasInvalid.value,
)

const load = async () => {
  loading.value = true
  try {
    const [addrList, cartGroups] = await Promise.all([addressApi.list(), cartApi.list()])
    addresses.value = addrList ?? []
    groups.value = cartGroups ?? []
    // 默认选中默认地址，否则第一条
    const def = addresses.value.find((a) => a.isDefault === 1) ?? addresses.value[0]
    addressId.value = def?.id
  } catch (e) {
    handleErr(e, goLogin)
  } finally {
    loading.value = false
  }
}
onMounted(load)

const onSubmit = async () => {
  if (addressId.value == null) {
    ElMessage.warning('请选择收货地址')
    return
  }
  submitting.value = true
  try {
    const res = await orderApi.submit({
      addressId: addressId.value,
      remark: remark.value.trim() || undefined,
    })
    ElMessage.success('下单成功')
    router.replace(`/orders/${res.orderNo}`)
  } catch (e) {
    handleErr(e, goLogin)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.checkout-page {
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
  max-width: 960px;
  margin: 0 auto;
  padding: 16px 24px 32px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.tip {
  margin: 0;
}
.block :deep(.el-card__header) {
  padding: 10px 16px;
}
.block-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.empty-tip {
  color: #909399;
  font-size: 13px;
}
.address-row {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  flex-wrap: wrap;
}
.addr-detail {
  font-size: 13px;
  color: #606266;
  line-height: 1.7;
}
.addr-line {
  color: #909399;
  font-size: 12px;
}
.shop-group + .shop-group {
  margin-top: 14px;
}
.shop-name {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
}
.item-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 0;
  border-bottom: 1px solid #f0f0f0;
  font-size: 13px;
}
.item-row:last-child {
  border-bottom: none;
}
.item-row.invalid {
  opacity: 0.65;
}
.item-thumb {
  width: 44px;
  height: 44px;
  flex-shrink: 0;
  border-radius: 4px;
  overflow: hidden;
  background: #f5f7fa;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #c0c4cc;
  font-size: 11px;
}
.item-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.item-name {
  flex: 1;
  min-width: 0;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.item-price {
  width: 90px;
  text-align: right;
  color: #606266;
}
.item-qty {
  width: 46px;
  text-align: center;
  color: #606266;
}
.item-subtotal {
  width: 100px;
  text-align: right;
  font-weight: 600;
  color: #f56c6c;
}
.footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  background: #fff;
  border-radius: 4px;
}
.total {
  font-size: 13px;
  color: #606266;
}
.total-price {
  font-size: 18px;
  font-weight: 600;
  color: #f56c6c;
  margin-left: 4px;
}
</style>
