<template>
  <div style="padding: 20px;">
    <h1>数码商城首页</h1>
    <el-button type="danger" @click="logout">退出登录</el-button>
    <p>当前登录用户信息（通过 Token 获取）：</p>
    <el-descriptions v-if="userInfo" :column="1" border style="max-width: 480px;">
      <el-descriptions-item label="用户 ID">{{ userInfo.id }}</el-descriptions-item>
      <el-descriptions-item label="账号">{{ userInfo.username }}</el-descriptions-item>
      <el-descriptions-item label="昵称">{{ userInfo.nickname || '-' }}</el-descriptions-item>
      <el-descriptions-item label="状态">
        <el-tag :type="userInfo.status === 1 ? 'success' : 'danger'">
          {{ userInfo.status === 1 ? '正常' : '禁用' }}
        </el-tag>
      </el-descriptions-item>
    </el-descriptions>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { http } from '@/api/http'

interface UserInfo {
  id?: number
  username?: string
  nickname?: string
  status?: number
}

const router = useRouter()
const userInfo = ref<UserInfo>({})

// 带上 Token 请求当前用户信息
onMounted(() => {
  http
    .get<UserInfo>('/sysUser/info')
    .then((res) => {
      // http.ts 已经拆过包，这里 res 就是 data
      userInfo.value = res
    })
    .catch((e: Error) => {
      ElMessage.error(e.message || '获取用户信息失败')
      // token 失效时回到登录页
      if (e.message.includes('登录已过期')) {
        router.push('/login')
      }
    })
})

const logout = () => {
  localStorage.removeItem('token')
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>
