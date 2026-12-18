<template>
  <div class="spu-publish">
    <div class="head">
      <span class="page-title">发布商品</span>
      <span class="tip">提交后为待审核状态，管理员审核通过后自动上架</span>
    </div>

    <!-- 基本信息 -->
    <el-card shadow="never" class="block">
      <template #header><span class="block-title">基本信息</span></template>
      <el-form label-width="100px">
        <el-form-item label="商品名称" required>
          <el-input v-model="form.name" maxlength="100" show-word-limit placeholder="例如：某品牌手机" />
        </el-form-item>
        <el-form-item label="副标题">
          <el-input v-model="form.subtitle" maxlength="200" show-word-limit placeholder="一句话卖点（选填）" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="分类" required>
              <el-select
                v-model="form.categoryId"
                placeholder="请选择分类"
                style="width: 100%"
                @change="onCategoryChange"
              >
                <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="品牌">
              <el-select v-model="form.brandId" clearable placeholder="请选择品牌（选填）" style="width: 100%">
                <el-option v-for="b in brands" :key="b.id" :label="b.name" :value="b.id" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="主图">
          <div class="img-row">
            <input type="file" accept="image/jpeg,image/png,image/webp" @change="onMainImageChange" />
            <span v-if="uploading" class="uploading">上传中...</span>
            <img v-if="form.mainImage" :src="form.mainImage" class="preview" alt="主图" />
            <el-button v-if="form.mainImage" link type="danger" size="small" @click="form.mainImage = ''">
              清除
            </el-button>
          </div>
        </el-form-item>
        <el-form-item label="图集">
          <div class="img-row">
            <input
              type="file"
              multiple
              accept="image/jpeg,image/png,image/webp"
              @change="onGalleryChange"
            />
            <span v-if="uploadingGallery" class="uploading">上传中...</span>
          </div>
          <div v-if="galleryUrls.length" class="gallery">
            <div v-for="(u, i) in galleryUrls" :key="u + i" class="gallery-item">
              <img :src="u" class="preview" alt="图集" />
              <el-button link type="danger" size="small" @click="removeGallery(i)">移除</el-button>
            </div>
          </div>
        </el-form-item>
        <el-form-item label="商品描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="选填" />
        </el-form-item>
      </el-form>
    </el-card>

    <!-- SKU -->
    <el-card shadow="never" class="block">
      <template #header>
        <span class="block-title">SKU 规格</span>
        <el-button type="primary" link size="small" style="float: right" @click="addSku">+ 添加 SKU</el-button>
      </template>
      <div v-for="(sku, idx) in skuRows" :key="idx" class="sku-row">
        <div class="sku-head">
          <span class="sku-index">SKU {{ idx + 1 }}</span>
          <el-button v-if="skuRows.length > 1" link type="danger" size="small" @click="removeSku(idx)">
            删除该 SKU
          </el-button>
        </div>
        <div class="sku-fields">
          <div class="field wide">
            <span class="label">规格（键=值，逗号分隔，如 颜色=黑色,内存=12+256G）</span>
            <el-input v-model="sku.specText" maxlength="500" placeholder="颜色=黑色,内存=12+256G" />
          </div>
          <div class="field">
            <span class="label">SKU 名称（留空则用规格值拼接）</span>
            <el-input v-model="sku.skuName" maxlength="100" placeholder="如：黑色 12+256G" />
          </div>
          <div class="field small">
            <span class="label">价格</span>
            <el-input-number v-model="sku.price" :min="0.01" :precision="2" :step="100" style="width: 100%" />
          </div>
          <div class="field small">
            <span class="label">库存</span>
            <el-input-number v-model="sku.stock" :min="0" :step="1" style="width: 100%" />
          </div>
          <div class="field small">
            <span class="label">SKU 编码（选填）</span>
            <el-input v-model="sku.skuCode" maxlength="64" />
          </div>
          <div class="field">
            <span class="label">SKU 图片</span>
            <div class="img-row">
              <input
                type="file"
                accept="image/jpeg,image/png,image/webp"
                @change="onSkuImageChange($event, idx)"
              />
              <img v-if="sku.image" :src="sku.image" class="preview" alt="SKU 图" />
              <el-button v-if="sku.image" link type="danger" size="small" @click="sku.image = ''">
                清除
              </el-button>
            </div>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 参数 -->
    <el-card shadow="never" class="block">
      <template #header><span class="block-title">商品参数（选填）</span></template>
      <div v-if="!form.categoryId" class="empty-tip">请先选择分类</div>
      <div v-else-if="paramRows.length === 0" class="empty-tip">该分类暂无参数项（可留空）</div>
      <div v-else class="param-list">
        <div v-for="p in paramRows" :key="p.paramItemId" class="param-row">
          <span class="param-label">{{ p.name }}</span>
          <el-select
            v-if="p.options.length > 0"
            v-model="p.value"
            filterable
            allow-create
            clearable
            placeholder="选择或输入"
            style="width: 320px"
          >
            <el-option v-for="o in p.options" :key="o" :label="o" :value="o" />
          </el-select>
          <el-input v-else v-model="p.value" maxlength="50" placeholder="选填" style="width: 320px" />
        </div>
      </div>
    </el-card>

    <!-- 特点标签 -->
    <el-card shadow="never" class="block">
      <template #header><span class="block-title">特点标签（选填）</span></template>
      <div class="tag-row">
        <el-input
          v-model="tagInput"
          maxlength="50"
          placeholder="输入标签后回车添加（最多 50 字）"
          style="width: 320px"
          @keyup.enter="addTag"
        />
        <el-button @click="addTag">添加</el-button>
      </div>
      <div v-if="featureTags.length" class="tag-list">
        <el-tag v-for="t in featureTags" :key="t" closable @close="removeTag(t)">{{ t }}</el-tag>
      </div>
    </el-card>

    <div class="footer">
      <el-button @click="resetForm">重置</el-button>
      <el-button type="primary" :loading="submitting" @click="onSubmit">提交发布</el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { categoryApi, type Category } from '@/api/category'
