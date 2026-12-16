<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import ImageUploader from '@/components/ImageUploader.vue'

const LINK_TYPES = [
  { value: 'PACKAGE', label: '套餐详情' },
  { value: 'URL', label: '外部链接' },
  { value: 'NONE', label: '不跳转' }
]

const loading = ref(false)
const list = ref([])
const packages = ref([])

const dialogVisible = ref(false)
const editing = ref(null)
const saving = ref(false)
const formRef = ref(null)

const form = reactive({
  title: '',
  image: '',
  linkType: 'NONE',
  linkValue: '',
  sort: 0,
  status: 1
})

const rules = {
  image: [{ required: true, message: '请上传轮播图', trigger: 'change' }],
  linkType: [{ required: true, message: '请选择跳转类型', trigger: 'change' }],
  linkValue: [
    {
      validator: (rule, value, callback) => {
        if (form.linkType === 'PACKAGE' && !value) return callback(new Error('请选择套餐'))
        if (form.linkType === 'URL' && !/^https?:\/\//.test(value || '')) {
          return callback(new Error('链接需以 http:// 或 https:// 开头'))
        }
        callback()
      },
      trigger: 'change'
    }
  ]
}

const linkTypeLabel = (v) => (LINK_TYPES.find((t) => t.value === v) || {}).label || v || '-'

const packageName = computed(() => {
  const map = {}
  for (const p of packages.value) map[String(p.id)] = p.name
  return map
})

async function load() {
  loading.value = true
  try {
    const res = await adminApi.bannerList()
    list.value = res.data || []
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loading.value = false
  }
}

async function loadPackages() {
  try {
    const res = await adminApi.packagePage({ status: 1, page: 1, size: 200 })
    packages.value = (res.data && res.data.records) || []
  } catch {
    packages.value = []
  }
}

function openCreate() {
  editing.value = null
  form.title = ''
  form.image = ''
  form.linkType = 'NONE'
  form.linkValue = ''
  form.sort = 0
  form.status = 1
  dialogVisible.value = true
}

function openEdit(row) {
  editing.value = row
  form.title = row.title || ''
  form.image = row.image || ''
  form.linkType = row.linkType || 'NONE'
  form.linkValue = row.linkType === 'PACKAGE' ? Number(row.linkValue) : row.linkValue || ''
  form.sort = row.sort || 0
  form.status = row.status === 0 ? 0 : 1
  dialogVisible.value = true
}

function payloadOf() {
  return {
    title: form.title.trim() || undefined,
    image: form.image,
    linkType: form.linkType,
    linkValue: form.linkType === 'NONE' ? undefined : String(form.linkValue || '').trim() || undefined,
    sort: form.sort || 0,
    status: form.status ? 1 : 0
  }
}

async function save() {
  const ok = await formRef.value.validate().catch(() => false)
  if (!ok) return
  saving.value = true
  try {
    if (editing.value) {
      await adminApi.bannerUpdate(editing.value.id, payloadOf())
      ElMessage.success('轮播图已更新')
    } else {
      await adminApi.bannerCreate(payloadOf())
      ElMessage.success('轮播图已创建')
    }
    dialogVisible.value = false
    load()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row) {
  const next = row.status === 1 ? 0 : 1
  try {
    await adminApi.bannerUpdate(row.id, {
      title: row.title || undefined,
      image: row.image,
      linkType: row.linkType,
      linkValue: row.linkValue || undefined,
      sort: row.sort || 0,
      status: next
    })
    ElMessage.success(next === 1 ? '已启用' : '已停用')
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    load()
  }
}

async function remove(row) {
  const ok = await ElMessageBox.confirm('确认删除这张轮播图吗？', '删除轮播图', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  }).catch(() => false)
  if (!ok) return
  try {
    await adminApi.bannerDelete(row.id)
    ElMessage.success('已删除')
    load()
  } catch {
    /* 提示由拦截器处理 */
  }
}

onMounted(() => {
  loadPackages()
  load()
})
</script>

