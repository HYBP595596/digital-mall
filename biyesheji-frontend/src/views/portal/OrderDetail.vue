<template>
  <div class="order-detail-page">
    <header class="navbar">
      <el-button link type="primary" @click="router.push('/orders')">← 返回我的订单</el-button>
      <div class="brand">数码商城 · 订单详情</div>
      <span class="spacer" />
      <el-button link @click="router.push('/orders/refunds')">我的退款</el-button>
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
            <span>已退款金额：¥{{ detail.main.refundAmount ?? 0 }}</span>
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
              <el-tag size="small" :type="subStatusTagType(s.status)">{{ subStatusLabel(s.status) }}</el-tag>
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

          <!-- 退款信息（最新一条退款记录） -->
          <div v-if="s.refundRecord" class="refund-box">
            <div class="refund-line">
              <span>退款单号：{{ s.refundRecord.refundNo }}</span>
              <el-tag size="small" :type="refundStatusTagType(s.refundRecord.status)">
                {{ refundStatusLabel(s.refundRecord.status) }}
              </el-tag>
              <span>退款金额：<span class="refund-amount">¥{{ s.refundRecord.refundAmount }}</span></span>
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
            <div v-if="s.refundRecord.status === 5" class="refund-line warn">
              平台已拒绝，如需申诉请联系人工客服
            </div>
          </div>

          <!-- 子单操作 -->
          <div class="sub-actions">
            <el-button
              v-if="canConfirm(s)"
              type="primary"
              size="small"
              :loading="confirmingId === s.subId"
              @click="onConfirm(s)"
            >
              确认收货
            </el-button>
            <el-button
              v-if="canApplyRefund(s)"
              type="primary"
              size="small"
              :loading="refundActingId === s.subId"
              @click="onApplyRefund(s)"
            >
              申请退款
            </el-button>
            <el-button
              v-if="s.refundRecord && s.refundRecord.status === 0"
              size="small"
              :loading="refundActingId === s.subId"
              @click="onCloseRefund(s)"
            >
              撤销申请
            </el-button>
            <template v-if="s.refundRecord && s.refundRecord.status === 2">
              <el-button
                size="small"
                :loading="refundActingId === s.subId"
                @click="onCloseRefund(s)"
              >
                接受商家拒绝
              </el-button>
              <el-button
                type="warning"
                size="small"
                :loading="refundActingId === s.subId"
                @click="onAppealRefund(s)"
              >
                申请平台介入
              </el-button>
            </template>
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
  subStatusTagType,
  type OrderDetail,
  type OrderSub,
} from '@/api/order'
import { refundApi, refundStatusLabel, refundStatusTagType } from '@/api/refund'
import { handleErr } from '@/utils/error'
import { getUserInfo, type CurrentUser } from '@/utils/auth'

const route = useRoute()
const router = useRouter()
const userInfo = ref<Partial<CurrentUser>>(getUserInfo())
const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

const loading = ref(false)
const paying = ref(false)
const confirmingId = ref<number | null>(null)
const refundActingId = ref<number | null>(null)
const notFound = ref(false)
const detail = ref<OrderDetail | null>(null)

/** 该子单是否存在未结退款（0待商家审核 / 2商家拒绝 / 3待平台介入） */
const hasOpenRefund = (s: OrderSub): boolean =>
  s.refundRecord != null && [0, 2, 3].includes(s.refundRecord.status)

/** 申请退款：子单 1/2 且无未结退款且平台未裁决(5) */
const canApplyRefund = (s: OrderSub): boolean =>
  (s.status === 1 || s.status === 2) &&
  !hasOpenRefund(s) &&
  s.refundRecord?.status !== 5

/** 确认收货：子单 1 且无未结退款 */
const canConfirm = (s: OrderSub): boolean => s.status === 1 && !hasOpenRefund(s)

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

const promptReason = async (
  title: string,
  placeholder: string,
): Promise<string | null> => {
  try {
    const res = await ElMessageBox.prompt(placeholder, title, {
      inputType: 'textarea',
      inputPlaceholder: '最多 255 字',
      inputValidator: (v: string) => {
        const text = (v ?? '').trim()
        if (!text) return '内容不能为空'
        if (text.length > 255) return '不能超过 255 字'
        return true
      },
    })
    return String(res.value ?? '').trim()
  } catch {
    return null
  }
}

const onApplyRefund = async (sub: OrderSub) => {
  const reason = await promptReason('申请退款', '请输入退款原因')
  if (reason === null) return
  refundActingId.value = sub.subId
  try {
    await refundApi.apply({ subId: sub.subId, reason })
    ElMessage.success('退款申请已提交')
    await load()
  } catch (e) {
    if (handleErr(e, goLogin)) return
    await load()
  } finally {
    refundActingId.value = null
  }
}

const onCloseRefund = async (sub: OrderSub) => {
  const rec = sub.refundRecord
  if (!rec) return
  const tip =
    rec.status === 0
      ? '确定撤销该退款申请？撤销后子单恢复为申请前状态'
      : '确定接受商家拒绝？接受后本次退款关闭'
  try {
    await ElMessageBox.confirm(tip, rec.status === 0 ? '撤销申请' : '接受商家拒绝', {
      type: 'warning',
    })
  } catch {
    return
  }
  refundActingId.value = sub.subId
  try {
    await refundApi.close(rec.id)
    ElMessage.success(rec.status === 0 ? '退款申请已撤销' : '已接受商家拒绝')
    await load()
  } catch (e) {
    if (handleErr(e, goLogin)) return
    await load()
  } finally {
    refundActingId.value = null
  }
}

const onAppealRefund = async (sub: OrderSub) => {
  const rec = sub.refundRecord
  if (!rec) return
  const appealReason = await promptReason('申请平台介入', '请输入申诉理由')
  if (appealReason === null) return
  refundActingId.value = sub.subId
  try {
    await refundApi.appeal(rec.id, appealReason)
    ElMessage.success('已提交平台介入申请')
    await load()
  } catch (e) {
    if (handleErr(e, goLogin)) return
    await load()
  } finally {
    refundActingId.value = null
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
.refund-line.warn {
  color: #e6a23c;
  font-weight: 600;
}
.refund-amount {
  color: #f56c6c;
  font-weight: 600;
}
.sub-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 10px;
  min-height: 24px;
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
