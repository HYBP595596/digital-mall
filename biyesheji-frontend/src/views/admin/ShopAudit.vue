<template>
  <div>
    <div class="toolbar">
      <el-select v-model="statusFilter" clearable placeholder="全部状态" style="width: 140px" @change="onFilterChange">
        <el-option label="待审核" :value="0" />
        <el-option label="已通过" :value="1" />
        <el-option label="已驳回" :value="2" />
      </el-select>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </div>

    <el-table v-loading="loading" :data="records" border style="width: 100%">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="userId" label="申请人 userId" width="120" />
      <el-table-column prop="shopName" label="店铺名称" />
      <el-table-column prop="idCard" label="证件号" width="200" />
      <el-table-column label="状态" width="100">
        <template #default="scope">
          <el-tag :type="shopApplyStatusTagType(scope.row.status)" size="small">
            {{ shopApplyStatusLabel(scope.row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="审核意见" min-width="140">
        <template #default="scope">{{ scope.row.remark || '—' }}</template>
      </el-table-column>
      <el-table-column prop="createTime" label="申请时间" width="170" />
      <el-table-column label="操作" width="160">
        <template #default="scope">
          <template v-if="scope.row.status === 0">
            <el-button type="success" size="small" @click="onApprove(scope.row)">通过</el-button>
            <el-button type="danger" size="small" @click="onReject(scope.row)">驳回</el-button>
          </template>
          <span v-else class="done-tip">已处理</span>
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
import {
  shopApplyApi,
  shopApplyStatusLabel,
  shopApplyStatusTagType,
  type ShopApply,
} from '@/api/shop'
import { handleErr } from '@/utils/error'

const route = useRoute()
const router = useRouter()
const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

const loading = ref(false)
const records = ref<ShopApply[]>([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const statusFilter = ref<number | undefined>(0)

const load = async () => {
  loading.value = true
  try {
    const page = await shopApplyApi.adminPage({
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

const onApprove = async (row: ShopApply) => {
  try {
    await ElMessageBox.confirm(
      `确认通过「${row.shopName}」的入驻申请？通过后将自动创建店铺并授予商家角色，用户需重新登录才生效。`,
      '通过入驻申请',
      { type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await shopApplyApi.audit(row.id, { status: 1 })
    ElMessage.success('审核通过，该用户需重新登录才能获得商家身份')
    await load()
  } catch (e) {
    if (handleErr(e, goLogin)) return
    await load()
  }
}

const onReject = async (row: ShopApply) => {
  let remark = ''
  try {
    const res = await ElMessageBox.prompt('请输入驳回原因', '驳回入驻申请', {
      inputType: 'textarea',
      inputPlaceholder: '例如：证件资料不清晰',
      inputValidator: (value: string) => (value && value.trim() ? true : '驳回原因不能为空'),
    })
    remark = (res.value ?? '').trim()
  } catch {
    return
  }
  try {
    await shopApplyApi.audit(row.id, { status: 2, remark })
    ElMessage.success('已驳回')
    await load()
  } catch (e) {
    if (handleErr(e, goLogin)) return
    await load()
  }
}
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 14px;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
.done-tip {
  color: #909399;
  font-size: 13px;
}
</style>
