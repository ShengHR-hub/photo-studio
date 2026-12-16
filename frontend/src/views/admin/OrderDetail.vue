<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import StatusTag from '@/components/StatusTag.vue'
import OrderTimeline from '@/components/OrderTimeline.vue'
import {
  ACTION_LABEL,
  CANCEL_REASONS,
  CHANNELS,
  DEPOSIT_STATUS,
  DEPOSIT_LABEL,
  REJECT_REASONS,
  dateText,
  periodLabel,
  periodTime,
  shortTime,
  timeText,
  yuan
} from '@/utils/format'

const route = useRoute()

const loading = ref(true)
const detail = ref(null)
const actionLoading = ref(false)
const dialog = ref('')
const dialogVisible = ref(false)

const order = computed(() => (detail.value && detail.value.order) || null)
const logs = computed(() => (detail.value && detail.value.logs) || [])
const review = computed(() => (detail.value && detail.value.review) || null)
const notes = computed(() => (detail.value && detail.value.customerNotes) || [])
const actions = computed(() => (order.value && order.value.actions) || [])

const form = reactive({
  remark: '',
  reason: '',
  selectedCount: 0,
  extraCount: 0,
  extraFeeDesc: '',
  deliveryType: '网盘',
  deliveryLink: '',
  deliveryCode: '',
  expressCompany: '',
  expressNo: '',
  deliveryRemark: '',
  depositStatus: 0,
  depositAmount: 0,
  depositRemark: '',
  slotId: null
})

const slotOptions = ref([])
const slotLoading = ref(false)
const photographers = ref([])
const slotFilter = reactive({ date: '', photographerId: null })

const noteVisible = ref(false)
const noteForm = reactive({ channel: 1, content: '' })
const noteLoading = ref(false)

const primaryActions = computed(() => actions.value.filter((a) => a !== 'deposit'))

async function load() {
  loading.value = true
  try {
    const res = await adminApi.orderDetail(route.params.id)
    detail.value = res.data
  } catch {
    detail.value = null
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.remark = ''
  form.reason = ''
  form.selectedCount = 0
  form.extraCount = 0
  form.extraFeeDesc = ''
  form.deliveryType = '网盘'
  form.deliveryLink = ''
  form.deliveryCode = ''
  form.expressCompany = ''
  form.expressNo = ''
  form.deliveryRemark = ''
  form.depositStatus = order.value ? order.value.depositStatus || 0 : 0
  form.depositAmount = order.value && order.value.depositAmount ? Number(order.value.depositAmount) : 0
  form.depositRemark = detail.value && detail.value.depositRemark ? detail.value.depositRemark : ''
  form.slotId = null
}

async function openDialog(name) {
  resetForm()
  dialog.value = name
  dialogVisible.value = true
  if (name === 'reschedule') {
    await loadSlots()
  }
}

async function loadSlots() {
  slotLoading.value = true
  try {
    const res = await adminApi.slotPage({
      from: slotFilter.date || undefined,
      to: slotFilter.date || undefined,
      photographerId: slotFilter.photographerId || undefined,
      status: 0,
      page: 1,
      size: 200
    })
    slotOptions.value = ((res.data && res.data.records) || []).filter(
      (s) => s.displayState === 'AVAILABLE' && s.id !== (order.value && order.value.slotId)
    )
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    slotLoading.value = false
  }
}

const dialogTitle = computed(() => {
  const map = {
    approve: '审核通过',
    reject: '驳回预约',
    cancel: '取消订单',
    reschedule: '改期',
    shoot: '标记已拍摄',
    select: '登记选片',
    deliver: '登记交付',
    deposit: '定金登记'
  }
  return map[dialog.value] || ''
})

async function submitDialog() {
  if (!order.value) return
  actionLoading.value = true
  try {
    const id = order.value.id
    switch (dialog.value) {
      case 'approve':
        await adminApi.approve(id, { remark: form.remark.trim() || undefined })
        break
      case 'reject':
        if (form.reason.trim().length < 5) {
          ElMessage.warning('驳回原因需为 5-200 字')
          return
        }
        await adminApi.reject(id, { reason: form.reason.trim() })
        break
      case 'cancel':
        if (!form.reason.trim()) {
          ElMessage.warning('请填写取消原因')
          return
        }
        await adminApi.cancel(id, { reason: form.reason.trim() })
        break
      case 'shoot':
        await adminApi.shoot(id, { remark: form.remark.trim() || undefined })
        break
      case 'select':
        await adminApi.select(id, {
          selectedCount: form.selectedCount,
          extraCount: form.extraCount,
          extraFeeDesc: form.extraFeeDesc.trim() || undefined
        })
        break
      case 'deliver':
        await adminApi.deliver(id, {
          deliveryType: form.deliveryType,
          deliveryLink: form.deliveryLink.trim() || undefined,
          deliveryCode: form.deliveryCode.trim() || undefined,
          expressCompany: form.expressCompany.trim() || undefined,
          expressNo: form.expressNo.trim() || undefined,
          deliveryRemark: form.deliveryRemark.trim() || undefined
        })
        break
      case 'deposit':
        await adminApi.deposit(id, {
          depositStatus: form.depositStatus,
          depositAmount: Number(form.depositAmount) || 0,
          depositRemark: form.depositRemark.trim() || undefined
        })
        break
      case 'reschedule':
        if (!form.slotId) {
          ElMessage.warning('请选择新档期')
          return
        }
        await adminApi.reschedule(id, { slotId: form.slotId, remark: form.remark.trim() || undefined })
        break
      default:
        return
    }
    ElMessage.success(`${dialogTitle.value}成功`)
    dialogVisible.value = false
    await load()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    actionLoading.value = false
  }
}

async function submitNote() {
  if (noteForm.content.trim().length < 5) {
    ElMessage.warning('沟通内容需为 5-500 字')
    return
  }
  noteLoading.value = true
  try {
    await adminApi.noteCreate(order.value.profileId, {
      channel: noteForm.channel,
      content: noteForm.content.trim(),
      orderId: order.value.id
    })
    ElMessage.success('沟通记录已添加')
    noteVisible.value = false
    noteForm.content = ''
    await load()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    noteLoading.value = false
  }
}

async function removeNote(note) {
  const ok = await ElMessageBox.confirm('确认删除这条沟通记录吗？', '删除', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  }).catch(() => false)
  if (!ok) return
  try {
    await adminApi.noteDelete(note.id)
    ElMessage.success('已删除')
    load()
  } catch {
    /* 提示由拦截器处理 */
  }
}

