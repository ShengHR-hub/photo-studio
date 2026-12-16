<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import { REJECT_REASONS, dateText, periodLabel, periodTime, timeText, yuan } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const selection = ref([])
const query = reactive({ page: 1, size: 10 })
const batchLoading = ref(false)

const rejectVisible = ref(false)
const rejectTarget = ref(null)
const rejectReason = ref('')
const rejectLoading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await adminApi.orderPending({ page: query.page, size: query.size })
    list.value = (res.data && res.data.records) || []
    total.value = (res.data && res.data.total) || 0
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loading.value = false
  }
}

async function approve(order) {
  try {
    await adminApi.approve(order.id, {})
    ElMessage.success(`订单 ${order.orderNo} 已通过审核`)
    load()
  } catch {
    /* 提示由拦截器处理 */
  }
}

function openReject(order) {
  rejectTarget.value = order
  rejectReason.value = ''
  rejectVisible.value = true
}

async function confirmReject() {
  const reason = rejectReason.value.trim()
  if (reason.length < 5) {
    ElMessage.warning('驳回原因需为 5-200 字')
    return
  }
  rejectLoading.value = true
  try {
    await adminApi.reject(rejectTarget.value.id, { reason })
    ElMessage.success('已驳回，档期已释放')
    rejectVisible.value = false
    load()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    rejectLoading.value = false
  }
}

function onSelectionChange(rows) {
  selection.value = rows
}

async function batchApprove() {
  if (!selection.value.length) {
    ElMessage.warning('请先选择要审核的预约')
    return
  }
  const ok = await ElMessageBox.confirm(`确认通过选中的 ${selection.value.length} 个预约吗？`, '批量审核', {
    type: 'warning',
    confirmButtonText: '全部通过',
    cancelButtonText: '取消'
  }).catch(() => false)
  if (!ok) return
  batchLoading.value = true
  try {
    const res = await adminApi.batchApprove({ orderIds: selection.value.map((r) => r.id) })
    const okCount = Array.isArray(res.data) ? res.data.length : selection.value.length
    ElMessage.success(`已通过 ${okCount} 个预约`)
    load()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    batchLoading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="audit-page">
    <div class="toolbar panel">
      <div class="text-muted">共 {{ total }} 个待审核预约</div>
      <el-button
        type="primary"
        class="accent-btn"
        :disabled="!selection.length"
        :loading="batchLoading"
        @click="batchApprove"
      >
        批量通过（{{ selection.length }}）
      </el-button>
    </div>

    <div v-loading="loading" class="panel list-panel">
      <div v-if="!list.length && !loading" class="empty-box">没有待审核的预约</div>
      <div v-else class="table-wrap">
        <el-table :data="list" size="small" @selection-change="onSelectionChange">
          <el-table-column type="selection" width="46" />
          <el-table-column label="订单号" min-width="190">
            <template #default="{ row }">
              <div class="cell-nowrap">{{ row.orderNo }}</div>
              <div class="text-muted cell-sub">{{ timeText(row.createTime) }} 提交</div>
            </template>
          </el-table-column>
          <el-table-column label="客户" min-width="130">
            <template #default="{ row }">
              <div>{{ row.contactName }}</div>
              <div class="text-muted cell-sub">{{ row.contactPhone }}</div>
            </template>
          </el-table-column>
          <el-table-column label="套餐" prop="pkgName" min-width="140" show-overflow-tooltip />
          <el-table-column label="拍摄时间" min-width="120">
            <template #default="{ row }">
              <div>{{ dateText(row.shootDate) }} {{ periodLabel(row.period) }}</div>
              <div class="text-muted cell-sub">{{ periodTime(row.period) }}</div>
            </template>
          </el-table-column>
          <el-table-column label="摄影师" prop="photographerName" width="90" />
          <el-table-column label="人数" prop="peopleCount" width="60" align="center" />
          <el-table-column label="金额" width="90" align="right">
            <template #default="{ row }">{{ yuan(row.pkgPrice) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="170" align="right" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="approve(row)">通过</el-button>
              <el-button link type="danger" size="small" @click="openReject(row)">驳回</el-button>
              <router-link :to="`/admin/orders/${row.id}`">
                <el-button link type="primary" size="small">详情</el-button>
              </router-link>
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

    <el-dialog v-model="rejectVisible" title="驳回预约" width="460px">
      <p class="text-muted dialog-tip">驳回后档期会立即释放，客户会收到站内消息通知。</p>
      <div class="reason-chips">
        <button
          v-for="r in REJECT_REASONS"
          :key="r"
          class="chip"
          :class="{ active: rejectReason === r }"
          @click="rejectReason = r"
        >
          {{ r }}
        </button>
      </div>
      <el-input
        v-model="rejectReason"
        class="reason-input"
        type="textarea"
        :rows="3"
        maxlength="200"
        show-word-limit
        placeholder="驳回原因（5-200 字）"
      />
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="rejectLoading" @click="confirmReject">确认驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.audit-page {
  display: flex;
  flex-direction: column;
  gap: var(--gap-md);
}

.toolbar {
  padding: 14px 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.list-panel {
  padding: var(--gap-md);
}

.cell-nowrap {
  white-space: nowrap;
}

.cell-sub {
  font-size: 12px;
}

.dialog-tip {
  margin: 0 0 12px;
  font-size: 13px;
}

.reason-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.chip {
  border: 1px solid var(--card-border-strong);
  background: var(--white);
  border-radius: 999px;
  padding: 4px 12px;
  font-size: 12.5px;
  color: var(--ink-600);
  cursor: pointer;
  font-family: inherit;
}

.chip.active {
  border-color: var(--accent);
  color: var(--accent);
  background: var(--accent-soft);
}

.reason-input {
  margin-top: 12px;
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
