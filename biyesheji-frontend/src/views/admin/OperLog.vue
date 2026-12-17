<template>
  <div>
    <div class="toolbar">
      <el-input
        v-model="titleInput"
        clearable
        placeholder="标题（如 商品审核）"
        style="width: 200px"
        @keyup.enter="onSearch"
      />
      <el-input
        v-model="operNameInput"
        clearable
        placeholder="操作人（如 admin）"
        style="width: 180px"
        @keyup.enter="onSearch"
      />
      <el-button type="primary" :loading="loading" @click="onSearch">查询</el-button>
      <el-button @click="onReset">重置</el-button>
    </div>

    <el-table v-loading="loading" :data="records" border style="width: 100%">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="title" label="操作标题" min-width="150" />
      <el-table-column label="类型" width="90">
        <template #default="scope">{{ operLogTypeLabel(scope.row.businessType) }}</template>
      </el-table-column>
      <el-table-column prop="method" label="方法" min-width="180" />
      <el-table-column prop="requestMethod" label="请求方式" width="90" />
      <el-table-column prop="operName" label="操作人" width="100" />
      <el-table-column prop="operUrl" label="请求地址" min-width="150" />
      <el-table-column prop="operIp" label="IP" width="130" />
      <el-table-column prop="operTime" label="操作时间" width="170" />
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
import { operLogApi, operLogTypeLabel, type OperLog } from '@/api/operLog'
import { handleErr } from '@/utils/error'

const route = useRoute()
const router = useRouter()
const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

const loading = ref(false)
const records = ref<OperLog[]>([])
const total = ref(0)
const current = ref(1)
const size = ref(10)

const titleInput = ref('')
const operNameInput = ref('')
const titleFilter = ref('')
const operNameFilter = ref('')

const load = async () => {
  loading.value = true
  try {
    const page = await operLogApi.page({
      current: current.value,
      size: size.value,
      title: titleFilter.value || undefined,
      operName: operNameFilter.value || undefined,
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

const onSearch = () => {
  titleFilter.value = titleInput.value.trim()
  operNameFilter.value = operNameInput.value.trim()
  current.value = 1
  load()
}

const onReset = () => {
  titleInput.value = ''
  operNameInput.value = ''
  titleFilter.value = ''
  operNameFilter.value = ''
  current.value = 1
  load()
}

const onPageChange = (page: number) => {
  current.value = page
  load()
}
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
