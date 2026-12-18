<template>
  <el-container class="layout-container">
    <el-aside width="220px" class="aside">
      <div class="logo">数码商城办公区</div>

      <el-menu
        :default-active="route.path"
        router
        background-color="#001529"
        text-color="#c0c4cc"
        active-text-color="#409EFF"
        class="menu"
      >
        <!-- 管理员和商家都能看 -->
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataLine /></el-icon>
          <span>控制台</span>
        </el-menu-item>

        <el-menu-item index="/admin/category">
          <el-icon><Menu /></el-icon>
          <span>分类管理</span>
        </el-menu-item>

        <!-- 商家专属 -->
        <el-menu-item v-if="role === 'MERCHANT'" index="/admin/my-orders">
          <el-icon><ShoppingCart /></el-icon>
          <span>我的订单</span>
        </el-menu-item>

        <el-menu-item v-if="role === 'MERCHANT'" index="/admin/spu-publish">
          <el-icon><Plus /></el-icon>
          <span>发布商品</span>
        </el-menu-item>

        <!-- 管理员和商家都能看（管理员只读，审核由商家操作） -->
        <el-menu-item v-if="role === 'MERCHANT' || role === 'ADMIN'" index="/admin/refund-audit">
          <el-icon><Document /></el-icon>
          <span>退款审核</span>
        </el-menu-item>

        <!-- 管理员专属 -->
        <el-menu-item v-if="role === 'ADMIN'" index="/admin/shop-audit">
          <el-icon><Check /></el-icon>
          <span>商家审核</span>
        </el-menu-item>

        <el-menu-item v-if="role === 'ADMIN'" index="/admin/spu-audit">
          <el-icon><List /></el-icon>
          <span>商品审核</span>
        </el-menu-item>

        <el-menu-item v-if="role === 'ADMIN'" index="/admin/all-orders">
          <el-icon><List /></el-icon>
          <span>全平台订单</span>
        </el-menu-item>

        <el-menu-item v-if="role === 'ADMIN'" index="/admin/refund-platform">
          <el-icon><Check /></el-icon>
          <span>平台裁决</span>
        </el-menu-item>

        <el-menu-item v-if="role === 'ADMIN'" index="/admin/oper-log">
          <el-icon><Document /></el-icon>
          <span>操作日志</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-left">后台管理</div>
        <div class="header-right">
          <span class="welcome">
            欢迎您，{{ userInfo.nickname || userInfo.username || '未登录' }}
            <el-tag :type="role === 'ADMIN' ? 'danger' : 'warning'" size="small" style="margin-left: 8px">
              {{ roleText }}
            </el-tag>
          </span>
          <el-button type="danger" link style="margin-left: 20px" @click="logout">退出登录</el-button>
        </div>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Check, DataLine, Document, List, Menu, Plus, ShoppingCart } from '@element-plus/icons-vue'
import { userApi, type UserInfo } from '@/api/user'
import { clearSession, getRole, getUserInfo, roleLabel, type UserRole } from '@/utils/auth'

const route = useRoute()
const router = useRouter()

const role = ref<UserRole>(getRole())
// 先用 localStorage 里的缓存渲染，避免白屏
const userInfo = ref<Partial<UserInfo>>(getUserInfo())
const roleText = computed(() => roleLabel(role.value))

onMounted(async () => {
  role.value = getRole()
  try {
    // 用后端返回的最新信息覆盖缓存（顺便验证 token 是否还有效）
    const fresh = await userApi.info()
    userInfo.value = fresh
    localStorage.setItem('userInfo', JSON.stringify(fresh))
  } catch (e) {
    ElMessage.error((e as Error).message || '获取用户信息失败')
    clearSession()
    router.push('/login')
  }
})

const logout = () => {
  clearSession()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.layout-container {
  height: 100vh;
}
.aside {
  background-color: #001529;
  display: flex;
  flex-direction: column;
}
.logo {
  height: 60px;
  line-height: 60px;
  text-align: center;
  color: #fff;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 1px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}
.menu {
  border-right: none;
  flex: 1;
}
.header {
  background: #fff;
  border-bottom: 1px solid #e6e6e6;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.header-left {
  font-weight: 600;
  color: #303133;
}
.header-right {
  display: flex;
  align-items: center;
}
.welcome {
  color: #606266;
  font-size: 14px;
}
.main {
  background: #f0f2f5;
  padding: 20px;
}
</style>
