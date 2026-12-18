<template>
  <div>
    <div class="toolbar">
      <el-select
        v-model="statusFilter"
        clearable
        placeholder="全部状态"
        style="width: 190px"
        @change="onFilterChange"
      >
        <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
      </el-select>
      <el-button :loading="loading" @click="load">刷新</el-button>
      <span class="tip">
        {{ isMerchant ? '仅显示本店子单的退款申请；同意/拒绝后请刷新订单详情' : '管理员只读：退款审核由商家操作，平台裁决请到「平台裁决」页' }}
      </span>
    </div>

    <el-table v-loading="loading" :data="records" border style="width: 100%">
      <el-table-column prop="refundNo" label="退款单号" min-width="180" />
      <el-table-column label="订单号" min-width="180">
        <template #default="scope">
          <el-link v-if="scope.row.orderNo" type="primary" @click="goOrder(scope.row)">
            {{ scope.row.orderNo }}
          </el-link>
          <span v-else>—</span>
        </template>
      </el-table-column>
      <el-table-column prop="shopName" label="店铺" min-width="120" />
      <el-table-column prop="subOrderNo" label="子单号" min-width="170" />
      <el-table-column label="退款金额" width="110">
        <template #default="scope">¥{{ scope.row.refundAmount ?? '-' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="150">
        <template #default="scope">
          <el-tag :type="refundStatusTagType(scope.row.status)" size="small">
            {{ refundStatusLabel(scope.row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="退款原因" min-width="140" show-overflow-tooltip />
      <el-table-column
        prop="merchantReply"
        label="商家回复"
        min-width="120"
        show-overflow-tooltip
      />
      <el-table-column prop="appealReason" label="申诉理由" min-width="140" show-overflow-tooltip />
      <el-table-column prop="adminReply" label="管理员裁决" min-width="120" show-overflow-tooltip />
      <el-table-column prop="createTime" label="申请时间" width="170" />
      <el-table-column v-if="isMerchant" label="操作" width="150" fixed="right">
        <template #default="scope">
          <template v-if="scope.row.status === 0">
            <el-button
              link
              type="primary"
              size="small"
              :loading="actingId === scope.row.id"
              @click="onApprove(scope.row)"
            >
              同意
            </el-button>
            <el-button
              link
              type="danger"
              size="small"
              :loading="actingId === scope.row.id"
              @click="onReject(scope.row)"
            >
              拒绝
            </el-button>
          </template>
          <span v-else class="muted">—</span>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { refundApi, refundStatusLabel, refundStatusTagType, type RefundRecord } from '@/api/refund'
import { getRole } from '@/utils/auth'
import { handleErr } from '@/utils/error'

const route = useRoute()
const router = useRouter()
const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

const role = getRole()
const isMerchant = role === 'MERCHANT'

const statusOptions = [
  { label: '待商家审核', value: 0 },
  { label: '商家同意退款', value: 1 },
  { label: '商家已拒绝', value: 2 },
  { label: '待平台介入', value: 3 },
  { label: '平台同意退款', value: 4 },
  { label: '平台已拒绝', value: 5 },
  { label: '已关闭', value: 6 },
]

const loading = ref(false)
const records = ref<RefundRecord[]>([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const statusFilter = ref<number | undefined>(undefined)
const actingId = ref<number | null>(null)

const load = async () => {
  loading.value = true
  try {
    const page = await refundApi.adminPage({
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

const goOrder = (row: RefundRecord) => {
  if (!row.orderNo) return
  router.push(`/admin/orders/${row.orderNo}`)
}

const onApprove = async (row: RefundRecord) => {
  try {
    await ElMessageBox.confirm(
      `确认同意退款 ¥${row.refundAmount}？同意后子单变为已退款，退款金额计入主单`,
      '同意退款',
      { type: 'warning' },
    )
  } catch {
    return
  }
  actingId.value = row.id
  try {
    await refundApi.audit(row.id, { status: 1 })
    ElMessage.success('已同意退款')
    await load()
  } catch (e) {
    if (handleErr(e, goLogin)) return
    await load()
  } finally {
    actingId.value = null
  }
}

const onReject = async (row: RefundRecord) => {
  let reply = ''
  try {
    const res = await ElMessageBox.prompt('请输入拒绝原因（必填，最多 255 字）', '拒绝退款', {
      inputType: 'textarea',
      inputValidator: (v: string) => {
        const text = (v ?? '').trim()
        if (!text) return '拒绝必须填写原因'
        if (text.length > 255) return '不能超过 255 字'
        return true
      },
    })
    reply = String(res.value ?? '').trim()
  } catch {
    return
  }
  actingId.value = row.id
  try {
    await refundApi.audit(row.id, { status: 2, merchantReply: reply })
    ElMessage.success('已拒绝退款')
    await load()
  } catch (e) {
    if (handleErr(e, goLogin)) return
    await load()
  } finally {
    actingId.value = null
  }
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
.muted {
  color: #c0c4cc;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
