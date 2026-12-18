<template>
  <div class="refunds-page">
    <header class="navbar">
      <el-button link type="primary" @click="router.push('/')">← 返回首页</el-button>
      <div class="brand">数码商城 · 我的退款</div>
      <span class="spacer" />
      <el-button link @click="router.push('/orders')">我的订单</el-button>
      <el-button link @click="router.push('/cart')">购物车</el-button>
      <span class="user">{{ userInfo.nickname || userInfo.username || '游客' }}</span>
    </header>

    <main v-loading="loading" class="content">
      <el-empty v-if="!loading && records.length === 0" description="暂无退款记录">
        <template #extra>
          <el-button type="primary" @click="router.push('/orders')">去我的订单</el-button>
        </template>
      </el-empty>

      <template v-else>
        <el-card v-for="r in records" :key="r.id" shadow="never" class="refund-card">
          <div class="refund-head">
            <span class="refund-no">{{ r.refundNo }}</span>
            <el-tag :type="refundStatusTagType(r.status)" size="small">
              {{ refundStatusLabel(r.status) }}
            </el-tag>
            <span class="spacer" />
            <span class="refund-time">{{ r.createTime || '' }}</span>
          </div>
          <div class="refund-row">
            <span>订单号：</span>
            <el-link v-if="r.orderNo" type="primary" @click="goOrder(r)">{{ r.orderNo }}</el-link>
            <span v-else>—</span>
            <span class="refund-shop">店铺：{{ r.shopName || '—' }}</span>
            <span class="refund-amount">退款金额：<span class="amount">¥{{ r.refundAmount ?? '-' }}</span></span>
          </div>
          <div class="refund-row muted">子单号：{{ r.subOrderNo }}</div>
          <div v-if="r.reason" class="refund-row">退款原因：{{ r.reason }}</div>
          <div v-if="r.merchantReply" class="refund-row">商家回复：{{ r.merchantReply }}</div>
          <div v-if="r.appealReason" class="refund-row">申诉理由：{{ r.appealReason }}</div>
          <div v-if="r.adminReply" class="refund-row">管理员裁决：{{ r.adminReply }}</div>
          <div v-if="r.status === 5" class="refund-row warn">平台已拒绝，如需申诉请联系人工客服</div>
          <div class="refund-actions">
            <el-button v-if="r.orderNo" size="small" @click="goOrder(r)">查看订单</el-button>
          </div>
        </el-card>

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
      </template>
    </main>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { refundApi, refundStatusLabel, refundStatusTagType, type RefundRecord } from '@/api/refund'
import { handleErr } from '@/utils/error'
import { getUserInfo, type CurrentUser } from '@/utils/auth'

const route = useRoute()
const router = useRouter()
const userInfo = ref<Partial<CurrentUser>>(getUserInfo())
const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

const loading = ref(false)
const records = ref<RefundRecord[]>([])
const total = ref(0)
const current = ref(1)
const size = ref(10)

const load = async () => {
  loading.value = true
  try {
    const page = await refundApi.my({ current: current.value, size: size.value })
    records.value = page.records ?? []
    total.value = page.total ?? 0
  } catch (e) {
    handleErr(e, goLogin)
  } finally {
    loading.value = false
  }
}
onMounted(load)

const onPageChange = (page: number) => {
  current.value = page
  load()
}

const goOrder = (r: RefundRecord) => {
  if (!r.orderNo) return
  router.push(`/orders/${r.orderNo}`)
}
</script>

<style scoped>
.refunds-page {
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
  gap: 12px;
}
.refund-card :deep(.el-card__body) {
  padding: 12px 16px;
}
.refund-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.refund-no {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.refund-time {
  font-size: 12px;
  color: #909399;
}
.refund-row {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 8px;
  font-size: 13px;
  color: #606266;
}
.refund-row.muted {
  color: #909399;
  font-size: 12px;
}
.refund-row.warn {
  color: #e6a23c;
  font-weight: 600;
}
.refund-shop {
  margin-left: 18px;
}
.refund-amount {
  margin-left: 18px;
}
.amount {
  font-size: 15px;
  font-weight: 600;
  color: #f56c6c;
}
.refund-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 8px;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 4px;
}
</style>
