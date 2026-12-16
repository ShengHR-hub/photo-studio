<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { clientApi } from '@/api'
import StatusTag from '@/components/StatusTag.vue'
import OrderTimeline from '@/components/OrderTimeline.vue'
import { CANCEL_REASONS, DEPOSIT_LABEL, dateText, periodLabel, periodTime, shortTime, timeText, yuan } from '@/utils/format'

const route = useRoute()

const loading = ref(true)
const detail = ref(null)
const cancelVisible = ref(false)
const cancelReason = ref('')
const cancelLoading = ref(false)

const order = computed(() => (detail.value && detail.value.order) || null)
const logs = computed(() => (detail.value && detail.value.logs) || [])
const review = computed(() => (detail.value && detail.value.review) || null)

const delivered = computed(() => order.value && order.value.status >= 50 && order.value.deliveryType)

async function load() {
  loading.value = true
  try {
    const res = await clientApi.orderDetail(route.params.id)
    detail.value = res.data
  } catch {
    detail.value = null
  } finally {
    loading.value = false
  }
}

async function confirmCancel() {
  cancelLoading.value = true
  try {
    await clientApi.cancelOrder(order.value.id, { reason: cancelReason.value.trim() || undefined })
    ElMessage.success('已取消预约，档期已释放')
    cancelVisible.value = false
    load()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    cancelLoading.value = false
  }
}

onMounted(load)
watch(() => route.params.id, load)
</script>

