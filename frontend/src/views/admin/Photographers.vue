<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import ImageUploader from '@/components/ImageUploader.vue'
import StatusTag from '@/components/StatusTag.vue'
import { dateText, periodLabel } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const categories = ref([])

const dialogVisible = ref(false)
const editing = ref(null)
const saving = ref(false)
const formRef = ref(null)

const form = reactive({
  name: '',
  avatar: '',
  title: '',
  specialtyIds: [],
  years: 0,
  intro: '',
  sort: 0
})

const rules = {
  name: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名需为 2-20 个字符', trigger: 'blur' }
  ],
  avatar: [{ required: true, message: '请上传头像', trigger: 'change' }]
}

const impactVisible = ref(false)
const impactOrders = ref([])
const impactTarget = ref(null)

async function load() {
  loading.value = true
  try {
    const res = await adminApi.photographerList()
    list.value = res.data || []
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  try {
    const res = await adminApi.categoryList()
    categories.value = res.data || []
  } catch {
    categories.value = []
  }
}

function openCreate() {
  editing.value = null
  form.name = ''
  form.avatar = ''
  form.title = ''
  form.specialtyIds = []
  form.years = 0
  form.intro = ''
  form.sort = 0
  dialogVisible.value = true
}

function openEdit(row) {
  editing.value = row
  form.name = row.name || ''
  form.avatar = row.avatar || ''
  form.title = row.title || ''
  form.specialtyIds = String(row.specialty || '')
    .split(',')
    .map((s) => Number(s.trim()))
    .filter((n) => !Number.isNaN(n))
  form.years = row.years || 0
  form.intro = row.intro || ''
  form.sort = row.sort || 0
  dialogVisible.value = true
}

async function save() {
  const ok = await formRef.value.validate().catch(() => false)
  if (!ok) return
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      avatar: form.avatar,
      title: form.title.trim() || undefined,
      specialty: form.specialtyIds.join(',') || undefined,
      years: form.years || 0,
      intro: form.intro.trim() || undefined,
      sort: form.sort || 0
    }
    if (editing.value) {
      await adminApi.photographerUpdate(editing.value.id, payload)
      ElMessage.success('摄影师信息已更新')
    } else {
      await adminApi.photographerCreate(payload)
      ElMessage.success('摄影师已创建')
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
  if (next === 1) {
    await adminApi.photographerStatus(row.id, { status: 1 }).catch(() => {})
    ElMessage.success('已启用')
    load()
    return
  }
  const orders = await adminApi.photographerDisableImpact(row.id).then((r) => r.data || []).catch(() => null)
  if (orders === null) return
  if (orders.length) {
    impactTarget.value = row
    impactOrders.value = orders
    impactVisible.value = true
    return
  }
  await confirmDisable(row)
}

async function confirmDisable(row) {
  const ok = await ElMessageBox.confirm(
    `停用「${row.name}」后，其未来的可预约档期会自动关闭，确认继续吗？`,
    '停用摄影师',
    { type: 'warning', confirmButtonText: '确认停用', cancelButtonText: '取消' }
  ).catch(() => false)
  if (!ok) return
  try {
    await adminApi.photographerStatus(row.id, { status: 0 })
    ElMessage.success('已停用')
    impactVisible.value = false
    load()
  } catch {
    load()
  }
}

async function remove(row) {
  const ok = await ElMessageBox.confirm(`确认删除摄影师「${row.name}」吗？`, '删除摄影师', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  }).catch(() => false)
  if (!ok) return
  try {
    await adminApi.photographerDelete(row.id)
    ElMessage.success('已删除')
    load()
  } catch {
    /* 已有档期时后端会拒绝，提示由拦截器处理 */
  }
}

onMounted(() => {
  loadCategories()
  load()
})
</script>

