<template>
  <div>
    <div class="toolbar">
      <span class="tip">待审核商品（审核通过后自动上架；驳回需填写原因）</span>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </div>

    <el-table v-loading="loading" :data="records" border style="width: 100%">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="name" label="商品名称" min-width="180" />
      <el-table-column prop="shopId" label="店铺 ID" width="90" />
      <el-table-column prop="categoryId" label="分类 ID" width="90" />
      <el-table-column label="价格区间" width="170">
        <template #default="scope">
          <span v-if="scope.row.minPrice == null && scope.row.maxPrice == null">—</span>
          <span v-else>¥{{ scope.row.minPrice ?? '-' }} ~ ¥{{ scope.row.maxPrice ?? '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="提交时间" width="170" />
      <el-table-column label="操作" width="160">
        <template #default="scope">
          <el-button type="success" size="small" @click="onApprove(scope.row)">通过</el-button>
          <el-button type="danger" size="small" @click="onReject(scope.row)">驳回</el-button>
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
import type { Spu } from '@/api/spu'
import { spuAuditApi } from '@/api/shop'
import { handleErr } from '@/utils/error'

const route = useRoute()
const router = useRouter()
const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

const loading = ref(false)
const records = ref<Spu[]>([])
const total = ref(0)
const current = ref(1)
const size = ref(10)

const load = async () => {
  loading.value = true
  try {
    const page = await spuAuditApi.pendingPage({ current: current.value, size: size.value })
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

const onApprove = async (row: Spu) => {
  try {
    await ElMessageBox.confirm(`确认通过商品「${row.name}」的审核并上架？`, '商品审核', {
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    await spuAuditApi.audit(row.id, { auditStatus: 1 })
    ElMessage.success('审核通过，商品已上架')
    await load()
  } catch (e) {
    if (handleErr(e, goLogin)) return
    await load()
  }
}

const onReject = async (row: Spu) => {
  let reason = ''
  try {
    const res = await ElMessageBox.prompt('请输入驳回原因', '驳回商品审核', {
      inputType: 'textarea',
      inputPlaceholder: '例如：图片不清晰',
      inputValidator: (value: string) => (value && value.trim() ? true : '驳回原因不能为空'),
    })
    reason = (res.value ?? '').trim()
  } catch {
    return
  }
  try {
    await spuAuditApi.audit(row.id, { auditStatus: 2, auditReason: reason })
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
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}
.tip {
  color: #909399;
  font-size: 13px;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
