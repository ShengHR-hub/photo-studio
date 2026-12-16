<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import ImageUploader from '@/components/ImageUploader.vue'

const route = useRoute()
const router = useRouter()

const packageId = computed(() => (route.params.id ? Number(route.params.id) : null))
const isEdit = computed(() => !!packageId.value)

const MAX_SAMPLES = 20

const loading = ref(false)
const saving = ref(false)
const categories = ref([])
const formRef = ref(null)

const form = reactive({
  categoryId: null,
  name: '',
  cover: '',
  price: null,
  deposit: 0,
  outfitCount: 1,
  retouchCount: 1,
  negativeCount: 0,
  durationDesc: '',
  maxPeople: 1,
  content: '',
  notice: '',
  isRecommend: 0,
  sort: 0
})

const rules = {
  categoryId: [{ required: true, message: '请选择套餐类型', trigger: 'change' }],
  name: [
    { required: true, message: '请输入套餐名称', trigger: 'blur' },
    { min: 2, max: 30, message: '套餐名称需为 2-30 个字符', trigger: 'blur' }
  ],
  price: [{ required: true, message: '请输入价格', trigger: 'blur' }],
  outfitCount: [{ required: true, message: '请输入服装套数', trigger: 'blur' }],
  retouchCount: [{ required: true, message: '请输入精修张数', trigger: 'blur' }],
  maxPeople: [{ required: true, message: '请输入适用人数', trigger: 'blur' }],
  content: [{ required: true, message: '请填写服务内容', trigger: 'blur' }]
}

async function loadCategories() {
  try {
    const res = await adminApi.categoryList()
    categories.value = res.data || []
  } catch {
    categories.value = []
  }
}

async function load() {
  if (!isEdit.value) return
  loading.value = true
  try {
    const res = await adminApi.packageDetail(packageId.value)
    const d = res.data || {}
    const pkg = d.pkg || {}
    form.categoryId = pkg.categoryId || null
    form.name = pkg.name || ''
    form.cover = pkg.cover || ''
    form.price = pkg.price === null || pkg.price === undefined ? null : Number(pkg.price)
    form.deposit = pkg.deposit === null || pkg.deposit === undefined ? 0 : Number(pkg.deposit)
    form.outfitCount = pkg.outfitCount || 1
    form.retouchCount = pkg.retouchCount || 1
    form.negativeCount = pkg.negativeCount || 0
    form.durationDesc = pkg.durationDesc || ''
    form.maxPeople = pkg.maxPeople || 1
    form.content = d.content || ''
    form.notice = d.notice || ''
    form.isRecommend = pkg.isRecommend || 0
    form.sort = pkg.sort || 0
    samples.value = (d.samples || []).map((s) => ({ ...s, _title: s.title || '' }))
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loading.value = false
  }
}

async function save() {
  const ok = await formRef.value.validate().catch(() => false)
  if (!ok) return
  if (!form.cover) {
    ElMessage.warning('请先上传封面图')
    return
  }
  if (Number(form.deposit || 0) > Number(form.price || 0)) {
    ElMessage.warning('定金不能大于套餐价格')
    return
  }
  saving.value = true
  try {
    const payload = {
      categoryId: form.categoryId,
      name: form.name.trim(),
      cover: form.cover,
      price: form.price,
      deposit: form.deposit || 0,
      outfitCount: form.outfitCount,
      retouchCount: form.retouchCount,
      negativeCount: form.negativeCount || 0,
      durationDesc: form.durationDesc.trim() || undefined,
      maxPeople: form.maxPeople,
      content: form.content.trim(),
      notice: form.notice.trim() || undefined,
      isRecommend: form.isRecommend ? 1 : 0,
      sort: form.sort || 0
    }
    if (isEdit.value) {
      await adminApi.packageUpdate(packageId.value, payload)
      ElMessage.success('套餐已保存')
    } else {
      const res = await adminApi.packageCreate(payload)
      ElMessage.success('套餐已创建，默认下架，可在列表中上架')
      router.replace(`/admin/packages/edit/${res.data}`)
    }
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    saving.value = false
  }
}

// ---------------- 样片管理 ----------------
const samples = ref([])
const uploading = ref(false)
const sampleInput = ref(null)

function pickSamples() {
  sampleInput.value && sampleInput.value.click()
}

