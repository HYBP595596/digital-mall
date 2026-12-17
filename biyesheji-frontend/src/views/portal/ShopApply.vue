<template>
  <div class="apply-page">
    <header class="navbar">
      <el-button link type="primary" @click="router.push('/')">← 返回首页</el-button>
      <div class="brand">数码商城 · 申请入驻</div>
      <span class="spacer" />
      <span class="user">{{ userInfo.nickname || userInfo.username || '游客' }}</span>
    </header>

    <main class="content">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="提交入驻申请后由管理员审核；通过后将自动创建店铺并授予商家角色，需重新登录才会生效。"
      />

      <el-card shadow="never" class="block">
        <template #header><span class="block-title">提交入驻申请</span></template>
        <el-form label-width="120px" @submit.prevent>
          <el-form-item label="店铺名称">
            <el-input v-model="form.shopName" maxlength="100" show-word-limit placeholder="例如：数码优选旗舰店" />
          </el-form-item>
          <el-form-item label="身份证/营业执照号">
            <el-input v-model="form.idCard" maxlength="100" show-word-limit placeholder="请输入证件号" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="submitting" @click="onSubmit">提交申请</el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <el-card shadow="never" class="block">
        <template #header>
          <span class="block-title">我的申请记录</span>
          <el-button link type="primary" size="small" style="float: right" @click="loadMy">刷新</el-button>
        </template>
        <div v-if="myList.length === 0" class="empty-tip">暂无申请记录</div>
        <el-table v-else :data="myList" border style="width: 100%">
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="shopName" label="店铺名称" />
          <el-table-column prop="idCard" label="证件号" width="200" />
          <el-table-column label="状态" width="100">
            <template #default="scope">
              <el-tag :type="shopApplyStatusTagType(scope.row.status)" size="small">
                {{ shopApplyStatusLabel(scope.row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="remark" label="驳回原因" min-width="160">
            <template #default="scope">{{ scope.row.remark || '—' }}</template>
          </el-table-column>
          <el-table-column prop="createTime" label="申请时间" width="170" />
        </el-table>
      </el-card>
    </main>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  shopApplyApi,
  shopApplyStatusLabel,
  shopApplyStatusTagType,
  type ShopApply,
} from '@/api/shop'
import { handleErr } from '@/utils/error'
import { getUserInfo, type CurrentUser } from '@/utils/auth'

const route = useRoute()
const router = useRouter()
const userInfo = ref<Partial<CurrentUser>>(getUserInfo())
const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

const form = reactive({
  shopName: '',
  idCard: '',
})
const submitting = ref(false)
const myList = ref<ShopApply[]>([])

const loadMy = async () => {
  try {
    myList.value = await shopApplyApi.my()
  } catch (e) {
    handleErr(e, goLogin)
  }
}

const onSubmit = async () => {
  const shopName = form.shopName.trim()
  const idCard = form.idCard.trim()
  if (!shopName) {
    ElMessage.warning('请填写店铺名称')
    return
  }
  if (!idCard) {
    ElMessage.warning('请填写身份证/营业执照号')
    return
  }
  submitting.value = true
  try {
    await shopApplyApi.apply({ shopName, idCard })
    ElMessage.success('申请已提交，请等待管理员审核')
    form.shopName = ''
    form.idCard = ''
    await loadMy()
  } catch (e) {
    handleErr(e, goLogin)
  } finally {
    submitting.value = false
  }
}

onMounted(loadMy)
</script>

<style scoped>
.apply-page {
  min-height: 100vh;
  background: #f5f7fa;
}
.navbar {
  height: 60px;
  padding: 0 24px;
  background: #fff;
  border-bottom: 1px solid #e6e6e6;
  display: flex;
  align-items: center;
  gap: 16px;
}
.brand {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}
.spacer {
  flex: 1;
}
.user {
  color: #606266;
  font-size: 14px;
}
.content {
  max-width: 860px;
  margin: 0 auto;
  padding: 16px 24px 32px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.block :deep(.el-card__header) {
  padding: 10px 16px;
}
.block-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.empty-tip {
  color: #909399;
  font-size: 13px;
}
</style>