import {
  spuApi,
  type Brand,
  type ParamPanelItem,
  type SkuInput,
  type SpuPublishPayload,
} from '@/api/spu'
import { ApiError, uploadFile } from '@/api/http'
import { handleErr } from '@/utils/error'

const route = useRoute()
const router = useRouter()
const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

const ALLOWED_TYPES = ['image/jpeg', 'image/png', 'image/webp']
const MAX_SIZE = 5 * 1024 * 1024

const categories = ref<Category[]>([])
const brands = ref<Brand[]>([])

interface SkuRow {
  specText: string
  skuName: string
  skuCode: string
  price: number
  stock: number
  image: string
}
const newSkuRow = (): SkuRow => ({
  specText: '',
  skuName: '',
  skuCode: '',
  price: 0,
  stock: 0,
  image: '',
})

interface ParamRow {
  paramItemId: number
  name: string
  options: string[]
  value: string
}

const form = reactive({
  name: '',
  subtitle: '',
  categoryId: undefined as number | undefined,
  brandId: undefined as number | undefined,
  mainImage: '',
  description: '',
})
const galleryUrls = ref<string[]>([])
const skuRows = ref<SkuRow[]>([newSkuRow()])
const paramRows = ref<ParamRow[]>([])
const featureTags = ref<string[]>([])
const tagInput = ref('')
const uploading = ref(false)
const uploadingGallery = ref(false)
const submitting = ref(false)

const checkFile = (file: File): boolean => {
  if (!ALLOWED_TYPES.includes(file.type)) {
    ElMessage.warning('仅支持 jpg/png/webp 图片')
    return false
  }
  if (file.size > MAX_SIZE) {
    ElMessage.warning('图片不能超过 5MB')
    return false
  }
  return true
}

