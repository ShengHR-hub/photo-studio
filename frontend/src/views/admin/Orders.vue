<script setup>
import { onMounted, reactive, ref } from 'vue'
import { adminApi } from '@/api'
import StatusTag from '@/components/StatusTag.vue'
import { DEPOSIT_LABEL, dateText, downloadBlob, periodLabel, timeText, yuan } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const photographers = ref([])

const query = reactive({
  orderNo: '',
  keyword: '',
  status: null,
  photographerId: null,
  from: '',
  to: '',
  page: 1,
  size: 10
})

const statusOptions = [
  { value: 10, label: '待审核' },
  { value: 20, label: '已确认' },
  { value: 30, label: '已拍摄' },
  { value: 40, label: '选片完成' },
  { value: 50, label: '已交付' },
  { value: 60, label: '已评价' },
  { value: 90, label: '已驳回' },
  { value: 91, label: '已取消' }
]

async function loadPhotographers() {
  try {
    const res = await adminApi.photographerList()
    photographers.value = res.data || []
  } catch {
    photographers.value = []
  }
}

async function load() {
  loading.value = true
  try {
    const res = await adminApi.orderPage({
      orderNo: query.orderNo.trim() || undefined,
      keyword: query.keyword.trim() || undefined,
      status: query.status === null || query.status === undefined ? undefined : query.status,
      photographerId: query.photographerId || undefined,
      from: query.from || undefined,
      to: query.to || undefined,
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
  query.orderNo = ''
  query.keyword = ''
  query.status = null
  query.photographerId = null
  query.from = ''
  query.to = ''
  query.page = 1
  load()
}

async function exportCsv() {
  try {
    const res = await adminApi.orderExport({
      orderNo: query.orderNo.trim() || undefined,
      keyword: query.keyword.trim() || undefined,
      status: query.status === null || query.status === undefined ? undefined : query.status,
      photographerId: query.photographerId || undefined,
      from: query.from || undefined,
      to: query.to || undefined
    })
    downloadBlob(res, 'orders.csv')
  } catch {
    /* 提示由拦截器处理 */
  }
}

onMounted(() => {
  loadPhotographers()
  load()
})
</script>

<template>
  <div class="orders-page">
    <div class="panel filter-panel">
      <el-input v-model="query.orderNo" placeholder="订单号" clearable class="f-item" @keyup.enter="search" />
      <el-input v-model="query.keyword" placeholder="客户姓名 / 手机号" clearable class="f-item" @keyup.enter="search" />
      <el-select v-model="query.status" placeholder="全部状态" clearable class="f-item" @change="search">
        <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
      </el-select>
      <el-select v-model="query.photographerId" placeholder="全部摄影师" clearable class="f-item" @change="search">
        <el-option v-for="p in photographers" :key="p.id" :label="p.name" :value="p.id" />
      </el-select>
      <el-date-picker
        v-model="query.from"
        type="date"
        value-format="YYYY-MM-DD"
        placeholder="拍摄日期起"
        class="f-item"
        @change="search"
      />
      <el-date-picker
        v-model="query.to"
        type="date"
        value-format="YYYY-MM-DD"
        placeholder="拍摄日期止"
        class="f-item"
        @change="search"
      />
      <div class="f-actions">
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <el-button @click="exportCsv">
          <el-icon><Download /></el-icon>
          <span>导出 CSV</span>
        </el-button>
      </div>
    </div>

    <div v-loading="loading" class="panel list-panel">
      <div v-if="!list.length && !loading" class="empty-box">没有符合条件的订单</div>
      <div v-else class="table-wrap">
        <el-table :data="list" size="small">
          <el-table-column label="订单号" min-width="190">
            <template #default="{ row }">
              <div class="cell-nowrap">{{ row.orderNo }}</div>
              <div class="text-muted cell-sub">{{ timeText(row.createTime) }} 下单</div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <StatusTag :status="row.status" :label="row.statusLabel" />
            </template>
          </el-table-column>
          <el-table-column label="客户" min-width="130">
            <template #default="{ row }">
              <div>{{ row.contactName }}</div>
              <div class="text-muted cell-sub">{{ row.contactPhone }}</div>
            </template>
          </el-table-column>
          <el-table-column label="套餐" prop="pkgName" min-width="140" show-overflow-tooltip />
          <el-table-column label="拍摄时间" min-width="110">
            <template #default="{ row }">
              {{ dateText(row.shootDate) }} {{ periodLabel(row.period) }}
            </template>
          </el-table-column>
          <el-table-column label="摄影师" prop="photographerName" width="90" />
          <el-table-column label="金额" width="90" align="right">
            <template #default="{ row }">{{ yuan(row.pkgPrice) }}</template>
          </el-table-column>
          <el-table-column label="定金" width="80" align="center">
            <template #default="{ row }">
              <span class="badge" :class="row.depositStatus === 1 ? 'badge-ok' : ''">
                {{ DEPOSIT_LABEL[row.depositStatus] || '未收' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="80" align="right" fixed="right">
            <template #default="{ row }">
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
  </div>
</template>

<style scoped>
.orders-page {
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
  width: 170px;
}

.f-actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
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
</style>
