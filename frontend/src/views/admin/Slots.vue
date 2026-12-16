<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import { CLOSE_REASONS, dateText, downloadBlob, periodLabel, shortTime, slotStateLabel, weekdayOf } from '@/utils/format'

const router = useRouter()

const view = ref('week')
const loadingWeek = ref(false)
const loadingList = ref(false)
const week = ref({ from: '', to: '', photographers: [], slots: [], availableCount: 0, pendingCount: 0, confirmedCount: 0, closedCount: 0 })
const list = ref([])
const total = ref(0)
const photographers = ref([])

const filter = reactive({
  from: todayStr(),
  to: addDays(todayStr(), 6),
  photographerId: null,
  status: null,
  page: 1,
  size: 10
})

// ---------- 弹窗状态 ----------
const detailVisible = ref(false)
const current = ref(null)
const closeVisible = ref(false)
const closeRemark = ref('')
const actionLoading = ref(false)

const createVisible = ref(false)
const createForm = reactive({ shootDate: '', period: 'AM', startTime: '09:00', endTime: '12:00', photographerId: null, remark: '' })
const createLoading = ref(false)

const batchVisible = ref(false)
const batchForm = reactive({
  startDate: addDays(todayStr(), 1),
  endDate: addDays(todayStr(), 7),
  periods: ['AM', 'PM'],
  photographerIds: [],
  excludeWeekdays: []
})
const batchLoading = ref(false)

const weekdayOptions = [
  { value: 1, label: '周一' },
  { value: 2, label: '周二' },
  { value: 3, label: '周三' },
  { value: 4, label: '周四' },
  { value: 5, label: '周五' },
  { value: 6, label: '周六' },
  { value: 7, label: '周日' }
]

function todayStr() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

