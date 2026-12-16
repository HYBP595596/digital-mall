<template>
  <el-card shadow="never">
    <el-result icon="info" :title="title" sub-title="该模块正在开发中，后续会逐步补齐。">
      <template #extra>
        <el-button type="primary" @click="router.push('/admin/dashboard')">返回控制台</el-button>
      </template>
    </el-result>
  </el-card>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

// 根据路径给出对应标题，避免为每个占位页面单独建文件
const titleMap: Record<string, string> = {
  '/admin/my-orders': '我的订单',
  '/admin/shop-audit': '商家入驻审核',
  '/admin/all-orders': '全平台订单',
}

const title = computed(() => titleMap[route.path] || '功能开发中')
</script>