<template>
  <div class="ph-page">
    <div class="panel toolbar">
      <span class="text-muted">共 {{ list.length }} 位摄影师</span>
      <el-button type="primary" class="accent-btn" @click="openCreate">新增摄影师</el-button>
    </div>

    <div v-loading="loading" class="panel list-panel">
      <div v-if="!list.length && !loading" class="empty-box">还没有摄影师</div>
      <div v-else class="table-wrap">
        <el-table :data="list" size="small">
          <el-table-column label="头像" width="76">
            <template #default="{ row }">
              <div class="photo-box ratio-1x1 avatar-box">
                <img v-if="row.avatar" :src="row.avatar" alt="" />
              </div>
            </template>
          </el-table-column>
          <el-table-column label="姓名" prop="name" width="120" />
          <el-table-column label="头衔" prop="title" width="140" show-overflow-tooltip />
          <el-table-column label="擅长类型" min-width="160" show-overflow-tooltip>
            <template #default="{ row }">{{ row.specialtyNames || '-' }}</template>
          </el-table-column>
          <el-table-column label="从业年限" width="90" align="center">
            <template #default="{ row }">{{ row.years || 0 }} 年</template>
          </el-table-column>
          <el-table-column label="简介" prop="intro" min-width="200" show-overflow-tooltip />
          <el-table-column label="排序" prop="sort" width="70" align="center" />
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <el-switch :model-value="row.status === 1" @change="toggleStatus(row)" />
              <span class="status-text">{{ row.status === 1 ? '启用' : '停用' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120" align="right" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑摄影师' : '新增摄影师'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="form-grid">
          <el-form-item label="姓名" prop="name">
            <el-input v-model="form.name" maxlength="20" show-word-limit />
          </el-form-item>
          <el-form-item label="头衔">
            <el-input v-model="form.title" maxlength="20" show-word-limit placeholder="例如：首席摄影师" />
          </el-form-item>
          <el-form-item label="擅长类型" class="full">
            <el-select v-model="form.specialtyIds" multiple placeholder="可多选" style="width: 100%">
              <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="从业年限">
            <el-input-number v-model="form.years" :min="0" :max="50" style="width: 100%" />
          </el-form-item>
          <el-form-item label="排序号（越小越靠前）">
            <el-input-number v-model="form.sort" :min="0" :max="9999" style="width: 100%" />
          </el-form-item>
          <el-form-item label="头像" prop="avatar" class="full">
            <ImageUploader v-model="form.avatar" folder="photographers" ratio="1x1" tip="建议使用正方形头像" />
          </el-form-item>
          <el-form-item label="简介" class="full">
            <el-input v-model="form.intro" type="textarea" :rows="4" maxlength="500" show-word-limit />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" class="accent-btn" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="impactVisible" title="停用影响" width="640px">
      <p class="impact-tip">
        「{{ impactTarget && impactTarget.name }}」仍有 {{ impactOrders.length }} 笔未完成的预约占用未来档期。停用后这些档期不会自动释放，请先改期或取消订单。
      </p>
      <div class="table-wrap">
        <el-table :data="impactOrders" size="small">
          <el-table-column label="订单号" prop="orderNo" width="170" />
          <el-table-column label="客户" prop="contactName" width="100" />
          <el-table-column label="套餐" prop="pkgName" min-width="140" show-overflow-tooltip />
          <el-table-column label="拍摄时间" width="150">
            <template #default="{ row }">{{ dateText(row.shootDate) }} {{ periodLabel(row.period) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }"><StatusTag :status="row.status" :label="row.statusLabel" /></template>
          </el-table-column>
        </el-table>
      </div>
      <template #footer>
        <el-button @click="impactVisible = false">再想想</el-button>
        <el-button type="danger" @click="confirmDisable(impactTarget)">仍然停用</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.ph-page {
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

.avatar-box {
  width: 44px;
  border-radius: var(--radius-sm);
}

.status-text {
  margin-left: 8px;
  font-size: 12px;
  color: var(--ink-500);
}

.impact-tip {
  margin: 0 0 12px;
  font-size: 13px;
  color: var(--ink-700);
  line-height: 1.6;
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