function addDays(dateStr, n) {
  const d = new Date(dateStr + 'T00:00:00')
  d.setDate(d.getDate() + n)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const weekDates = computed(() => {
  if (!week.value.from) return []
  const arr = []
  for (let i = 0; i < 7; i++) arr.push(addDays(week.value.from, i))
  return arr
})

const slotMap = computed(() => {
  const map = new Map()
  for (const s of week.value.slots || []) {
    map.set(`${s.photographerId}|${s.shootDate}|${s.period}`, s)
  }
  return map
})

function slotOf(photographerId, date, period) {
  return slotMap.value.get(`${photographerId}|${date}|${period}`) || null
}


async function loadPhotographers() {
  try {
    const res = await adminApi.photographerList()
    photographers.value = res.data || []
  } catch {
    photographers.value = []
  }
}

async function loadWeek() {
  loadingWeek.value = true
  try {
    const res = await adminApi.slotWeek({
      from: filter.from,
      to: filter.to,
      photographerId: filter.photographerId || undefined
    })
    week.value = Object.assign(week.value, res.data || {})
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loadingWeek.value = false
  }
}

async function loadList() {
  loadingList.value = true
  try {
    const res = await adminApi.slotPage({
      from: filter.from,
      to: filter.to,
      photographerId: filter.photographerId || undefined,
      status: filter.status === null ? undefined : filter.status,
      page: filter.page,
      size: filter.size
    })
    list.value = (res.data && res.data.records) || []
    total.value = (res.data && res.data.total) || 0
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loadingList.value = false
  }
}

function refresh() {
  if (view.value === 'week') loadWeek()
  else loadList()
}

function shiftWeek(delta) {
  filter.from = addDays(filter.from, delta * 7)
  filter.to = addDays(filter.from, 6)
  refresh()
}

function goToday() {
  filter.from = todayStr()
  filter.to = addDays(filter.from, 6)
  refresh()
}

function openDetail(slot) {
  current.value = slot
  detailVisible.value = true
}

function openCreate(photographerId, date, period) {
  createForm.shootDate = date || filter.from
  createForm.period = period || 'AM'
  createForm.photographerId = photographerId || filter.photographerId || null
  createForm.startTime = period === 'PM' ? '14:00' : '09:00'
  createForm.endTime = period === 'PM' ? '17:30' : '12:00'
  createForm.remark = ''
  createVisible.value = true
}

async function submitCreate() {
  if (!createForm.photographerId) {
    ElMessage.warning('请选择摄影师')
    return
  }
  createLoading.value = true
  try {
    await adminApi.slotCreate({ ...createForm })
    ElMessage.success('档期已创建')
    createVisible.value = false
    refresh()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    createLoading.value = false
  }
}

async function submitBatch() {
  if (!batchForm.photographerIds.length) {
    ElMessage.warning('请至少选择一位摄影师')
    return
  }
  if (!batchForm.periods.length) {
    ElMessage.warning('请至少选择一个时段')
    return
  }
  batchLoading.value = true
  try {
    const res = await adminApi.slotBatch({
      startDate: batchForm.startDate,
      endDate: batchForm.endDate,
      periods: batchForm.periods,
      photographerIds: batchForm.photographerIds,
      excludeWeekdays: batchForm.excludeWeekdays
    })
    ElMessage.success(`生成 ${res.data.created} 条，跳过 ${res.data.skipped} 条已存在档期`)
    batchVisible.value = false
    refresh()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    batchLoading.value = false
  }
}

async function reopenSlot() {
  actionLoading.value = true
  try {
    await adminApi.slotStatus(current.value.id, { status: 0 })
    ElMessage.success('档期已重新开放')
    detailVisible.value = false
    refresh()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    actionLoading.value = false
  }
}

async function closeSlot() {
  if (!closeRemark.value.trim()) {
    ElMessage.warning('请选择或填写关闭原因')
    return
  }
  actionLoading.value = true
  try {
    await adminApi.slotStatus(current.value.id, { status: 2, remark: closeRemark.value.trim() })
    ElMessage.success('档期已关闭')
    closeVisible.value = false
    detailVisible.value = false
    refresh()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    actionLoading.value = false
  }
}

async function removeSlot() {
  const ok = await ElMessageBox.confirm('删除后不可恢复，确认删除该档期吗？', '删除档期', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  }).catch(() => false)
  if (!ok) return
  actionLoading.value = true
  try {
    await adminApi.slotDelete(current.value.id)
    ElMessage.success('档期已删除')
    detailVisible.value = false
    refresh()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    actionLoading.value = false
  }
}

async function exportCsv() {
  try {
    const res = await adminApi.slotExport({
      from: filter.from,
      to: filter.to,
      photographerId: filter.photographerId || undefined
    })
    downloadBlob(res, 'slots.csv')
  } catch {
    /* 提示由拦截器处理 */
  }
}

function goOrder(slot) {
  if (!slot.orderId) return
  detailVisible.value = false
  router.push(`/admin/orders/${slot.orderId}`)
}

onMounted(async () => {
  await loadPhotographers()
  await loadWeek()
})
</script>

