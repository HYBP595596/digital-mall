<template>
  <div class="login-container">
    <el-card class="login-card">
      <h2>数码商城登录</h2>
      <p class="sub">管理员 / 商家进入办公区，普通用户进入商城</p>

      <el-form label-width="80px" @submit.prevent>
        <el-form-item label="账号">
          <el-input v-model="form.username" placeholder="请输入账号" @keyup.enter="handleLogin" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            show-password
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-button type="primary" style="width: 100%" :loading="loading" @click="handleLogin">
          立即登录
        </el-button>
      </el-form>

      <el-divider />
      <div class="tips">
        <div>管理员：admin / 123456</div>
        <div>商家：merchant / 123456</div>
        <div>普通用户：user / 123456</div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { userLogin } from '@/api/user'
import { saveSession } from '@/utils/auth'

const router = useRouter()
const loading = ref(false)

const form = reactive({
  username: 'admin',
  password: '123456',
})

const handleLogin = async () => {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  loading.value = true
  try {
    const res = await userLogin(form)

    // 保存 token / userInfo / role（key 统一由 utils/auth 管理）
    saveSession(res.token, res.userInfo, res.role)

    ElMessage.success(`登录成功，欢迎 ${res.userInfo?.nickname || res.userInfo?.username || ''}`)

    // 核心分流：管理员、商家进后台；其他进前台商城
    if (res.role === 'ADMIN' || res.role === 'MERCHANT') {
      router.push('/admin')
    } else {
      router.push('/')
    }
  } catch (e) {
    // 后端返回的 msg 会作为 Error.message 抛出
    ElMessage.error((e as Error).message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container {
  height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background-color: #f0f2f5;
}
.login-card {
  width: 420px;
  padding: 20px;
}
h2 {
  margin: 0 0 6px;
  text-align: center;
  color: #303133;
}
.sub {
  margin: 0 0 20px;
  text-align: center;
  color: #909399;
  font-size: 12px;
}
.tips {
  color: #909399;
  font-size: 12px;
  line-height: 1.8;
  text-align: center;
}
</style>