<template>
  <div class="banner-page">
    <div class="panel toolbar">
      <span class="text-muted">共 {{ list.length }} 张轮播图，展示在首页顶部</span>
      <el-button type="primary" class="accent-btn" @click="openCreate">新增轮播图</el-button>
    </div>

    <div v-loading="loading" class="panel list-panel">
      <div v-if="!list.length && !loading" class="empty-box">还没有轮播图</div>
      <div v-else class="banner-grid">
        <div v-for="row in list" :key="row.id" class="banner-card">
          <div class="photo-box ratio-16x9 banner-photo">
            <img :src="row.image" alt="" />
            <span class="banner-sort">排序 {{ row.sort }}</span>
          </div>
          <div class="banner-body">
            <div class="banner-title">{{ row.title || '（无标题）' }}</div>
            <div class="banner-link">
              {{ linkTypeLabel(row.linkType) }}
              <template v-if="row.linkType === 'PACKAGE'">· {{ packageName[String(row.linkValue)] || '套餐 #' + row.linkValue }}</template>
              <template v-else-if="row.linkType === 'URL'">· {{ row.linkValue }}</template>
            </div>
            <div class="row-between">
              <div class="row">
                <el-switch :model-value="row.status === 1" @change="toggleStatus(row)" />
                <span class="status-text">{{ row.status === 1 ? '启用' : '停用' }}</span>
              </div>
              <div>
                <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
                <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑轮播图' : '新增轮播图'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="form-grid">
          <el-form-item label="标题" class="full">
            <el-input v-model="form.title" maxlength="50" show-word-limit placeholder="选填，用于后台识别" />
          </el-form-item>
          <el-form-item label="图片" prop="image" class="full">
            <ImageUploader v-model="form.image" folder="banners" ratio="16x9" tip="建议使用 16:9 横图" />
          </el-form-item>
          <el-form-item label="跳转类型" prop="linkType">
            <el-select v-model="form.linkType" style="width: 100%" @change="form.linkValue = ''">
              <el-option v-for="t in LINK_TYPES" :key="t.value" :label="t.label" :value="t.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="排序号（越小越靠前）">
            <el-input-number v-model="form.sort" :min="0" :max="9999" style="width: 100%" />
          </el-form-item>
          <el-form-item v-if="form.linkType === 'PACKAGE'" label="跳转套餐" prop="linkValue" class="full">
            <el-select v-model="form.linkValue" placeholder="请选择套餐" style="width: 100%">
              <el-option v-for="p in packages" :key="p.id" :label="p.name" :value="p.id" />
            </el-select>
          </el-form-item>
          <el-form-item v-else-if="form.linkType === 'URL'" label="跳转链接" prop="linkValue" class="full">
            <el-input v-model="form.linkValue" placeholder="https://" />
          </el-form-item>
          <el-form-item label="状态" class="full">
            <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
            <span class="switch-tip">停用后不在首页展示</span>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" class="accent-btn" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.banner-page {
  display: flex;
  flex-direction: column;
  gap: var(--gap-md);
}

.toolbar {
  padding: 14px 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.list-panel {
  padding: var(--gap-md);
}

.banner-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: var(--gap-md);
}

.banner-card {
  border: 1px solid var(--card-border);
  border-radius: var(--radius-md);
  overflow: hidden;
  background: rgba(255, 255, 255, 0.6);
}

.banner-photo {
  border-radius: 0;
}

.banner-sort {
  position: absolute;
  top: 8px;
  left: 8px;
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 11px;
  color: #fff;
  background: rgba(31, 31, 31, 0.72);
}

.banner-body {
  padding: 10px 12px 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.banner-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-900);
}

.banner-link {
  font-size: 12px;
  color: var(--ink-500);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.status-text {
  margin-left: 8px;
  font-size: 12px;
  color: var(--ink-500);
}

.switch-tip {
  margin-left: 10px;
  font-size: 12px;
  color: var(--ink-400);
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
