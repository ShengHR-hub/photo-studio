<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { clientApi } from '@/api'
import StatusTag from '@/components/StatusTag.vue'
import { CANCEL_REASONS, ORDER_TABS, dateText, periodLabel, periodTime, timeText, yuan } from '@/utils/format'

const router = useRouter()

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ tab: 'all', page: 1, size: 10 })

const cancelVisible = ref(false)
const cancelTarget = ref(null)
const cancelReason = ref('')
const cancelLoading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await clientApi.orders({ tab: query.tab, page: query.page, size: query.size })
    list.value = (res.data && res.data.records) || []
    total.value = (res.data && res.data.total) || 0
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loading.value = false
  }
}

function onTabChange() {
  query.page = 1
  load()
}

function openCancel(order) {
  cancelTarget.value = order
  cancelReason.value = ''
  cancelVisible.value = true
}

async function confirmCancel() {
  if (!cancelTarget.value) return
  cancelLoading.value = true
  try {
    await clientApi.cancelOrder(cancelTarget.value.id, { reason: cancelReason.value.trim() || undefined })
    ElMessage.success('已取消预约，档期已释放')
    cancelVisible.value = false
    load()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    cancelLoading.value = false
  }
}

function goReview(order) {
  router.push(`/app/orders/${order.id}/review`)
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">我的订单</h1>
        <p class="page-desc">共 {{ total }} 个订单</p>
      </div>
      <router-link to="/app/booking">
        <el-button type="primary" class="accent-btn">新建预约</el-button>
      </router-link>
    </div>

    <div class="panel tab-bar">
      <button
        v-for="t in ORDER_TABS"
        :key="t.key"
        class="tab-btn"
        :class="{ active: query.tab === t.key }"
        @click="
          query.tab = t.key;
          onTabChange()
        "
      >
        {{ t.label }}
      </button>
    </div>

    <div v-loading="loading" class="order-list">
      <div v-if="!list.length && !loading" class="panel empty-box">暂无订单</div>

      <div v-for="o in list" :key="o.id" class="panel order-card">
        <div class="order-head">
          <div class="order-no">
            <span class="text-muted">订单号</span>
            <span class="no-value">{{ o.orderNo }}</span>
          </div>
          <StatusTag :status="o.status" :label="o.statusLabel" />
        </div>

        <div class="order-body">
          <div class="order-main">
            <div class="order-pkg">
              <span class="badge">{{ o.pkgCategory }}</span>
              <span class="pkg-name">{{ o.pkgName }}</span>
            </div>
            <div class="order-line">
              <span class="text-muted">拍摄时间</span>
              <span>
                {{ dateText(o.shootDate) }} {{ periodLabel(o.period) }}
                <span class="text-muted">{{ periodTime(o.period) }}</span>
              </span>
            </div>
            <div class="order-line">
              <span class="text-muted">摄影师</span>
              <span>{{ o.photographerName || '待安排' }}</span>
            </div>
            <div class="order-line">
              <span class="text-muted">联系人</span>
              <span>{{ o.contactName }} {{ o.contactPhone }} · {{ o.peopleCount }} 人</span>
            </div>
            <div class="order-line">
              <span class="text-muted">下单时间</span>
              <span>{{ timeText(o.createTime) }}</span>
            </div>
          </div>
          <div class="order-side">
            <div class="price">{{ yuan(o.pkgPrice) }}</div>
            <div class="text-muted deposit">定金 {{ yuan(o.pkgDeposit) }}</div>
            <div class="order-actions">
              <router-link :to="`/app/orders/${o.id}`">
                <el-button size="small">详情</el-button>
              </router-link>
              <el-button
                v-if="(o.actions || []).includes('review')"
                size="small"
                type="primary"
                class="accent-btn"
                @click="goReview(o)"
              >
                去评价
              </el-button>
              <el-button
                v-if="(o.actions || []).includes('cancel')"
                size="small"
                type="danger"
                plain
                @click="openCancel(o)"
              >
                取消预约
              </el-button>
            </div>
          </div>
        </div>

        <div v-if="o.status === 90 && o.rejectReason" class="order-tip danger">
          驳回原因：{{ o.rejectReason }}
        </div>
        <div v-if="o.status === 91 && o.cancelReason" class="order-tip">
          取消原因：{{ o.cancelReason }}
        </div>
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

    <el-dialog v-model="cancelVisible" title="取消预约" width="460px">
      <p class="text-muted dialog-tip">取消后档期会立即释放，确认取消订单 {{ cancelTarget && cancelTarget.orderNo }} 吗？</p>
      <div class="reason-chips">
        <button
          v-for="r in CANCEL_REASONS"
          :key="r"
          class="chip"
          :class="{ active: cancelReason === r }"
          @click="cancelReason = r"
        >
          {{ r }}
        </button>
      </div>
      <el-input
        v-model="cancelReason"
        class="reason-input"
        maxlength="200"
        placeholder="取消原因（选填）"
        show-word-limit
      />
      <template #footer>
        <el-button @click="cancelVisible = false">再想想</el-button>
        <el-button type="danger" :loading="cancelLoading" @click="confirmCancel">确认取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.tab-bar {
  padding: 8px 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-bottom: var(--gap-md);
}

.tab-btn {
  border: none;
  background: transparent;
  padding: 6px 14px;
  border-radius: 999px;
  font-size: 13.5px;
  color: var(--ink-600);
  cursor: pointer;
  font-family: inherit;
}

.tab-btn:hover {
  background: rgba(31, 31, 31, 0.05);
}

.tab-btn.active {
  background: var(--ink-900);
  color: #fff;
}

.order-list {
  display: flex;
  flex-direction: column;
  gap: var(--gap-md);
  min-height: 200px;
}

.order-card {
  padding: 18px 20px;
}

.order-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--ink-100);
}

.order-no {
  display: flex;
  align-items: baseline;
  gap: 8px;
  font-size: 12.5px;
}

.no-value {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 13.5px;
  color: var(--ink-800);
}

.order-body {
  display: flex;
  justify-content: space-between;
  gap: var(--gap-lg);
  padding-top: 14px;
}

.order-main {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13.5px;
  min-width: 0;
}

.order-pkg {
  display: flex;
  align-items: center;
  gap: 8px;
}

.pkg-name {
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-900);
}

.order-line {
  display: flex;
  gap: 10px;
}

.order-line .text-muted {
  width: 64px;
  flex-shrink: 0;
}

.order-side {
  text-align: right;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
}

.price {
  font-size: 20px;
}

.deposit {
  font-size: 12px;
}

.order-actions {
  margin-top: 8px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.order-tip {
  margin-top: 12px;
  padding: 8px 12px;
  border-radius: var(--radius-sm);
  background: var(--ink-050);
  font-size: 12.5px;
  color: var(--ink-600);
}

.order-tip.danger {
  background: var(--danger-soft);
  color: var(--danger);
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

@media (max-width: 760px) {
  .order-body {
    flex-direction: column;
  }
  .order-side {
    align-items: flex-start;
    text-align: left;
  }
}
</style>