async function onPickSamples(e) {
  const files = Array.from((e.target && e.target.files) || [])
  e.target.value = ''
  if (!files.length) return
  if (samples.value.length + files.length > MAX_SAMPLES) {
    ElMessage.warning(`每个套餐最多上传 ${MAX_SAMPLES} 张样片`)
    return
  }
  uploading.value = true
  try {
    const urls = []
    for (const file of files) {
      const res = await adminApi.upload(file, 'samples')
      urls.push(res.data.url)
    }
    await adminApi.sampleCreate(packageId.value, {
      items: urls.map((url) => ({ url, isFeatured: 0 }))
    })
    ElMessage.success(`已上传 ${urls.length} 张样片`)
    await load()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    uploading.value = false
  }
}

async function saveTitle(sample) {
  const title = (sample.title || '').trim()
  if (title === (sample._title || '')) return
  try {
    await adminApi.sampleUpdate(sample.id, {
      url: sample.url,
      title,
      isFeatured: sample.isFeatured,
      sort: sample.sort
    })
    sample.title = title
    sample._title = title
    ElMessage.success('标题已保存')
  } catch {
    sample.title = sample._title || ''
  }
}

async function toggleFeatured(sample) {
  const next = sample.isFeatured === 1 ? 0 : 1
  try {
    await adminApi.sampleFeatured(sample.id, { status: next })
    sample.isFeatured = next
    ElMessage.success(next === 1 ? '已设为精选' : '已取消精选')
  } catch {
    /* 提示由拦截器处理 */
  }
}

async function setAsCover(sample) {
  try {
    await adminApi.sampleCover(sample.id)
    form.cover = sample.url
    ElMessage.success('已设为套餐封面')
  } catch {
    /* 提示由拦截器处理 */
  }
}

async function move(index, delta) {
  const target = index + delta
  if (target < 0 || target >= samples.value.length) return
  const next = samples.value.slice()
  const [item] = next.splice(index, 1)
  next.splice(target, 0, item)
  samples.value = next
  try {
    await adminApi.sampleSort(packageId.value, { ids: next.map((s) => s.id) })
  } catch {
    await load()
  }
}

async function removeSample(sample) {
  const ok = await ElMessageBox.confirm('确认删除这张样片吗？', '删除样片', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  }).catch(() => false)
  if (!ok) return
  try {
    await adminApi.sampleDelete(sample.id)
    ElMessage.success('已删除')
    await load()
  } catch {
    /* 提示由拦截器处理 */
  }
}

onMounted(() => {
  loadCategories()
  load()
})
watch(() => route.params.id, load)
</script>

