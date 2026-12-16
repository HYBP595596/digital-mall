<template>
  <div>
    <div style="margin-bottom: 20px">
      <el-button type="primary" @click="openDialog()">新增分类</el-button>
      <el-button :loading="loading" @click="fetchData">刷新</el-button>
    </div>

    <el-table :data="tableData" border style="width: 100%" v-loading="loading">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="分类名称" />
      <el-table-column prop="parentId" label="父级 ID" width="100" />
      <el-table-column prop="level" label="层级" width="100" />
      <el-table-column prop="sort" label="排序" width="100" />
      <el-table-column label="操作" width="200">
        <template #default="scope">
          <el-button size="small" @click="openDialog(scope.row)">编辑</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 弹窗表单 -->
    <el-dialog :title="form.id ? '编辑分类' : '新增分类'" v-model="dialogVisible" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="分类名称">
          <el-input v-model="form.name" placeholder="例如：手机数码" />
        </el-form-item>
        <el-form-item label="层级">
          <el-input-number v-model="form.level" :min="1" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, reactive } from 'vue'
import { http } from '@/api/http'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const saving = ref(false)
const tableData = ref([])
const dialogVisible = ref(false)

// 表单数据
const form = reactive({
  id: null as number | null,
  name: '',
  level: 1,
  sort: 0,
})

const fetchData = () => {
  loading.value = true
  http
    .get('/categories')
    .then((res: any) => {
      tableData.value = res
    })
    .catch((e: Error) => {
      ElMessage.error(e.message || '加载分类失败')
    })
    .finally(() => {
      loading.value = false
    })
}

const openDialog = (row?: any) => {
  if (row) {
    Object.assign(form, row)
  } else {
    Object.assign(form, { id: null, name: '', level: 1, sort: 0 })
  }
  dialogVisible.value = true
}

const save = () => {
  if (!form.name || !String(form.name).trim()) {
    ElMessage.warning('请输入分类名称')
    return
  }
  saving.value = true
  http
    .post('/categories', form)
    .then(() => {
      ElMessage.success('保存成功')
      dialogVisible.value = false
      fetchData()
    })
    .catch((e: Error) => {
      ElMessage.error(e.message || '保存失败')
    })
    .finally(() => {
      saving.value = false
    })
}

onMounted(() => {
  fetchData()
})
</script>
