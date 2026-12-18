<template>
  <div class="order-detail-page">
    <header class="navbar">
      <el-button link type="primary" @click="router.push('/orders')">← 返回我的订单</el-button>
      <div class="brand">数码商城 · 订单详情</div>
      <span class="spacer" />
      <span class="user">{{ userInfo.nickname || userInfo.username || '游客' }}</span>
    </header>

    <main v-loading="loading" class="content">
      <el-result
        v-if="notFound"
        icon="warning"
        title="订单不存在"
        sub-title="订单可能不存在或不属于当前用户"
      >
        <template #extra>
          <el-button type="primary" @click="router.push('/orders')">返回我的订单</el-button>
        </template>
      </el-result>

      <template v-else-if="detail">
        <!-- 主订单信息 -->
        <el-card shadow="never" class="block">
          <template #header><span class="block-title">订单信息</span></template>
          <div class="info-grid">
            <span>订单号：{{ detail.main.orderNo }}</span>
            <span>
              状态：
              <el-tag :type="orderStatusTagType(detail.main.status)" size="small">
                {{ orderStatusLabel(detail.main.status) }}
              </el-tag>
            </span>
            <span>实付金额：<span class="amount">¥{{ detail.main.payAmount }}</span></span>
            <span>商品总额：¥{{ detail.main.totalAmount }}</span>
            <span>运费：¥{{ detail.main.freightAmount ?? 0 }}</span>
            <span>优惠：¥{{ detail.main.discountAmount ?? 0 }}</span>
            <span>下单时间：{{ detail.main.createTime || '—' }}</span>
            <span>支付时间：{{ detail.main.payTime || '—' }}</span>
          </div>
          <div v-if="detail.main.remark" class="remark">备注：{{ detail.main.remark }}</div>
          <div v-if="address" class="addr">
            收货地址：{{ address.receiver }} {{ address.phone }}
            {{ address.province ?? '' }}{{ address.city ?? '' }}{{ address.detailAddress }}
          </div>
        </el-card>

        <!-- 子订单 + 明细 -->
        <el-card v-for="s in detail.subs" :key="s.subId" shadow="never" class="block">
          <template #header>
            <div class="sub-head">
              <span class="block-title">{{ s.shopName || `店铺#${s.shopId}` }}</span>
              <el-tag size="small" type="info">{{ subStatusLabel(s.status) }}</el-tag>
              <el-button
                v-if="s.status === 1"
                type="primary"
                size="small"
                :loading="confirmingId === s.subId"
                @click="onConfirm(s)"
              >
                确认收货
              </el-button>
              <span class="sub-no">子单号：{{ s.subOrderNo }}</span>
            </div>
          </template>
          <div v-for="it in s.items" :key="it.id" class="item-row">
            <div class="item-thumb">
              <img v-if="it.skuImage" :src="it.skuImage" alt="sku" />
              <span v-else>无图</span>
            </div>
            <div class="item-name">{{ it.skuName }}</div>
            <div class="item-price">¥{{ it.price }} × {{ it.quantity }}</div>
            <div class="item-subtotal">¥{{ it.realAmount }}</div>
          </div>
        </el-card>

        <div class="footer">
          <el-button @click="router.push('/orders')">返回列表</el-button>
          <el-button v-if="detail.main.status === 0" @click="onCancel">取消订单</el-button>
          <el-button
            v-if="detail.main.status === 0"
            type="primary"
            :loading="paying"
            @click="onPay"
          >
            去支付
          </el-button>
        </div>
      </template>
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ApiError } from '@/api/http'
import {
  orderApi,
  orderStatusLabel,
  orderStatusTagType,
  subStatusLabel,
  type OrderDetail,
  type OrderSub,
} from '@/api/order'
import { handleErr } from '@/utils/error'
import { getUserInfo, type CurrentUser } from '@/utils/auth'

const route = useRoute()
const router = useRouter()
const userInfo = ref<Partial<CurrentUser>>(getUserInfo())
const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

const loading = ref(false)
const paying = ref(false)
const confirmingId = ref<number | null>(null)
const notFound = ref(false)
const detail = ref<OrderDetail | null>(null)

const orderNo = computed(() => String(route.params.orderNo ?? ''))

interface AddressSnapshot {
  receiver?: string
  phone?: string
  province?: string
  city?: string
  detailAddress?: string
}

const address = computed<AddressSnapshot | null>(() => {
  const raw = detail.value?.main?.addressSnapshot
  if (!raw) return null
  try {
    const parsed: unknown = JSON.parse(raw)
    return parsed && typeof parsed === 'object' ? (parsed as AddressSnapshot) : null
  } catch {
    return null
  }
})

const load = async () => {
  const no = orderNo.value
  if (!no) {
    notFound.value = true
    return
  }
  loading.value = true
  notFound.value = false
  detail.value = null
  try {
    detail.value = await orderApi.detail(no)
  } catch (e) {
    if (e instanceof ApiError && e.code === 401) {
      router.push({ path: '/login', query: { redirect: route.fullPath } })
      return
    }
    notFound.value = true
    ElMessage.warning(e instanceof Error ? e.message : '订单不存在')
  } finally {
    loading.value = false
  }
}

const onPay = async () => {
  const m = detail.value?.main
  if (!m) return
  try {
    await ElMessageBox.confirm(`模拟支付 ¥${m.payAmount}？`, '模拟支付', { type: 'warning' })
  } catch {
    return
  }
  paying.value = true
  try {
    await orderApi.pay(m.orderNo)
    ElMessage.success('支付成功')
    await load()
  } catch (e) {
    if (handleErr(e, goLogin)) return
    await load()
  } finally {
    paying.value = false
  }
}

const onConfirm = async (sub: OrderSub) => {
  const shop = sub.shopName || `店铺#${sub.shopId}`
  try {
    await ElMessageBox.confirm(`确认已收到「${shop}」的商品？`, '确认收货', { type: 'warning' })
  } catch {
    return
  }
  confirmingId.value = sub.subId
  try {
    await orderApi.confirm(sub.subId)
    ElMessage.success('已确认收货')
    await load()
  } catch (e) {
    if (handleErr(e, goLogin)) return
    await load()
  } finally {
    confirmingId.value = null
  }
}

const onCancel = async () => {
  const m = detail.value?.main
  if (!m) return
  try {
    await ElMessageBox.confirm('确定取消该订单？取消后库存将回补', '取消订单', { type: 'warning' })
  } catch {
    return
  }
  try {
    await orderApi.cancel(m.orderNo)
    ElMessage.success('订单已取消')
    await load()
  } catch (e) {
    if (handleErr(e, goLogin)) return
    await load()
  }
}

watch(
  () => route.params.orderNo,
  () => {
    if (route.name === 'OrderDetail') load()
  },
)

onMounted(load)
</script>

<style scoped>
.order-detail-page {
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
.info-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 28px;
  font-size: 13px;
  color: #606266;
}
.amount {
  font-size: 15px;
  font-weight: 600;
  color: #f56c6c;
}
.remark,
.addr {
  margin-top: 10px;
  font-size: 13px;
  color: #606266;
}
.sub-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.sub-no {
  font-size: 12px;
  color: #909399;
  margin-left: auto;
}
.item-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px solid #f0f0f0;
  font-size: 13px;
}
.item-row:last-child {
  border-bottom: none;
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
  width: 130px;
  text-align: right;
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
  justify-content: flex-end;
  gap: 10px;
  padding: 12px 16px;
  background: #fff;
  border-radius: 4px;
}
</style>