<template>
  <div v-loading="loading" class="edit-page">
    <div class="panel head-panel">
      <div class="row">
        <el-button @click="router.push('/admin/packages')">返回列表</el-button>
        <span class="head-title">{{ isEdit ? '编辑套餐' : '新增套餐' }}</span>
      </div>
      <div class="row">
        <span v-if="!isEdit" class="text-muted">新建后默认下架，需在列表中上架后客户可见</span>
        <el-button type="primary" class="accent-btn" :loading="saving" @click="save">保存</el-button>
      </div>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="panel form-panel">
      <h3 class="sec-title">基础信息</h3>
      <div class="form-grid">
        <el-form-item label="套餐类型" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="请选择类型" style="width: 100%">
            <el-option
              v-for="c in categories"
              :key="c.id"
              :label="c.status === 1 ? c.name : c.name + '（已停用）'"
              :value="c.id"
              :disabled="c.status !== 1 && c.id !== form.categoryId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="套餐名称" prop="name">
          <el-input v-model="form.name" maxlength="30" show-word-limit placeholder="同一类型下名称唯一" />
        </el-form-item>
        <el-form-item label="价格（元）" prop="price">
          <el-input-number v-model="form.price" :min="0.01" :max="99999.99" :precision="2" :step="10" style="width: 100%" />
        </el-form-item>
        <el-form-item label="定金（元）">
          <el-input-number v-model="form.deposit" :min="0" :max="99999.99" :precision="2" :step="10" style="width: 100%" />
        </el-form-item>
        <el-form-item label="排序号（越小越靠前）">
          <el-input-number v-model="form.sort" :min="0" :max="9999" :step="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="首页推荐">
          <el-switch v-model="form.isRecommend" :active-value="1" :inactive-value="0" />
          <span class="switch-tip">开启后展示在首页推荐位</span>
        </el-form-item>
        <el-form-item label="封面图" class="full">
          <ImageUploader v-model="form.cover" folder="packages" ratio="4x3" />
        </el-form-item>
      </div>

      <h3 class="sec-title">规格</h3>
      <div class="form-grid">
        <el-form-item label="服装套数（1-20）" prop="outfitCount">
          <el-input-number v-model="form.outfitCount" :min="1" :max="20" style="width: 100%" />
        </el-form-item>
        <el-form-item label="精修张数（1-200）" prop="retouchCount">
          <el-input-number v-model="form.retouchCount" :min="1" :max="200" style="width: 100%" />
        </el-form-item>
        <el-form-item label="底片数量（0-2000）">
          <el-input-number v-model="form.negativeCount" :min="0" :max="2000" style="width: 100%" />
        </el-form-item>
        <el-form-item label="适用人数（1-10）" prop="maxPeople">
          <el-input-number v-model="form.maxPeople" :min="1" :max="10" style="width: 100%" />
        </el-form-item>
        <el-form-item label="拍摄时长说明" class="full">
          <el-input v-model="form.durationDesc" maxlength="30" show-word-limit placeholder="例如：约 2 小时" />
        </el-form-item>
      </div>

      <h3 class="sec-title">内容</h3>
      <div class="form-grid">
        <el-form-item label="服务内容" prop="content" class="full">
          <el-input v-model="form.content" type="textarea" :rows="6" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item label="预约须知" class="full">
          <el-input v-model="form.notice" type="textarea" :rows="4" maxlength="500" show-word-limit />
        </el-form-item>
      </div>
    </el-form>

    <div v-if="isEdit" class="panel sample-panel">
      <div class="row-between sample-head">
        <div>
          <h3 class="sec-title no-gap">样片管理</h3>
          <p class="text-muted sample-sub">已上传 {{ samples.length }} / {{ MAX_SAMPLES }} 张，顺序即客户看到的顺序</p>
        </div>
        <el-button :loading="uploading" @click="pickSamples">
          <el-icon><Upload /></el-icon>
          <span>批量上传</span>
        </el-button>
      </div>
      <input ref="sampleInput" type="file" accept="image/jpeg,image/png,image/webp" multiple hidden @change="onPickSamples" />

      <div v-if="!samples.length" class="empty-box">还没有样片，点击右上角批量上传</div>
      <div v-else class="sample-grid">
        <div v-for="(s, i) in samples" :key="s.id" class="sample-card">
          <div class="photo-box ratio-3x2 sample-photo">
            <img :src="s.url" alt="" />
            <span v-if="form.cover === s.url" class="sample-flag">当前封面</span>
            <span v-if="s.isFeatured === 1" class="sample-star">精选</span>
          </div>
          <el-input v-model="s.title" size="small" maxlength="30" placeholder="样片标题（选填）" @change="saveTitle(s)" />
          <div class="row-between sample-ops">
            <el-switch :model-value="s.isFeatured === 1" @change="toggleFeatured(s)" />
            <span class="sample-op-label">精选</span>
            <div class="sample-btns">
              <el-button link size="small" :disabled="i === 0" @click="move(i, -1)">上移</el-button>
              <el-button link size="small" :disabled="i === samples.length - 1" @click="move(i, 1)">下移</el-button>
              <el-button link size="small" @click="setAsCover(s)">设封面</el-button>
              <el-button link type="danger" size="small" @click="removeSample(s)">删除</el-button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.edit-page {
  display: flex;
  flex-direction: column;
  gap: var(--gap-md);
}

.head-panel {
  padding: 12px 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--gap-md);
}

.head-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--ink-900);
}

.form-panel,
.sample-panel {
  padding: var(--gap-lg);
}

.sec-title {
  margin: 0 0 12px;
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-900);
}

.sec-title:not(:first-child) {
  margin-top: 20px;
  padding-top: 18px;
  border-top: 1px solid var(--card-border);
}

.sec-title.no-gap {
  margin: 0;
}

.switch-tip {
  margin-left: 10px;
  font-size: 12px;
  color: var(--ink-400);
}

.sample-head {
  margin-bottom: var(--gap-md);
}

.sample-sub {
  margin: 4px 0 0;
  font-size: 12px;
}

.sample-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: var(--gap-md);
}

.sample-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 10px;
  border: 1px solid var(--card-border);
  border-radius: var(--radius-md);
  background: rgba(255, 255, 255, 0.6);
}

.sample-photo {
  border-radius: var(--radius-sm);
}

.sample-flag,
.sample-star {
  position: absolute;
  top: 8px;
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 11px;
  color: #fff;
}

.sample-flag {
  left: 8px;
  background: var(--accent);
}

.sample-star {
  right: 8px;
  background: rgba(31, 31, 31, 0.72);
}

.sample-ops {
  gap: 6px;
}

.sample-op-label {
  font-size: 12px;
  color: var(--ink-500);
  margin-right: auto;
}

.sample-btns {
  display: flex;
  align-items: center;
  gap: 2px;
}

.accent-btn {
  background: var(--accent);
  border-color: var(--accent);
}

.accent-btn:hover,
.accent-btn:focus {
  background: var(--accent-hover);
  border-color: var(--accent-hover);
}
</style>