<template>
  <div class="page" v-loading="loading">
    <template v-if="order">
      <div class="crumb">
        <router-link to="/app/orders">我的订单</router-link>
        <span>/</span>
        <span class="text-strong">{{ order.orderNo }}</span>
      </div>

      <div class="panel head-card">
        <div class="head-left">
          <div class="head-no">
            <span class="text-muted">订单号</span>
            <span class="no-value">{{ order.orderNo }}</span>
          </div>
          <div class="head-status">
            <StatusTag :status="order.status" :label="order.statusLabel" />
            <span class="text-muted">下单于 {{ timeText(order.createTime) }}</span>
          </div>
        </div>
        <div class="head-actions">
          <router-link v-if="(order.actions || []).includes('review')" :to="`/app/orders/${order.id}/review`">
            <el-button type="primary" class="accent-btn">去评价</el-button>
          </router-link>
          <el-button
            v-if="(order.actions || []).includes('cancel')"
            type="danger"
            plain
            @click="cancelVisible = true"
          >
            取消预约
          </el-button>
        </div>
      </div>

      <div v-if="order.status === 90 && order.rejectReason" class="panel tip-card danger">
        <span class="text-strong">驳回原因：</span>{{ order.rejectReason }}
      </div>
      <div v-if="order.status === 91" class="panel tip-card">
        <span class="text-strong">取消原因：</span>{{ order.cancelReason || '客户取消' }}
        <span class="text-muted">（{{ timeText(order.cancelTime) }}）</span>
      </div>

      <div class="detail-grid">
        <div class="detail-main">
          <section class="panel block">
            <div class="panel-title">预约信息</div>
            <div class="info-grid">
              <div class="info-item">
                <span class="info-label">套餐</span>
                <span class="info-value">{{ order.pkgName }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">类型</span>
                <span class="info-value">{{ order.pkgCategory }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">拍摄日期</span>
                <span class="info-value">{{ dateText(order.shootDate) }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">时段</span>
                <span class="info-value">
                  {{ periodLabel(order.period) }} {{ order.startTime ? shortTime(order.startTime) : periodTime(order.period) }}
                </span>
              </div>
              <div class="info-item">
                <span class="info-label">摄影师</span>
                <span class="info-value">{{ order.photographerName || '待安排' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">联系人</span>
                <span class="info-value">{{ order.contactName }} {{ order.contactPhone }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">拍摄人数</span>
                <span class="info-value">{{ order.peopleCount }} 人</span>
              </div>
              <div class="info-item">
                <span class="info-label">套餐价</span>
                <span class="info-value"><span class="price">{{ yuan(order.pkgPrice) }}</span></span>
              </div>
              <div class="info-item">
                <span class="info-label">定金</span>
                <span class="info-value">
                  {{ yuan(order.pkgDeposit) }}
                  <span class="badge">{{ DEPOSIT_LABEL[order.depositStatus] || '未收' }}</span>
                </span>
              </div>
              <div class="info-item full">
                <span class="info-label">客户备注</span>
                <span class="info-value">{{ order.customerRemark || '无' }}</span>
              </div>
            </div>
          </section>

          <section v-if="detail.selectedCount || detail.extraCount" class="panel block">
            <div class="panel-title">选片信息</div>
            <div class="info-grid">
              <div class="info-item">
                <span class="info-label">选片张数</span>
                <span class="info-value">{{ detail.selectedCount || 0 }} 张</span>
              </div>
              <div class="info-item">
                <span class="info-label">加选张数</span>
                <span class="info-value">{{ detail.extraCount || 0 }} 张</span>
              </div>
              <div class="info-item full">
                <span class="info-label">加选费用说明</span>
                <span class="info-value">{{ detail.extraFeeDesc || '无' }}</span>
              </div>
            </div>
          </section>

          <section v-if="delivered" class="panel block">
            <div class="panel-title">交付信息</div>
            <div class="info-grid">
              <div class="info-item">
                <span class="info-label">交付方式</span>
                <span class="info-value">{{ order.deliveryType }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">交付时间</span>
                <span class="info-value">{{ timeText(order.deliveryTime) }}</span>
              </div>
              <div v-if="detail.deliveryLink" class="info-item full">
                <span class="info-label">网盘链接</span>
                <span class="info-value">
                  <a :href="detail.deliveryLink" target="_blank" rel="noopener noreferrer" class="link">
                    {{ detail.deliveryLink }}
                  </a>
                </span>
              </div>
              <div v-if="detail.deliveryCode" class="info-item">
                <span class="info-label">提取码</span>
                <span class="info-value">{{ detail.deliveryCode }}</span>
              </div>
              <div v-if="detail.expressCompany" class="info-item">
                <span class="info-label">快递公司</span>
                <span class="info-value">{{ detail.expressCompany }}</span>
              </div>
              <div v-if="detail.expressNo" class="info-item">
                <span class="info-label">快递单号</span>
                <span class="info-value">{{ detail.expressNo }}</span>
              </div>
              <div v-if="detail.deliveryRemark" class="info-item full">
                <span class="info-label">交付备注</span>
                <span class="info-value">{{ detail.deliveryRemark }}</span>
              </div>
            </div>
          </section>

          <section v-if="review" class="panel block">
            <div class="panel-title">我的评价</div>
            <div class="review-scores">
              <span>拍摄效果 <el-rate :model-value="review.shootScore" disabled size="small" /></span>
              <span>服务态度 <el-rate :model-value="review.serviceScore" disabled size="small" /></span>
            </div>
            <div class="review-content">{{ review.content }}</div>
            <div v-if="review.reply" class="review-reply">
              <span class="text-strong">门店回复：</span>{{ review.reply }}
              <span class="text-muted">（{{ timeText(review.replyTime) }}）</span>
            </div>
            <div class="text-muted review-time">评价于 {{ timeText(review.createTime) }}</div>
          </section>
        </div>

        <aside class="detail-side">
          <section class="panel block">
            <div class="panel-title">订单流转</div>
            <OrderTimeline :logs="logs" />
          </section>
        </aside>
      </div>
    </template>

    <div v-else-if="!loading" class="panel empty-box">订单不存在或无权查看</div>

    <el-dialog v-model="cancelVisible" title="取消预约" width="460px">
      <p class="text-muted dialog-tip">取消后档期会立即释放，确认取消吗？</p>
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
      <el-input v-model="cancelReason" class="reason-input" maxlength="200" placeholder="取消原因（选填）" />
      <template #footer>
        <el-button @click="cancelVisible = false">再想想</el-button>
        <el-button type="danger" :loading="cancelLoading" @click="confirmCancel">确认取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.crumb {
  display: flex;
  gap: 8px;
  font-size: 13px;
  color: var(--ink-500);
  margin-bottom: var(--gap-md);
}

.head-card {
  padding: 18px 22px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--gap-md);
  flex-wrap: wrap;
}

.head-no {
  display: flex;
  align-items: baseline;
  gap: 8px;
  font-size: 12.5px;
}

.no-value {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 15px;
  color: var(--ink-900);
}

.head-status {
  margin-top: 6px;
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12.5px;
}

.head-actions {
  display: flex;
  gap: 10px;
}

.tip-card {
  margin-top: var(--gap-md);
  padding: 12px 18px;
  font-size: 13.5px;
}

.tip-card.danger {
  background: var(--danger-soft);
  border-color: transparent;
  color: var(--danger);
}

.detail-grid {
  margin-top: var(--gap-lg);
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: var(--gap-lg);
  align-items: start;
}

.detail-main {
  display: flex;
  flex-direction: column;
  gap: var(--gap-lg);
  min-width: 0;
}

.block {
  padding: var(--gap-lg);
}

.info-grid {
  margin-top: var(--gap-md);
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px 20px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 3px;
  font-size: 13.5px;
}

.info-item.full {
  grid-column: 1 / -1;
}

.info-label {
  font-size: 12px;
  color: var(--ink-400);
}

.info-value {
  color: var(--ink-800);
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  word-break: break-all;
}

.link {
  color: var(--ink-900);
  text-decoration: underline;
  text-underline-offset: 3px;
}

.review-scores {
  margin-top: 12px;
  display: flex;
  gap: 24px;
  font-size: 13px;
  color: var(--ink-600);
  flex-wrap: wrap;
}

.review-content {
  margin-top: 10px;
  font-size: 14px;
  color: var(--ink-700);
  white-space: pre-wrap;
}

.review-reply {
  margin-top: 10px;
  padding: 10px 12px;
  border-radius: var(--radius-sm);
  background: var(--ink-050);
  font-size: 13px;
  color: var(--ink-600);
}

.review-time {
  margin-top: 8px;
  font-size: 12px;
}

.detail-side {
  position: sticky;
  top: calc(var(--bar-height) + var(--gap-lg));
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

@media (max-width: 1080px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
  .detail-side {
    position: static;
  }
}

@media (max-width: 640px) {
  .info-grid {
    grid-template-columns: 1fr;
  }
}
</style>
