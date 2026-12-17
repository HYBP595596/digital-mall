<template>
  <div>
    <div class="toolbar">
      <el-select v-model="statusFilter" clearable placeholder="全部状态" style="width: 150px" @change="onFilterChange">
        <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
      </el-select>
      <el-button :loading="loading" @click="load">刷新</el-button>
      <span class="tip">全平台订单（含所有店铺）</span>
    </div>

    <el-table v-loading="loading" :data="records" border style="width: 100%">
      <el-table-column label="订单号" min-width="200">
        <template #default="scope">
          <el-link type="primary" @click="goDetail(scope.row)">{{ scope.row.orderNo }}</el-link>
        </template>
      </el-table-column>
      <el-table-column prop="userId" label="买家 userId" width="110" />
      <el-table-column label="状态" width="100">
        <template #default="scope">
          <el-tag :type="orderStatusTagType(scope.row.status)" size="small">
            {{ orderStatusLabel(scope.row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="支付" width="90">
        <template #default="scope">
          <el-tag :type="scope.row.payStatus === 1 ? 'success' : 'info'" size="small">
            {{ scope.row.payStatus === 1 ? '已支付' : '未支付' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="实付金额" width="120">
        <template #default="scope">¥{{ scope.row.payAmount ?? '-' }}</template>
      </el-table-column>
      <el-table-column prop="payTime" label="支付时间" width="170">
        <template #default="scope">{{ scope.row.payTime || '—' }}</template>
      </el-table-column>
      <el-table-column prop="createTime" label="下单时间" width="170" />
      <el-table-column label="操作" width="110">
        <template #default="scope">
          <el-button link type="primary" size="small" @click="goDetail(scope.row)">查看详情</el-button>
        </template>
      </el-table-column>
    </el-table>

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
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  orderApi,
  orderStatusLabel,
  orderStatusTagType,
  type OrderMain,
} from '@/api/order'
import { handleErr } from '@/utils/error'

const route = useRoute()
const router = useRouter()
const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

const statusOptions = [
  { label: '待付款', value: 0 },
  { label: '待发货', value: 1 },
  { label: '部分发货', value: 2 },
  { label: '已发货', value: 3 },
  { label: '已完成', value: 4 },
  { label: '已取消', value: 5 },
]

const loading = ref(false)
const records = ref<OrderMain[]>([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const statusFilter = ref<number | undefined>(undefined)

const load = async () => {
  loading.value = true
  try {
    const page = await orderApi.adminPage({
      current: current.value,
      size: size.value,
      status: statusFilter.value,
    })
    records.value = page.records ?? []
    total.value = page.total ?? 0
  } catch (e) {
    handleErr(e, goLogin)
  } finally {
    loading.value = false
  }
}
onMounted(load)

const onFilterChange = () => {
  current.value = 1
  load()
}

const onPageChange = (page: number) => {
  current.value = page
  load()
}

const goDetail = (row: OrderMain) => {
  router.push(`/admin/orders/${row.orderNo}`)
}
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}
.tip {
  font-size: 12px;
  color: #909399;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