const uploadOne = async (file: File): Promise<string | null> => {
  if (!checkFile(file)) return null
  try {
    const res = await uploadFile(file)
    return res.url
  } catch (e) {
    if (e instanceof ApiError && e.code === 401) {
      goLogin()
      return null
    }
    handleErr(e, goLogin)
    return null
  }
}

const onMainImageChange = async (e: Event) => {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  uploading.value = true
  const url = await uploadOne(file)
  uploading.value = false
  if (url) {
    form.mainImage = url
    ElMessage.success('主图上传成功')
  }
  input.value = ''
}

const onGalleryChange = async (e: Event) => {
  const input = e.target as HTMLInputElement
  const files = Array.from(input.files ?? [])
  if (files.length === 0) return
  uploadingGallery.value = true
  for (const f of files) {
    const url = await uploadOne(f)
    if (url) galleryUrls.value.push(url)
  }
  uploadingGallery.value = false
  input.value = ''
}

const onSkuImageChange = async (e: Event, idx: number) => {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  const row = skuRows.value[idx]
  if (!row) return
  const url = await uploadOne(file)
  if (url) {
    row.image = url
    ElMessage.success('SKU 图上传成功')
  }
  input.value = ''
}

const removeGallery = (i: number) => {
  galleryUrls.value.splice(i, 1)
}

const addSku = () => {
  skuRows.value.push(newSkuRow())
}

const removeSku = (idx: number) => {
  if (skuRows.value.length <= 1) return
  skuRows.value.splice(idx, 1)
}

const onCategoryChange = async () => {
  paramRows.value = []
  if (!form.categoryId) return
  try {
    const items: ParamPanelItem[] = await spuApi.paramPanel(form.categoryId)
    paramRows.value = (items ?? []).map((it) => ({
      paramItemId: it.paramItemId,
      name: it.name,
      options: it.options ?? [],
      value: '',
    }))
  } catch {
    paramRows.value = []
  }
}

const addTag = () => {
  const t = tagInput.value.trim()
  if (!t) return
  if (t.length > 50) {
    ElMessage.warning('标签最多 50 字')
    return
  }
  if (featureTags.value.includes(t)) {
    ElMessage.warning('标签已存在')
    return
  }
  featureTags.value.push(t)
  tagInput.value = ''
}

const removeTag = (t: string) => {
  featureTags.value = featureTags.value.filter((x) => x !== t)
}

/** 解析 "颜色=黑色,内存=12+256G" → 对象；非法格式返回 null */
const parseSpecText = (text: string): Record<string, string> | null => {
  const s = text.trim()
  if (!s) return {}
  const obj: Record<string, string> = {}
  for (const raw of s.split(/[,，]/)) {
    const p = raw.trim()
    if (!p) continue
    const eq = p.indexOf('=')
    if (eq <= 0 || eq === p.length - 1) return null
    const k = p.slice(0, eq).trim()
    const v = p.slice(eq + 1).trim()
    if (!k || !v) return null
    obj[k] = v
  }
  return obj
}

const buildSkuName = (row: SkuRow): string => {
  if (row.skuName.trim()) return row.skuName.trim()
  const obj = parseSpecText(row.specText)
  if (obj && Object.keys(obj).length > 0) {
    return Object.values(obj).join(' ').slice(0, 100)
  }
  return ''
}

const resetForm = () => {
  form.name = ''
  form.subtitle = ''
  form.categoryId = undefined
  form.brandId = undefined
  form.mainImage = ''
  form.description = ''
  galleryUrls.value = []
  skuRows.value = [newSkuRow()]
  paramRows.value = []
  featureTags.value = []
  tagInput.value = ''
}

