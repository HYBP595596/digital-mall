<template>
  <div class="orders-page">
    <header class="navbar">
      <el-button link type="primary" @click="router.push('/')">← 返回首页</el-button>
      <div class="brand">数码商城 · 我的订单</div>
      <span class="spacer" />
      <el-button link @click="router.push('/cart')">购物车</el-button>
      <el-button link @click="router.push('/orders/refunds')">我的退款</el-button>
      <span class="user">{{ userInfo.nickname || userInfo.username || '游客' }}</span>
    </header>

    <main v-loading="loading" class="content">
      <el-empty v-if="!loading && records.length === 0" description="暂无订单">
        <template #extra>
          <el-button type="primary" @click="router.push('/')">去逛逛</el-button>
        </template>
      </el-empty>

      <template v-else>
        <el-card v-for="o in records" :key="o.id" shadow="never" class="order-card">
          <div class="order-head">
            <span class="order-no" @click="router.push(`/orders/${o.orderNo}`)">{{ o.orderNo }}</span>
            <el-tag :type="orderStatusTagType(o.status)" size="small">
              {{ orderStatusLabel(o.status) }}
            </el-tag>
            <span class="spacer" />
            <span class="order-time">{{ o.createTime || '' }}</span>
          </div>
          <div class="order-body">
            <span class="order-amount">实付 <span class="amount">¥{{ o.payAmount ?? '-' }}</span></span>
            <div class="order-actions">
              <el-button v-if="o.status === 0" type="primary" size="small" @click="onPay(o)">
                去支付
              </el-button>
              <el-button v-if="o.status === 0" size="small" @click="onCancel(o)">取消订单</el-button>
              <el-button
                v-if="o.status >= 2 && o.status < 4"
                type="primary"
                size="small"
                @click="router.push(`/orders/${o.orderNo}`)"
              >
                去确认收货
              </el-button>
              <el-button size="small" @click="router.push(`/orders/${o.orderNo}`)">查看详情</el-button>
            </div>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  orderApi,
  orderStatusLabel,
  orderStatusTagType,
  type OrderMain,
} from '@/api/order'
import { handleErr } from '@/utils/error'
import { getUserInfo, type CurrentUser } from '@/utils/auth'

const route = useRoute()
const router = useRouter()
const userInfo = ref<Partial<CurrentUser>>(getUserInfo())
const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

const loading = ref(false)
const records = ref<OrderMain[]>([])
const total = ref(0)
const current = ref(1)
const size = ref(10)

const load = async () => {
  loading.value = true
  try {
    const page = await orderApi.my({ current: current.value, size: size.value })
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

const onPay = async (o: OrderMain) => {
  try {
    await ElMessageBox.confirm(`模拟支付 ¥${o.payAmount}？`, '模拟支付', { type: 'warning' })
  } catch {
    return
  }
  try {
    await orderApi.pay(o.orderNo)
    ElMessage.success('支付成功')
    await load()
  } catch (e) {
    if (handleErr(e, goLogin)) return
    await load()
  }
}

const onCancel = async (o: OrderMain) => {
  try {
    await ElMessageBox.confirm('确定取消该订单？取消后库存将回补', '取消订单', { type: 'warning' })
  } catch {
    return
  }
  try {
    await orderApi.cancel(o.orderNo)
    ElMessage.success('订单已取消')
    await load()
  } catch (e) {
    if (handleErr(e, goLogin)) return
    await load()
  }
}
</script>

<style scoped>
.orders-page {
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
.order-card :deep(.el-card__body) {
  padding: 12px 16px;
}
.order-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.order-no {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  cursor: pointer;
}
.order-no:hover {
  color: #409eff;
}
.order-time {
  font-size: 12px;
  color: #909399;
}
.order-body {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 10px;
}
.order-amount {
  font-size: 13px;
  color: #606266;
}
.amount {
  font-size: 16px;
  font-weight: 600;
  color: #f56c6c;
}
.order-actions {
  display: flex;
  gap: 8px;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 4px;
}
</style>