async function loadPhotographers() {
  try {
    const res = await adminApi.photographerList()
    photographers.value = res.data || []
  } catch {
    photographers.value = []
  }
}

onMounted(() => {
  loadPhotographers()
  load()
})
watch(() => route.params.id, load)
</script>

<template>
  <div v-loading="loading" class="order-detail">
    <template v-if="order">
      <div class="crumb">
        <router-link to="/admin/orders">订单管理</router-link>
        <span>/</span>
        <span class="text-strong">{{ order.orderNo }}</span>
      </div>

      <div class="panel head-card">
        <div>
          <div class="head-no">
            <span class="text-muted">订单号</span>
            <span class="no-value">{{ order.orderNo }}</span>
          </div>
          <div class="head-status">
            <StatusTag :status="order.status" :label="order.statusLabel" />
            <span class="text-muted">下单于 {{ timeText(order.createTime) }}</span>
            <span v-if="detail.auditByName" class="text-muted">
              审核：{{ detail.auditByName }}（{{ timeText(detail.auditTime) }}）
            </span>
          </div>
        </div>
        <div class="head-actions">
          <el-button
            v-for="a in primaryActions"
            :key="a"
            :type="a === 'approve' ? 'primary' : 'default'"
            :class="{ 'accent-btn': a === 'approve' }"
            @click="openDialog(a)"
          >
            {{ ACTION_LABEL[a] || a }}
          </el-button>
          <el-button v-if="actions.includes('deposit')" @click="openDialog('deposit')">定金登记</el-button>
        </div>
      </div>

      <div class="detail-grid">
        <div class="detail-main">
          <section class="panel block">
            <div class="panel-title">订单信息</div>
            <div class="info-grid">
              <div class="info-item"><span class="info-label">套餐</span><span class="info-value">{{ order.pkgName }}</span></div>
              <div class="info-item"><span class="info-label">类型</span><span class="info-value">{{ order.pkgCategory }}</span></div>
              <div class="info-item"><span class="info-label">拍摄日期</span><span class="info-value">{{ dateText(order.shootDate) }}</span></div>
              <div class="info-item">
                <span class="info-label">时段</span>
                <span class="info-value">{{ periodLabel(order.period) }} {{ order.startTime ? shortTime(order.startTime) : periodTime(order.period) }}</span>
              </div>
              <div class="info-item"><span class="info-label">摄影师</span><span class="info-value">{{ order.photographerName || '待安排' }}</span></div>
              <div class="info-item"><span class="info-label">拍摄人数</span><span class="info-value">{{ order.peopleCount }} 人</span></div>
              <div class="info-item"><span class="info-label">联系人</span><span class="info-value">{{ order.contactName }} {{ order.contactPhone }}</span></div>
              <div class="info-item">
                <span class="info-label">套餐价 / 定金</span>
                <span class="info-value">
                  <span class="price">{{ yuan(order.pkgPrice) }}</span>
                  <span class="text-muted">定金 {{ yuan(order.pkgDeposit) }}</span>
                </span>
              </div>
              <div class="info-item">
                <span class="info-label">定金状态</span>
                <span class="info-value">
                  <span class="badge" :class="order.depositStatus === 1 ? 'badge-ok' : ''">
                    {{ DEPOSIT_LABEL[order.depositStatus] || '未收' }}
                  </span>
                  <span v-if="order.depositAmount" class="text-muted">实收 {{ yuan(order.depositAmount) }}</span>
                </span>
              </div>
              <div class="info-item"><span class="info-label">审核备注</span><span class="info-value">{{ detail.auditRemark || '-' }}</span></div>
              <div class="info-item full"><span class="info-label">客户备注</span><span class="info-value">{{ order.customerRemark || '无' }}</span></div>
              <div v-if="detail.depositRemark" class="info-item full">
                <span class="info-label">定金备注</span>
                <span class="info-value">{{ detail.depositRemark }}</span>
              </div>
              <div v-if="order.rejectReason" class="info-item full">
                <span class="info-label">驳回原因</span>
                <span class="info-value danger-text">{{ order.rejectReason }}</span>
              </div>
              <div v-if="order.cancelReason" class="info-item full">
                <span class="info-label">取消原因</span>
                <span class="info-value">{{ order.cancelReason }}（{{ timeText(order.cancelTime) }}）</span>
              </div>
            </div>
          </section>

          <section v-if="detail.selectedCount || detail.extraCount" class="panel block">
            <div class="panel-title">选片信息</div>
            <div class="info-grid">
              <div class="info-item"><span class="info-label">选片张数</span><span class="info-value">{{ detail.selectedCount || 0 }} 张</span></div>
              <div class="info-item"><span class="info-label">加选张数</span><span class="info-value">{{ detail.extraCount || 0 }} 张</span></div>
              <div class="info-item full"><span class="info-label">加选费用说明</span><span class="info-value">{{ detail.extraFeeDesc || '无' }}</span></div>
            </div>
          </section>

          <section v-if="order.deliveryType" class="panel block">
            <div class="panel-title">交付信息</div>
            <div class="info-grid">
              <div class="info-item"><span class="info-label">交付方式</span><span class="info-value">{{ order.deliveryType }}</span></div>
              <div class="info-item"><span class="info-label">交付时间</span><span class="info-value">{{ timeText(order.deliveryTime) }}</span></div>
              <div v-if="detail.deliveryLink" class="info-item full">
                <span class="info-label">网盘链接</span>
                <span class="info-value">
                  <a :href="detail.deliveryLink" target="_blank" rel="noopener noreferrer" class="link">{{ detail.deliveryLink }}</a>
                </span>
              </div>
              <div v-if="detail.deliveryCode" class="info-item"><span class="info-label">提取码</span><span class="info-value">{{ detail.deliveryCode }}</span></div>
              <div v-if="detail.expressCompany" class="info-item"><span class="info-label">快递公司</span><span class="info-value">{{ detail.expressCompany }}</span></div>
              <div v-if="detail.expressNo" class="info-item"><span class="info-label">快递单号</span><span class="info-value">{{ detail.expressNo }}</span></div>
              <div v-if="detail.deliveryRemark" class="info-item full"><span class="info-label">交付备注</span><span class="info-value">{{ detail.deliveryRemark }}</span></div>
            </div>
          </section>

          <section v-if="review" class="panel block">
            <div class="panel-title">客户评价</div>
            <div class="review-scores">
              <span>拍摄效果 <el-rate :model-value="review.shootScore" disabled size="small" /></span>
              <span>服务态度 <el-rate :model-value="review.serviceScore" disabled size="small" /></span>
              <span v-if="review.isVisible === 0" class="badge badge-danger">已隐藏</span>
            </div>
            <div class="review-content">{{ review.content }}</div>
            <div v-if="review.reply" class="review-reply">
              <span class="text-strong">回复：</span>{{ review.reply }}
              <span class="text-muted">（{{ timeText(review.replyTime) }}）</span>
            </div>
          </section>

          <section class="panel block">
            <div class="panel-head">
              <div class="panel-title">客户档案</div>
              <el-button size="small" @click="noteVisible = true">添加沟通记录</el-button>
            </div>
            <div class="info-grid">
              <div class="info-item"><span class="info-label">历史订单数</span><span class="info-value">{{ detail.customerOrderCount || 0 }} 单</span></div>
              <div class="info-item"><span class="info-label">风格偏好</span><span class="info-value">{{ detail.customerStyleTags || '-' }}</span></div>
              <div class="info-item full"><span class="info-label">特殊说明</span><span class="info-value">{{ detail.customerSpecialNote || '-' }}</span></div>
            </div>
            <div v-if="notes.length" class="note-list">
              <div v-for="n in notes" :key="n.id" class="note-item">
                <div class="note-head">
                  <span class="badge">{{ n.channelLabel || n.channel }}</span>
                  <span class="text-muted">{{ n.adminName }} · {{ timeText(n.createTime) }}</span>
                  <button class="note-del" @click="removeNote(n)">删除</button>
                </div>
                <div class="note-content">{{ n.content }}</div>
              </div>
            </div>
          </section>
        </div>

        <aside class="detail-side">
          <section class="panel block">
            <div class="panel-title">流转记录</div>
            <OrderTimeline :logs="logs" />
          </section>
        </aside>
      </div>
    </template>

    <div v-else-if="!loading" class="panel empty-box">订单不存在</div>

    <!-- 操作弹窗 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="520px">
      <el-form :model="form" label-position="top">
        <template v-if="dialog === 'approve' || dialog === 'shoot'">
          <el-form-item label="备注（选填）">
            <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="200" show-word-limit />
          </el-form-item>
        </template>

        <template v-else-if="dialog === 'reject'">
          <div class="reason-chips">
            <button
              v-for="r in REJECT_REASONS"
              :key="r"
              class="chip"
              :class="{ active: form.reason === r }"
              @click="form.reason = r"
            >
              {{ r }}
            </button>
          </div>
          <el-form-item label="驳回原因（5-200 字）" class="mt">
            <el-input v-model="form.reason" type="textarea" :rows="3" maxlength="200" show-word-limit />
          </el-form-item>
        </template>

        <template v-else-if="dialog === 'cancel'">
          <div class="reason-chips">
            <button
              v-for="r in CANCEL_REASONS"
              :key="r"
              class="chip"
              :class="{ active: form.reason === r }"
              @click="form.reason = r"
            >
              {{ r }}
            </button>
          </div>
          <el-form-item label="取消原因" class="mt">
            <el-input v-model="form.reason" type="textarea" :rows="3" maxlength="200" show-word-limit />
          </el-form-item>
        </template>

        <template v-else-if="dialog === 'select'">
          <div class="form-grid">
            <el-form-item label="选片张数">
              <el-input-number v-model="form.selectedCount" :min="0" :max="2000" />
            </el-form-item>
            <el-form-item label="加选张数">
              <el-input-number v-model="form.extraCount" :min="0" :max="2000" />
            </el-form-item>
          </div>
          <el-form-item label="加选费用说明（选填）">
            <el-input v-model="form.extraFeeDesc" maxlength="100" />
          </el-form-item>
        </template>

        <template v-else-if="dialog === 'deliver'">
          <el-form-item label="交付方式">
            <el-radio-group v-model="form.deliveryType">
              <el-radio value="网盘">网盘</el-radio>
              <el-radio value="到店领取">到店领取</el-radio>
              <el-radio value="快递">快递</el-radio>
            </el-radio-group>
          </el-form-item>
          <template v-if="form.deliveryType === '网盘'">
            <el-form-item label="网盘链接（需以 http:// 或 https:// 开头）">
              <el-input v-model="form.deliveryLink" maxlength="255" placeholder="https://" />
            </el-form-item>
            <el-form-item label="提取码（选填）">
              <el-input v-model="form.deliveryCode" maxlength="10" />
            </el-form-item>
          </template>
          <template v-else-if="form.deliveryType === '快递'">
            <div class="form-grid">
              <el-form-item label="快递公司">
                <el-input v-model="form.expressCompany" maxlength="30" placeholder="顺丰 / 中通…" />
              </el-form-item>
              <el-form-item label="快递单号">
                <el-input v-model="form.expressNo" maxlength="30" />
              </el-form-item>
            </div>
          </template>
          <el-form-item label="交付备注（选填）">
            <el-input v-model="form.deliveryRemark" type="textarea" :rows="2" maxlength="200" show-word-limit />
          </el-form-item>
        </template>

        <template v-else-if="dialog === 'deposit'">
          <div class="form-grid">
            <el-form-item label="定金状态">
              <el-select v-model="form.depositStatus" class="full">
                <el-option v-for="d in DEPOSIT_STATUS" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="定金金额">
              <el-input-number v-model="form.depositAmount" :min="0" :precision="2" :step="50" class="full" />
            </el-form-item>
          </div>
          <el-form-item label="定金备注（选填）">
            <el-input v-model="form.depositRemark" maxlength="100" />
          </el-form-item>
          <p class="text-muted tip">状态为「已收 / 已退」时必须填写金额，且不能超过订单金额 {{ yuan(order && order.pkgPrice) }}。</p>
        </template>

        <template v-else-if="dialog === 'reschedule'">
          <div class="form-grid">
            <el-form-item label="按日期筛选">
              <el-date-picker
                v-model="slotFilter.date"
                type="date"
                value-format="YYYY-MM-DD"
                clearable
                class="full"
                @change="loadSlots"
              />
            </el-form-item>
            <el-form-item label="按摄影师筛选">
              <el-select v-model="slotFilter.photographerId" clearable placeholder="全部" class="full" @change="loadSlots">
                <el-option v-for="p in photographers" :key="p.id" :label="p.name" :value="p.id" />
              </el-select>
            </el-form-item>
          </div>
          <el-form-item label="新档期">
            <el-select v-model="form.slotId" filterable placeholder="请选择可用档期" class="full" :loading="slotLoading">
              <el-option
                v-for="s in slotOptions"
                :key="s.id"
                :label="`${dateText(s.shootDate)} ${periodLabel(s.period)} ${shortTime(s.startTime)}-${shortTime(s.endTime)} · ${s.photographerName}`"
                :value="s.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="改期说明（选填）">
            <el-input v-model="form.remark" maxlength="200" />
          </el-form-item>
          <p class="text-muted tip">改期会占用新档期并释放原档期，客户会收到站内消息通知。</p>
        </template>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" class="accent-btn" :loading="actionLoading" @click="submitDialog">确认</el-button>
      </template>
    </el-dialog>

    <!-- 添加沟通记录 -->
    <el-dialog v-model="noteVisible" title="添加沟通记录" width="460px">
      <el-form :model="noteForm" label-position="top">
        <el-form-item label="沟通方式">
          <el-radio-group v-model="noteForm.channel">
            <el-radio v-for="c in CHANNELS" :key="c.value" :value="c.value">{{ c.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="沟通内容（5-500 字）">
          <el-input v-model="noteForm.content" type="textarea" :rows="4" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="noteVisible = false">取消</el-button>
        <el-button type="primary" class="accent-btn" :loading="noteLoading" @click="submitNote">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.order-detail {
  min-height: 300px;
}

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
  flex-wrap: wrap;
  font-size: 12.5px;
}

.head-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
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

.danger-text {
  color: var(--danger);
}

.link {
  color: var(--ink-900);
  text-decoration: underline;
  text-underline-offset: 3px;
}

.review-scores {
  margin-top: 12px;
  display: flex;
  align-items: center;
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

.note-list {
  margin-top: var(--gap-md);
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.note-item {
  padding: 10px 12px;
  border-radius: var(--radius-sm);
  background: var(--ink-050);
}

.note-head {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
}

.note-del {
  margin-left: auto;
  border: none;
  background: none;
  color: var(--ink-400);
  cursor: pointer;
  font-size: 12px;
  font-family: inherit;
}

.note-del:hover {
  color: var(--danger);
}

.note-content {
  margin-top: 6px;
  font-size: 13px;
  color: var(--ink-700);
  white-space: pre-wrap;
}

.detail-side {
  position: sticky;
  top: calc(var(--bar-height) + var(--gap-lg));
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

.mt {
  margin-top: 12px;
}

.full {
  width: 100%;
}

.tip {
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

@media (max-width: 1180px) {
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