const onSubmit = async () => {
  if (!form.name.trim()) {
    ElMessage.warning('请填写商品名称')
    return
  }
  if (!form.categoryId) {
    ElMessage.warning('请选择分类')
    return
  }
  const skuList: SkuInput[] = []
  for (let i = 0; i < skuRows.value.length; i++) {
    const r = skuRows.value[i]
    if (!r) continue
    const spec = parseSpecText(r.specText)
    if (spec === null) {
      ElMessage.warning(`SKU ${i + 1} 的规格格式错误，应为 键=值，用逗号分隔`)
      return
    }
    const skuName = buildSkuName(r)
    if (!skuName) {
      ElMessage.warning(`SKU ${i + 1} 的 SKU 名称不能为空（或填写规格值）`)
      return
    }
    if (!(r.price > 0)) {
      ElMessage.warning(`SKU ${i + 1} 的价格必须大于 0`)
      return
    }
    if (r.stock < 0) {
      ElMessage.warning(`SKU ${i + 1} 的库存不能小于 0`)
      return
    }
    skuList.push({
      skuCode: r.skuCode.trim() || undefined,
      skuName,
      specJson: JSON.stringify(spec),
      image: r.image || undefined,
      price: r.price,
      stock: r.stock,
    })
  }
  if (skuList.length === 0) {
    ElMessage.warning('至少添加 1 个 SKU')
    return
  }

  const paramValues = paramRows.value
    .map((p) => ({ paramItemId: p.paramItemId, paramValue: p.value.trim() }))
    .filter((p) => p.paramValue.length > 0)

  const payload: SpuPublishPayload = {
    name: form.name.trim(),
    subtitle: form.subtitle.trim() || undefined,
    categoryId: form.categoryId,
    brandId: form.brandId ?? undefined,
    mainImage: form.mainImage || undefined,
    images: galleryUrls.value.length ? JSON.stringify(galleryUrls.value) : undefined,
    description: form.description.trim() || undefined,
    skuList,
    paramValues: paramValues.length ? paramValues : undefined,
    featureTags: featureTags.value.length ? featureTags.value : undefined,
  }

  submitting.value = true
  try {
    const res = await spuApi.publish(payload)
    ElMessage.success(`发布成功（商品 ID ${res.id}），已提交管理员审核`)
    resetForm()
  } catch (e) {
    if (e instanceof ApiError && e.code === 401) {
      goLogin()
      return
    }
    handleErr(e, goLogin)
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  try {
    const [cats, brandList] = await Promise.all([categoryApi.list(), spuApi.brands()])
    categories.value = cats ?? []
    brands.value = brandList ?? []
  } catch (e) {
    handleErr(e, goLogin)
  }
})
</script>

<style scoped>
.spu-publish {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.head {
  display: flex;
  align-items: baseline;
  gap: 12px;
}
.page-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}
.tip {
  font-size: 12px;
  color: #909399;
}
.block :deep(.el-card__header) {
  padding: 10px 16px;
}
.block-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.img-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.uploading {
  font-size: 12px;
  color: #e6a23c;
}
.preview {
  width: 64px;
  height: 64px;
  object-fit: cover;
  border-radius: 4px;
  border: 1px solid #ebeef5;
}
.gallery {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 8px;
}
.gallery-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}
.sku-row {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 10px 12px;
  margin-bottom: 10px;
}
.sku-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.sku-index {
  font-size: 13px;
  font-weight: 600;
  color: #409eff;
}
.sku-fields {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 14px;
}
.field {
  display: flex;
  flex-direction: column;
  gap: 4px;
  width: 220px;
}
.field.wide {
  width: 340px;
}
.field.small {
  width: 140px;
}
.field .label {
  font-size: 12px;
  color: #909399;
}
.empty-tip {
  color: #909399;
  font-size: 13px;
}
.param-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 10px;
}
.param-label {
  width: 110px;
  font-size: 13px;
  color: #606266;
  text-align: right;
}
.tag-row {
  display: flex;
  align-items: center;
  gap: 10px;
}
.tag-list {
  margin-top: 10px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 12px 16px;
  background: #fff;
  border-radius: 4px;
}
</style>
