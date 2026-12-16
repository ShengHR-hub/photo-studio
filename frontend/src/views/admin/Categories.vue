<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import ImageUploader from '@/components/ImageUploader.vue'

const loading = ref(false)
const list = ref([])
const dialogVisible = ref(false)
const editing = ref(null)
const saving = ref(false)

const form = reactive({ name: '', icon: '', sort: 0, status: 1 })

async function load() {
  loading.value = true
  try {
    const res = await adminApi.categoryList()
    list.value = res.data || []
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editing.value = null
  form.name = ''
  form.icon = ''
  form.sort = list.value.length + 1
  form.status = 1
  dialogVisible.value = true
}

function openEdit(row) {
  editing.value = row
  form.name = row.name
  form.icon = row.icon || ''
  form.sort = row.sort || 0
  form.status = row.status === null || row.status === undefined ? 1 : row.status
  dialogVisible.value = true
}

async function save() {
  if (form.name.trim().length < 2 || form.name.trim().length > 20) {
    ElMessage.warning('类型名称需为 2-20 个字符')
    return
  }
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      icon: form.icon || undefined,
      sort: form.sort,
      status: form.status
    }
    if (editing.value) {
      await adminApi.categoryUpdate(editing.value.id, payload)
      ElMessage.success('类型已更新')
    } else {
      await adminApi.categoryCreate(payload)
      ElMessage.success('类型已创建')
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
    await adminApi.categoryStatus(row.id, { status: next })
    ElMessage.success(next === 1 ? '已启用' : '已停用')
    load()
  } catch {
    load()
  }
}

async function remove(row) {
  const ok = await ElMessageBox.confirm(`确认删除类型「${row.name}」吗？`, '删除类型', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  }).catch(() => false)
  if (!ok) return
  try {
    await adminApi.categoryDelete(row.id)
    ElMessage.success('已删除')
    load()
  } catch {
    /* 提示由拦截器处理 */
  }
}

onMounted(load)
</script>

<template>
  <div class="cat-page">
    <div class="toolbar panel">
      <span class="text-muted">共 {{ list.length }} 个类型</span>
      <el-button type="primary" class="accent-btn" @click="openCreate">新增类型</el-button>
    </div>

    <div v-loading="loading" class="panel list-panel">
      <div v-if="!list.length && !loading" class="empty-box">暂无类型</div>
      <div v-else class="table-wrap">
        <el-table :data="list" size="small">
          <el-table-column label="图标" width="80">
            <template #default="{ row }">
              <div class="photo-box ratio-1x1 icon-box">
                <img v-if="row.icon" :src="row.icon" alt="" />
              </div>
            </template>
          </el-table-column>
          <el-table-column label="名称" prop="name" min-width="140" />
          <el-table-column label="套餐数" prop="packageCount" width="100" align="center" />
          <el-table-column label="排序" prop="sort" width="90" align="center" />
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <el-switch
                :model-value="row.status === 1"
                @change="toggleStatus(row)"
              />
              <span class="status-text">{{ row.status === 1 ? '启用' : '停用' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="140" align="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑类型' : '新增类型'" width="460px">
      <el-form :model="form" label-position="top">
        <el-form-item label="类型名称">
          <el-input v-model="form.name" maxlength="20" show-word-limit placeholder="2-20 个字符" />
        </el-form-item>
        <el-form-item label="图标（选填）">
          <ImageUploader v-model="form.icon" folder="categories" ratio="1x1" tip="建议使用正方形图标" />
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="排序号">
            <el-input-number v-model="form.sort" :min="0" :max="999" />
          </el-form-item>
          <el-form-item label="状态">
            <el-radio-group v-model="form.status">
              <el-radio :value="1">启用</el-radio>
              <el-radio :value="0">停用</el-radio>
            </el-radio-group>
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
.cat-page {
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

.icon-box {
  width: 44px;
  height: 44px;
  border-radius: var(--radius-sm);
}

.status-text {
  margin-left: 8px;
  font-size: 12px;
  color: var(--ink-500);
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
