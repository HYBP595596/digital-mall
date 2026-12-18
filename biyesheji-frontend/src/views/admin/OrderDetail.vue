<template>
  <div class="order-detail">
    <div class="head">
      <el-button link type="primary" @click="router.push(backPath)">← 返回订单列表</el-button>
    </div>

    <el-result
      v-if="notFound"
      icon="warning"
      title="订单不存在"
      sub-title="订单不存在或当前账号无权查看"
    >
      <template #extra>
        <el-button type="primary" @click="router.push(backPath)">返回订单列表</el-button>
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
          <span>买家 userId：{{ detail.main.userId ?? '—' }}</span>
          <span>实付金额：<span class="amount">¥{{ detail.main.payAmount }}</span></span>
          <span>商品总额：¥{{ detail.main.totalAmount }}</span>
          <span>运费：¥{{ detail.main.freightAmount ?? 0 }}</span>
          <span>优惠：¥{{ detail.main.discountAmount ?? 0 }}</span>
          <span>支付状态：{{ detail.main.payStatus === 1 ? '已支付' : '未支付' }}</span>
          <span>支付时间：{{ detail.main.payTime || '—' }}</span>
          <span>下单时间：{{ detail.main.createTime || '—' }}</span>
        </div>
        <div v-if="detail.main.remark" class="remark">备注：{{ detail.main.remark }}</div>
        <div v-if="address" class="addr">
          收货地址：{{ address.receiver }} {{ address.phone }}
          {{ address.province ?? '' }}{{ address.city ?? '' }}{{ address.detailAddress }}
        </div>
        <div v-if="isMerchant" class="own-total">
          本店子单合计：<span class="amount">¥{{ ownSubTotal }}</span>
          <span class="own-note">（主单总额 ¥{{ detail.main.totalAmount }}，多店订单含其他店铺）</span>
        </div>
      </el-card>

      <!-- 子订单 + 明细 -->
      <el-card v-for="s in detail.subs" :key="s.subId" shadow="never" class="block">
        <template #header>
          <div class="sub-head">
            <span class="block-title">{{ s.shopName || `店铺#${s.shopId}` }}</span>
            <el-tag size="small" :type="subStatusTagType(s.status)">{{ subStatusLabel(s.status) }}</el-tag>
            <el-button
              v-if="isMerchant && s.status === 0"
              type="primary"
              size="small"
              :loading="shippingId === s.subId"
              @click="onShip(s)"
            >
              发货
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
        <div v-if="s.refundRecord" class="refund-box">
          <div class="refund-line">
            <span>退款单号：{{ s.refundRecord.refundNo }}</span>
            <el-tag size="small" :type="refundStatusTagType(s.refundRecord.status)">
              {{ refundStatusLabel(s.refundRecord.status) }}
            </el-tag>
            <span>退款金额：<span class="amount">¥{{ s.refundRecord.refundAmount }}</span></span>
          </div>
          <div v-if="s.refundRecord.reason" class="refund-line">退款原因：{{ s.refundRecord.reason }}</div>
          <div v-if="s.refundRecord.merchantReply" class="refund-line">
            商家回复：{{ s.refundRecord.merchantReply }}
          </div>
          <div v-if="s.refundRecord.appealReason" class="refund-line">
            申诉理由：{{ s.refundRecord.appealReason }}
          </div>
          <div v-if="s.refundRecord.adminReply" class="refund-line">
            管理员裁决：{{ s.refundRecord.adminReply }}
          </div>
        </div>
      </el-card>
    </template>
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
  subStatusTagType,
  type OrderDetail,
  type OrderSub,
} from '@/api/order'
import { refundStatusLabel, refundStatusTagType } from '@/api/refund'
import { getRole } from '@/utils/auth'
import { handleErr } from '@/utils/error'

const route = useRoute()
const router = useRouter()

const role = getRole()
const isMerchant = computed(() => role === 'MERCHANT')
const backPath = computed(() => (isMerchant.value ? '/admin/my-orders' : '/admin/all-orders'))

const loading = ref(false)
const shippingId = ref<number | null>(null)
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

/** 商家视角：本店子单合计（后端已只返回本店子单/明细） */
const ownSubTotal = computed(() => {
  const subs = detail.value?.subs ?? []
  return subs
    .flatMap((s) => s.items ?? [])
    .reduce((sum, it) => sum + (it.realAmount ?? 0), 0)
    .toFixed(2)
})

const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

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
    detail.value = await orderApi.adminDetail(no)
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

const onShip = async (sub: OrderSub) => {
  const shop = sub.shopName || `店铺#${sub.shopId}`
  try {
    await ElMessageBox.confirm(`确认对「${shop}」的子单发货？`, '商家发货', { type: 'warning' })
  } catch {
    return
  }
  shippingId.value = sub.subId
  try {
    await orderApi.ship(sub.subId)
    ElMessage.success('发货成功')
    await load()
  } catch (e) {
    if (handleErr(e, goLogin)) return
    await load()
  } finally {
    shippingId.value = null
  }
}

watch(
  () => route.params.orderNo,
  () => {
    if (route.name === 'AdminOrderDetail') load()
  },
)

onMounted(load)
</script>

<style scoped>
.order-detail {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.head {
  display: flex;
  align-items: center;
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
.addr,
.own-total {
  margin-top: 10px;
  font-size: 13px;
  color: #606266;
}
.own-note {
  font-size: 12px;
  color: #909399;
  margin-left: 4px;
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
.refund-box {
  margin-top: 10px;
  padding: 8px 12px;
  background: #fdf6ec;
  border-radius: 4px;
  font-size: 12px;
  color: #606266;
}
.refund-line {
  display: flex;
  align-items: center;
  gap: 10px;
  line-height: 22px;
}
</style>
