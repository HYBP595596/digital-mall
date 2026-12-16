<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>控制台</span>
        </div>
      </template>

      <el-descriptions :column="2" border>
        <el-descriptions-item label="账号">{{ userInfo.username || '-' }}</el-descriptions-item>
        <el-descriptions-item label="昵称">{{ userInfo.nickname || '-' }}</el-descriptions-item>
        <el-descriptions-item label="角色">
          <el-tag :type="role === 'ADMIN' ? 'danger' : 'warning'">{{ roleText }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="账号状态">
          <el-tag :type="userInfo.status === 1 ? 'success' : 'danger'">
            {{ userInfo.status === 1 ? '正常' : '禁用' }}
          </el-tag>
        </el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-row :gutter="16" style="margin-top: 16px">
      <el-col :span="8">
        <el-card shadow="never">
          <div class="stat-label">商品分类</div>
          <div class="stat-value">{{ stats.categories }}</div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <div class="stat-label">数据库表</div>
          <div class="stat-value">{{ stats.tables }}</div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <div class="stat-label">系统用户</div>
          <div class="stat-value">{{ stats.users }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-alert
      style="margin-top: 16px"
      type="info"
      :closable="false"
      title="提示"
      description="左侧菜单会根据当前登录角色动态显示：商家可见「我的订单」，管理员可见「商家入驻审核」「全平台订单」。"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { http } from '@/api/http'
import { userApi, type UserInfo } from '@/api/user'
import { getRole, getUserInfo, roleLabel, type UserRole } from '@/utils/auth'

interface HealthData {
  tableCount?: number
  userCount?: number
  categoryCount?: number
}

const role = ref<UserRole>(getRole())
const userInfo = ref<Partial<UserInfo>>(getUserInfo())
const roleText = computed(() => roleLabel(role.value))

const stats = reactive({
  categories: 0,
  tables: 0,
  users: 0,
})

onMounted(async () => {
  try {
    const fresh = await userApi.info()
    userInfo.value = fresh
  } catch (e) {
    ElMessage.error((e as Error).message || '获取用户信息失败')
  }
  try {
    const health = await http.get<HealthData>('/db/health')
    stats.categories = health.categoryCount ?? 0
    stats.tables = health.tableCount ?? 0
    stats.users = health.userCount ?? 0
  } catch {
    // 统计失败不影响页面展示
  }
})
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.stat-label {
  color: #909399;
  font-size: 13px;
}
.stat-value {
  font-size: 26px;
  font-weight: 600;
  color: #303133;
  margin-top: 8px;
}
</style>