<template>
  <div class="slots-page">
    <div class="toolbar panel">
      <div class="toolbar-left">
        <el-radio-group v-model="view" @change="refresh">
          <el-radio-button value="week">周视图</el-radio-button>
          <el-radio-button value="list">列表</el-radio-button>
        </el-radio-group>

        <div class="date-nav">
          <el-button size="small" @click="shiftWeek(-1)">上一周</el-button>
          <el-button size="small" @click="goToday">本周</el-button>
          <el-button size="small" @click="shiftWeek(1)">下一周</el-button>
        </div>

        <el-date-picker
          v-model="filter.from"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="开始日期"
          class="date-pick"
          @change="
            filter.to = addDays(filter.from, 6);
            refresh()
          "
        />

        <el-select
          v-model="filter.photographerId"
          placeholder="全部摄影师"
          clearable
          class="ph-select"
          @change="refresh"
        >
          <el-option v-for="p in photographers" :key="p.id" :label="p.name" :value="p.id" />
        </el-select>
      </div>

      <div class="toolbar-right">
        <el-button @click="exportCsv">
          <el-icon><Download /></el-icon>
          <span>导出 CSV</span>
        </el-button>
        <el-button @click="openCreate()">新增档期</el-button>
        <el-button type="primary" class="accent-btn" @click="batchVisible = true">批量生成</el-button>
      </div>
    </div>

    <div v-if="view === 'week'" v-loading="loadingWeek" class="panel week-panel">
      <div class="week-stat">
        <span class="badge badge-ok">可预约 {{ week.availableCount || 0 }}</span>
        <span class="badge badge-warn">待审核 {{ week.pendingCount || 0 }}</span>
        <span class="badge badge-info">已确认 {{ week.confirmedCount || 0 }}</span>
        <span class="badge">已关闭 {{ week.closedCount || 0 }}</span>
        <span class="text-muted">点击色块查看详情，点击「+」新增档期</span>
      </div>

      <div class="table-wrap">
        <table class="week-table">
          <thead>
            <tr>
              <th class="ph-col">摄影师</th>
              <th v-for="d in weekDates" :key="d">
                <div class="th-date">{{ dateText(d).slice(5) }}</div>
                <div class="th-week">{{ weekdayOf(d) }}</div>
              </th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="p in week.photographers" :key="p.id">
              <td class="ph-col">
                <div class="ph-cell">
                  <el-avatar :size="28" :src="p.avatar || undefined" class="avatar">{{ p.name.slice(0, 1) }}</el-avatar>
                  <div>
                    <div class="ph-name">{{ p.name }}</div>
                    <div class="text-muted ph-status">{{ p.status === 1 ? '启用' : '停用' }}</div>
                  </div>
                </div>
              </td>
              <td v-for="d in weekDates" :key="d">
                <div class="cell-slots">
                  <template v-for="period in ['AM', 'PM']" :key="period">
                    <button
                      v-if="slotOf(p.id, d, period)"
                      class="slot-chip w-slot"
                      :class="`state-${slotOf(p.id, d, period).displayState}`"
                      @click="openDetail(slotOf(p.id, d, period))"
                    >
                      <span>{{ periodLabel(period) }}</span>
                      <span class="w-time">{{ shortTime(slotOf(p.id, d, period).startTime) }}</span>
                    </button>
                    <button v-else class="slot-add" title="新增档期" @click="openCreate(p.id, d, period)">
                      + {{ periodLabel(period) }}
                    </button>
                  </template>
                </div>
              </td>
            </tr>
            <tr v-if="!week.photographers.length">
              <td :colspan="weekDates.length + 1" class="empty-box">暂无摄影师，请先到「摄影师」页面添加</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <div v-else v-loading="loadingList" class="panel list-panel">
      <div class="list-filter">
        <el-select v-model="filter.status" placeholder="全部状态" clearable class="st-select" @change="refresh">
          <el-option label="空闲" :value="0" />
          <el-option label="已占用" :value="1" />
          <el-option label="停用" :value="2" />
        </el-select>
      </div>
      <div class="table-wrap">
        <el-table :data="list" size="small">
          <el-table-column label="拍摄日期" width="120">
            <template #default="{ row }">{{ dateText(row.shootDate) }} {{ weekdayOf(row.shootDate) }}</template>
          </el-table-column>
          <el-table-column label="时段" width="130">
            <template #default="{ row }">
              {{ periodLabel(row.period) }} {{ shortTime(row.startTime) }}-{{ shortTime(row.endTime) }}
            </template>
          </el-table-column>
          <el-table-column label="摄影师" prop="photographerName" width="110" />
          <el-table-column label="显示状态" width="110">
            <template #default="{ row }">
              <span class="slot-chip" :class="`state-${row.displayState}`">{{ slotStateLabel(row.displayState) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="关联订单" min-width="170">
            <template #default="{ row }">
              <span v-if="row.orderNo">{{ row.orderNo }}</span>
              <span v-else class="text-muted">-</span>
            </template>
          </el-table-column>
          <el-table-column label="客户" min-width="140">
            <template #default="{ row }">
              <span v-if="row.customerName">{{ row.customerName }} {{ row.customerPhone }}</span>
              <span v-else class="text-muted">-</span>
            </template>
          </el-table-column>
          <el-table-column label="套餐" prop="pkgName" min-width="150" show-overflow-tooltip />
          <el-table-column label="备注" prop="remark" min-width="130" show-overflow-tooltip />
          <el-table-column label="操作" width="90" align="right" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="openDetail(row)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <el-pagination
        v-if="total > filter.size"
        v-model:current-page="filter.page"
        :page-size="filter.size"
        :total="total"
        layout="total, prev, pager, next"
        background
        @current-change="loadList"
      />
    </div>

    <!-- 档期详情 -->
    <el-dialog v-model="detailVisible" title="档期详情" width="480px">
      <div v-if="current" class="detail">
        <div class="d-row"><span>拍摄日期</span><b>{{ dateText(current.shootDate) }} {{ weekdayOf(current.shootDate) }}</b></div>
        <div class="d-row">
          <span>时段</span>
          <b>{{ periodLabel(current.period) }} {{ shortTime(current.startTime) }}-{{ shortTime(current.endTime) }}</b>
        </div>
        <div class="d-row"><span>摄影师</span><b>{{ current.photographerName }}</b></div>
        <div class="d-row">
          <span>显示状态</span>
          <b><span class="slot-chip" :class="`state-${current.displayState}`">{{ slotStateLabel(current.displayState) }}</span></b>
        </div>
        <div v-if="current.orderNo" class="d-row"><span>关联订单</span><b>{{ current.orderNo }}</b></div>
        <div v-if="current.customerName" class="d-row">
          <span>客户</span>
          <b>{{ current.customerName }} {{ current.customerPhone }}</b>
        </div>
        <div v-if="current.pkgName" class="d-row"><span>套餐</span><b>{{ current.pkgName }}</b></div>
        <div v-if="current.remark" class="d-row"><span>备注</span><b>{{ current.remark }}</b></div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button v-if="current && current.orderId" @click="goOrder(current)">查看订单</el-button>
        <el-button
          v-if="current && current.status === 2"
          type="primary"
          :loading="actionLoading"
          @click="reopenSlot"
        >
          重新开放
        </el-button>
        <el-button
          v-if="current && current.status === 0"
          type="warning"
          plain
          @click="
            closeRemark = '';
            closeVisible = true
          "
        >
          关闭档期
        </el-button>
        <el-button v-if="current && current.status !== 1" type="danger" plain :loading="actionLoading" @click="removeSlot">
          删除
        </el-button>
      </template>
    </el-dialog>

    <!-- 关闭档期 -->
    <el-dialog v-model="closeVisible" title="关闭档期" width="420px">
      <div class="reason-chips">
        <button
          v-for="r in CLOSE_REASONS"
          :key="r"
          class="chip"
          :class="{ active: closeRemark === r }"
          @click="closeRemark = r"
        >
          {{ r }}
        </button>
      </div>
      <el-input v-model="closeRemark" class="reason-input" maxlength="100" placeholder="关闭原因" />
      <template #footer>
        <el-button @click="closeVisible = false">取消</el-button>
        <el-button type="primary" :loading="actionLoading" @click="closeSlot">确认关闭</el-button>
      </template>
    </el-dialog>

    <!-- 新增档期 -->
    <el-dialog v-model="createVisible" title="新增档期" width="460px">
      <el-form :model="createForm" label-position="top">
        <el-form-item label="拍摄日期">
          <el-date-picker v-model="createForm.shootDate" type="date" value-format="YYYY-MM-DD" class="full" />
        </el-form-item>
        <el-form-item label="摄影师">
          <el-select v-model="createForm.photographerId" placeholder="请选择" class="full">
            <el-option v-for="p in photographers" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="时段">
          <el-radio-group v-model="createForm.period">
            <el-radio value="AM">上午</el-radio>
            <el-radio value="PM">下午</el-radio>
          </el-radio-group>
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="开始时间">
            <el-input v-model="createForm.startTime" placeholder="09:00" />
          </el-form-item>
          <el-form-item label="结束时间">
            <el-input v-model="createForm.endTime" placeholder="12:00" />
          </el-form-item>
        </div>
        <el-form-item label="备注（选填）">
          <el-input v-model="createForm.remark" maxlength="100" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" class="accent-btn" :loading="createLoading" @click="submitCreate">创建</el-button>
      </template>
    </el-dialog>

    <!-- 批量生成 -->
    <el-dialog v-model="batchVisible" title="批量生成档期" width="520px">
      <el-form :model="batchForm" label-position="top">
        <div class="form-grid">
          <el-form-item label="开始日期">
            <el-date-picker v-model="batchForm.startDate" type="date" value-format="YYYY-MM-DD" class="full" />
          </el-form-item>
          <el-form-item label="结束日期">
            <el-date-picker v-model="batchForm.endDate" type="date" value-format="YYYY-MM-DD" class="full" />
          </el-form-item>
        </div>
        <el-form-item label="时段">
          <el-checkbox-group v-model="batchForm.periods">
            <el-checkbox value="AM">上午</el-checkbox>
            <el-checkbox value="PM">下午</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="摄影师">
          <el-select v-model="batchForm.photographerIds" multiple placeholder="请选择" class="full">
            <el-option v-for="p in photographers" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="排除星期（选填）">
          <el-checkbox-group v-model="batchForm.excludeWeekdays">
            <el-checkbox v-for="w in weekdayOptions" :key="w.value" :value="w.value">{{ w.label }}</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <p class="text-muted batch-tip">已存在的「日期 + 时段 + 摄影师」组合会自动跳过，单次最多生成 1000 条。</p>
      </el-form>
      <template #footer>
        <el-button @click="batchVisible = false">取消</el-button>
        <el-button type="primary" class="accent-btn" :loading="batchLoading" @click="submitBatch">生成</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.slots-page {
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
  flex-wrap: wrap;
}

.toolbar-left,
.toolbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.date-nav {
  display: flex;
  gap: 4px;
}

.date-pick {
  width: 150px;
}

.ph-select {
  width: 150px;
}

.st-select {
  width: 140px;
}

.week-panel,
.list-panel {
  padding: var(--gap-md);
}

.week-stat {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: var(--gap-md);
  font-size: 12px;
}

.week-table {
  width: 100%;
  border-collapse: collapse;
  min-width: 900px;
}

.week-table th,
.week-table td {
  border: 1px solid var(--ink-100);
  padding: 8px;
  vertical-align: top;
  text-align: center;
}

.week-table th {
  background: var(--ink-050);
  font-weight: 600;
}

.ph-col {
  width: 150px;
  text-align: left !important;
}

.th-date {
  font-size: 13px;
  color: var(--ink-900);
}

.th-week {
  font-size: 11.5px;
  color: var(--ink-400);
  font-weight: 400;
}

.ph-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.avatar {
  background: var(--ink-200);
  color: var(--ink-700);
  font-size: 12px;
}

.ph-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-900);
}

.ph-status {
  font-size: 11px;
}

.cell-slots {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.w-slot {
  width: 100%;
  flex-direction: column;
  gap: 0;
  min-height: 40px;
  font-family: inherit;
}

.w-time {
  font-size: 10.5px;
  opacity: 0.75;
}

.slot-add {
  width: 100%;
  min-height: 40px;
  border: 1px dashed var(--ink-200);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--ink-400);
  font-size: 11.5px;
  cursor: pointer;
  font-family: inherit;
}

.slot-add:hover {
  border-color: var(--ink-400);
  color: var(--ink-700);
}

.list-filter {
  margin-bottom: 12px;
}

.detail {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.d-row {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  font-size: 13.5px;
}

.d-row span:first-child {
  color: var(--ink-400);
  flex-shrink: 0;
}

.d-row b {
  font-weight: 500;
  color: var(--ink-800);
  text-align: right;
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

.full {
  width: 100%;
}

.batch-tip {
  margin: 0;
  font-size: 12px;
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
