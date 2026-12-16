<script setup>
import { computed, onMounted, ref } from 'vue'
import { adminApi } from '@/api'
import StatusTag from '@/components/StatusTag.vue'
import { dateText, periodLabel, shortDate, timeText, yuan } from '@/utils/format'

const loading = ref(true)
const data = ref({
  pendingCount: 0,
  weekShootCount: 0,
  waitSelectCount: 0,
  waitDeliverCount: 0,
  monthNewOrders: 0,
  monthCompletedOrders: 0,
  todayOrders: [],
  tomorrowOrders: [],
  pendingOrders: [],
  categoryShare: [],
  trend30: []
})

const stats = computed(() => [
  { label: '待审核预约', value: data.value.pendingCount, to: '/admin/audit' },
  { label: '本周拍摄', value: data.value.weekShootCount, to: '/admin/orders' },
  { label: '待选片', value: data.value.waitSelectCount, to: '/admin/orders' },
  { label: '待交付', value: data.value.waitDeliverCount, to: '/admin/orders' },
  { label: '本月新增订单', value: data.value.monthNewOrders, to: '/admin/orders' },
  { label: '本月完成订单', value: data.value.monthCompletedOrders, to: '/admin/orders' }
])

const maxTrend = computed(() => Math.max(1, ...data.value.trend30.map((t) => Number(t.count) || 0)))
const maxShare = computed(() => Math.max(1, ...data.value.categoryShare.map((c) => Number(c.count) || 0)))

