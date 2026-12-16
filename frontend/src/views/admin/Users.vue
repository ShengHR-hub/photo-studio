<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import { timeText } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({ keyword: '', status: null, page: 1, size: 10 })

const pwdDialog = ref(false)
const pwdTarget = ref(null)
const tempPassword = ref('')

async function load() {
  loading.value = true
  try {
    const res = await adminApi.userPage({
      keyword: query.keyword.trim() || undefined,
      status: query.status === null || query.status === undefined ? undefined : query.status,
      page: query.page,
      size: query.size
    })
    list.value = (res.data && res.data.records) || []
    total.value = (res.data && res.data.total) || 0
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function reset() {
  query.keyword = ''
  query.status = null
  query.page = 1
  load()
}

async function toggleStatus(row) {
  const next = row.status === 1 ? 0 : 1
  const tip = next === 0 ? `禁用后「${row.nickname || row.username}」将无法登录，确认继续吗？` : `确认恢复「${row.nickname || row.username}」的登录权限吗？`
  const ok = await ElMessageBox.confirm(tip, next === 0 ? '禁用账号' : '启用账号', {
    type: 'warning',
    confirmButtonText: '确认',
    cancelButtonText: '取消'
  }).catch(() => false)
  if (!ok) return
  try {
    await adminApi.userStatus(row.id, { status: next })
    ElMessage.success(next === 1 ? '已启用' : '已禁用')
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    load()
  }
}

async function resetPassword(row) {
  const ok = await ElMessageBox.confirm(
    `重置后「${row.nickname || row.username}」的当前登录状态会立即失效，需要用临时密码重新登录。`,
    '重置密码',
    { type: 'warning', confirmButtonText: '确认重置', cancelButtonText: '取消' }
  ).catch(() => false)
  if (!ok) return
  try {
    const res = await adminApi.userResetPassword(row.id)
    pwdTarget.value = row
    tempPassword.value = (res.data && res.data.tempPassword) || ''
    pwdDialog.value = true
  } catch {
    /* 提示由拦截器处理 */
  }
}

async function copyPassword() {
  try {
    await navigator.clipboard.writeText(tempPassword.value)
    ElMessage.success('已复制到剪贴板')
  } catch {
    ElMessage.warning('复制失败，请手动选中复制')
  }
}

onMounted(load)
</script>

<template>
  <div class="user-page">
    <div class="panel filter-panel">
      <el-input v-model="query.keyword" placeholder="用户名 / 昵称" clearable class="f-item" @keyup.enter="search" />
      <el-select v-model="query.status" placeholder="全部状态" clearable class="f-item" @change="search">
        <el-option label="启用" :value="1" />
        <el-option label="禁用" :value="0" />
      </el-select>
      <div class="f-actions">
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </div>

    <div v-loading="loading" class="panel list-panel">
      <div v-if="!list.length && !loading" class="empty-box">没有符合条件的客户账号</div>
      <div v-else class="table-wrap">
        <el-table :data="list" size="small">
          <el-table-column label="用户名" prop="username" width="140" />
          <el-table-column label="昵称" prop="nickname" min-width="140" show-overflow-tooltip />
          <el-table-column label="手机号" prop="phone" width="130" />
          <el-table-column label="状态" width="120">
            <template #default="{ row }">
              <el-switch :model-value="row.status === 1" @change="toggleStatus(row)" />
              <span class="status-text">{{ row.status === 1 ? '启用' : '禁用' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="最近登录" width="150" align="center">
            <template #default="{ row }">{{ timeText(row.lastLoginTime) }}</template>
          </el-table-column>
          <el-table-column label="注册时间" width="150" align="center">
            <template #default="{ row }">{{ timeText(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="110" align="right" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="resetPassword(row)">重置密码</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <el-pagination
        v-if="total > query.size"
        v-model:current-page="query.page"
        :page-size="query.size"
        :total="total"
        layout="total, prev, pager, next"
        background
        @current-change="load"
      />
    </div>

    <el-dialog v-model="pwdDialog" title="临时密码" width="440px">
      <p class="dialog-tip">
        请把下面的临时密码告诉「{{ pwdTarget && (pwdTarget.nickname || pwdTarget.username) }}」，并提醒其登录后尽快修改密码。该密码只显示这一次。
      </p>
      <div class="pwd-box">
        <span class="pwd-text">{{ tempPassword }}</span>
        <el-button size="small" @click="copyPassword">复制</el-button>
      </div>
      <template #footer>
        <el-button type="primary" class="accent-btn" @click="pwdDialog = false">我已记录</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.user-page {
  display: flex;
  flex-direction: column;
  gap: var(--gap-md);
}

.filter-panel {
  padding: 14px 18px;
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.f-item {
  width: 180px;
}

.f-actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.list-panel {
  padding: var(--gap-md);
}

.status-text {
  margin-left: 8px;
  font-size: 12px;
  color: var(--ink-500);
}

.dialog-tip {
  margin: 0 0 12px;
  font-size: 13px;
  color: var(--ink-600);
  line-height: 1.6;
}

.pwd-box {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 14px;
  border: 1px dashed var(--card-border-strong);
  border-radius: var(--radius-md);
  background: rgba(31, 31, 31, 0.03);
}

.pwd-text {
  font-family: var(--font-mono, monospace);
  font-size: 18px;
  letter-spacing: 0.08em;
  color: var(--ink-900);
  user-select: all;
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