async function load() {
  loading.value = true
  try {
    const res = await adminApi.dashboard()
    data.value = Object.assign(data.value, res.data || {})
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div v-loading="loading" class="dash">
    <div class="stat-grid">
      <router-link v-for="s in stats" :key="s.label" :to="s.to" class="panel stat-card">
        <span class="stat-label">{{ s.label }}</span>
        <span class="stat-value">{{ s.value || 0 }}</span>
      </router-link>
    </div>

    <div class="dash-row">
      <section class="panel block">
        <div class="panel-head">
          <div class="panel-title">近 30 天预约趋势</div>
          <span class="panel-sub">按下单日期统计</span>
        </div>
        <div v-if="!data.trend30.length" class="empty-box">暂无数据</div>
        <div v-else class="trend">
          <div
            v-for="t in data.trend30"
            :key="t.date"
            class="trend-bar"
            :title="`${t.date}：${t.count} 单`"
          >
            <div class="bar-fill" :style="{ height: `${Math.max(4, (Number(t.count) / maxTrend) * 100)}%` }" />
          </div>
        </div>
        <div v-if="data.trend30.length" class="trend-axis">
          <span>{{ shortDate(data.trend30[0].date) }}</span>
          <span>{{ shortDate(data.trend30[data.trend30.length - 1].date) }}</span>
        </div>
      </section>

      <section class="panel block">
        <div class="panel-head">
          <div class="panel-title">套餐类型占比</div>
          <span class="panel-sub">按订单数</span>
        </div>
        <div v-if="!data.categoryShare.length" class="empty-box">暂无数据</div>
        <div v-else class="share-list">
          <div v-for="c in data.categoryShare" :key="c.name" class="share-item">
            <span class="share-name">{{ c.name }}</span>
            <div class="share-track">
              <div class="share-fill" :style="{ width: `${(Number(c.count) / maxShare) * 100}%` }" />
            </div>
            <span class="share-count">{{ c.count }}</span>
          </div>
        </div>
      </section>
    </div>

    <section class="panel block">
      <div class="panel-head">
        <div class="panel-title">待审核预约</div>
        <router-link to="/admin/audit" class="more">去审核 →</router-link>
      </div>
      <div v-if="!data.pendingOrders.length" class="empty-box">没有待审核的预约</div>
      <div v-else class="table-wrap">
        <el-table :data="data.pendingOrders" size="small">
          <el-table-column label="订单号" prop="orderNo" min-width="170" />
          <el-table-column label="客户" min-width="120">
            <template #default="{ row }">{{ row.contactName }} {{ row.contactPhone }}</template>
          </el-table-column>
          <el-table-column label="套餐" prop="pkgName" min-width="160" show-overflow-tooltip />
          <el-table-column label="拍摄时间" min-width="160">
            <template #default="{ row }">
              {{ dateText(row.shootDate) }} {{ periodLabel(row.period) }}
            </template>
          </el-table-column>
          <el-table-column label="金额" width="100" align="right">
            <template #default="{ row }">{{ yuan(row.pkgPrice) }}</template>
          </el-table-column>
          <el-table-column label="提交时间" width="140">
            <template #default="{ row }">{{ timeText(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="90" align="right">
            <template #default="{ row }">
              <router-link :to="`/admin/orders/${row.id}`">
                <el-button link type="primary" size="small">处理</el-button>
              </router-link>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </section>

    <div class="dash-row">
      <section class="panel block">
        <div class="panel-head">
          <div class="panel-title">今日拍摄</div>
        </div>
        <div v-if="!data.todayOrders.length" class="empty-box">今天没有拍摄安排</div>
        <div v-else class="shoot-list">
          <router-link v-for="o in data.todayOrders" :key="o.id" :to="`/admin/orders/${o.id}`" class="shoot-item">
            <span class="shoot-time">{{ periodLabel(o.period) }}</span>
            <span class="shoot-main">
              <b>{{ o.pkgName }}</b>
              <span class="text-muted">{{ o.contactName }} · {{ o.photographerName || '待安排' }}</span>
            </span>
            <StatusTag :status="o.status" :label="o.statusLabel" />
          </router-link>
        </div>
      </section>

      <section class="panel block">
        <div class="panel-head">
          <div class="panel-title">明日拍摄</div>
        </div>
        <div v-if="!data.tomorrowOrders.length" class="empty-box">明天没有拍摄安排</div>
        <div v-else class="shoot-list">
          <router-link v-for="o in data.tomorrowOrders" :key="o.id" :to="`/admin/orders/${o.id}`" class="shoot-item">
            <span class="shoot-time">{{ periodLabel(o.period) }}</span>
            <span class="shoot-main">
              <b>{{ o.pkgName }}</b>
              <span class="text-muted">{{ o.contactName }} · {{ o.photographerName || '待安排' }}</span>
            </span>
            <StatusTag :status="o.status" :label="o.statusLabel" />
          </router-link>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.dash {
  display: flex;
  flex-direction: column;
  gap: var(--gap-lg);
  min-height: 300px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: var(--gap-md);
}

.stat-card {
  transition: border-color 0.15s, transform 0.15s;
}

.stat-card:hover {
  border-color: var(--card-border-strong);
  transform: translateY(-1px);
}

.dash-row {
  display: grid;
  grid-template-columns: 1.4fr 1fr;
  gap: var(--gap-lg);
}

.block {
  padding: var(--gap-lg);
  min-width: 0;
}

.trend {
  height: 150px;
  display: flex;
  align-items: flex-end;
  gap: 3px;
  padding-top: 12px;
}

.trend-bar {
  flex: 1;
  height: 100%;
  display: flex;
  align-items: flex-end;
}

.bar-fill {
  width: 100%;
  background: var(--ink-800);
  border-radius: 2px 2px 0 0;
  transition: height 0.3s;
}

.trend-bar:hover .bar-fill {
  background: var(--ink-600);
}

.trend-axis {
  margin-top: 6px;
  display: flex;
  justify-content: space-between;
  font-size: 11.5px;
  color: var(--ink-400);
}

.share-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-top: 6px;
}

.share-item {
  display: grid;
  grid-template-columns: 90px 1fr 40px;
  align-items: center;
  gap: 10px;
  font-size: 13px;
}

.share-name {
  color: var(--ink-700);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.share-track {
  height: 8px;
  background: var(--ink-100);
  border-radius: 4px;
  overflow: hidden;
}

.share-fill {
  height: 100%;
  background: var(--ink-800);
  border-radius: 4px;
}

.share-count {
  text-align: right;
  color: var(--ink-500);
  font-variant-numeric: tabular-nums;
}

.more {
  font-size: 13px;
  color: var(--ink-500);
}

.more:hover {
  color: var(--ink-900);
}

.shoot-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.shoot-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border-radius: var(--radius-sm);
  background: var(--ink-050);
  transition: background 0.15s;
}

.shoot-item:hover {
  background: var(--ink-100);
}

.shoot-time {
  font-size: 12px;
  color: var(--ink-500);
  width: 32px;
  flex-shrink: 0;
}

.shoot-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  font-size: 13px;
}

.shoot-main b {
  font-weight: 600;
  color: var(--ink-900);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.shoot-main .text-muted {
  font-size: 12px;
}

@media (max-width: 1280px) {
  .stat-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .dash-row {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
