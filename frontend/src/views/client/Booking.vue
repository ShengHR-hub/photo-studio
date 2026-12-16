<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { clientApi, publicApi } from '@/api'
import { dateText, periodLabel, shortTime, slotStateLabel, weekdayLabel, yuan } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const loadingPackages = ref(false)
const loadingCalendar = ref(false)
const loadingSlots = ref(false)
const submitting = ref(false)

const packages = ref([])
const days = ref([])
const slots = ref([])
const photographers = ref([])
const shop = ref({})
const formRef = ref(null)

const selectedDate = ref(route.query.date ? String(route.query.date) : '')
const selectedSlotId = ref(null)
const selectedPeriod = ref(null)
const conflictedSlotId = ref(null)

const form = reactive({
  packageId: route.query.packageId ? Number(route.query.packageId) : null,
  photographerId: null,
  contactName: '',
  contactPhone: '',
  peopleCount: 1,
  customerRemark: '',
  agreeNotice: false
})

const rules = {
  packageId: [{ required: true, message: '请选择套餐', trigger: 'change' }],
  contactName: [
    { required: true, message: '请填写联系人姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '联系人姓名需为 2-20 个字符', trigger: 'blur' }
  ],
  contactPhone: [
    { required: true, message: '请填写联系电话', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的 11 位手机号', trigger: 'blur' }
  ],
  peopleCount: [{ required: true, message: '请填写拍摄人数', trigger: 'change' }],
  agreeNotice: [
    {
      validator: (rule, value, callback) => {
        if (!value) callback(new Error('请先阅读并同意预约须知'))
        else callback()
      },
      trigger: 'change'
    }
  ]
}

const selectedPackage = computed(() => packages.value.find((p) => p.id === form.packageId) || null)
const selectedSlot = computed(() => slots.value.find((s) => s.id === selectedSlotId.value) || null)
const visibleSlots = computed(() =>
  selectedPeriod.value ? slots.value.filter((s) => s.period === selectedPeriod.value) : slots.value
)
const maxPeople = computed(() => (selectedPackage.value && selectedPackage.value.maxPeople) || 1)

async function loadPackages() {
  loadingPackages.value = true
  try {
    const res = await publicApi.packages({ page: 1, size: 60 })
    packages.value = (res.data && res.data.records) || []
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loadingPackages.value = false
  }
}

async function loadCalendar() {
  loadingCalendar.value = true
  try {
    const res = await publicApi.calendar({ photographerId: form.photographerId || undefined })
    days.value = res.data || []
    if (!selectedDate.value) {
      const first = days.value.find((d) => d.bookable && (d.amState === 'AVAILABLE' || d.pmState === 'AVAILABLE'))
      selectedDate.value = first ? first.date : ''
    }
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loadingCalendar.value = false
  }
}

async function loadSlots() {
  if (!selectedDate.value) {
    slots.value = []
    return
  }
  loadingSlots.value = true
  try {
    const res = await publicApi.slots({
      date: selectedDate.value,
      photographerId: form.photographerId || undefined
    })
    slots.value = res.data || []
    if (!slots.value.some((s) => s.id === selectedSlotId.value && s.displayState === 'AVAILABLE')) {
      selectedSlotId.value = null
    }
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loadingSlots.value = false
  }
}

async function loadProfile() {
  try {
    const res = await clientApi.profile()
    const p = res.data || {}
    form.contactName = p.name || ''
    form.contactPhone = p.phone || ''
  } catch {
    /* 档案缺失时留空 */
  }
}

async function loadShop() {
  try {
    const res = await publicApi.shop()
    shop.value = res.data || {}
  } catch {
    shop.value = {}
  }
}

async function loadPhotographers() {
  try {
    const res = await publicApi.photographers()
    photographers.value = res.data || []
  } catch {
    photographers.value = []
  }
}

function pickDate(day) {
  if (!day.bookable) return
  selectedDate.value = day.date
  selectedPeriod.value = null
  conflictedSlotId.value = null
}

function pickPeriod(day, period) {
  if (!day.bookable) return
  const state = period === 'AM' ? day.amState : day.pmState
  const same = selectedDate.value === day.date && selectedPeriod.value === period
  selectedDate.value = day.date
  selectedPeriod.value = state === 'AVAILABLE' && !same ? period : null
  conflictedSlotId.value = null
  const picked = slots.value.find((s) => s.id === selectedSlotId.value)
  if (picked && picked.period !== selectedPeriod.value) selectedSlotId.value = null
}

function pickSlot(slot) {
  if (slot.displayState !== 'AVAILABLE') return
  selectedSlotId.value = slot.id
  conflictedSlotId.value = null
}

function onPhotographerChange() {
  selectedSlotId.value = null
  conflictedSlotId.value = null
  loadCalendar().then(loadSlots)
}

watch(selectedDate, () => {
  selectedSlotId.value = null
  loadSlots()
})

watch(
  () => form.packageId,
  () => {
    if (form.peopleCount > maxPeople.value) form.peopleCount = maxPeople.value
  }
)

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (!selectedSlotId.value) {
    ElMessage.warning('请选择拍摄档期')
    return
  }
  submitting.value = true
  conflictedSlotId.value = null
  try {
    const res = await clientApi.submitBooking({
      packageId: form.packageId,
      slotId: selectedSlotId.value,
      contactName: form.contactName.trim(),
      contactPhone: form.contactPhone.trim(),
      peopleCount: form.peopleCount,
      customerRemark: form.customerRemark.trim() || undefined,
      agreeNotice: true
    })
    ElMessage.success('预约已提交，等待门店审核')
    router.push(`/app/booking/result/${res.data.orderNo}`)
  } catch (err) {
    // 档期被抢走时刷新列表并高亮同日其他空闲档期；其余错误由拦截器提示
    if (err && err.code === 40901) conflictedSlotId.value = selectedSlotId.value
    await loadSlots()
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadPackages(), loadPhotographers(), loadShop(), loadProfile()])
  await loadCalendar()
  await loadSlots()
})
</script>

<template>
  <div class="page booking-page">
    <div class="page-head">
      <div>
        <h1 class="page-title">在线预约</h1>
        <p class="page-desc">
          可预约范围：明天起 {{ shop.bookableDays || 30 }} 天内；提交后由门店审核确认
        </p>
      </div>
    </div>

    <div class="booking-layout">
      <div class="booking-main">
        <section class="panel step">
          <div class="step-head">
            <span class="step-no">1</span>
            <span class="step-title">选择套餐</span>
          </div>
          <el-select
            v-model="form.packageId"
            placeholder="请选择套餐"
            filterable
            class="full-select"
            :loading="loadingPackages"
          >
            <el-option
              v-for="p in packages"
              :key="p.id"
              :label="`${p.name}（¥${yuan(p.price)}）`"
              :value="p.id"
            />
          </el-select>
          <div v-if="selectedPackage" class="pkg-brief">
            <div class="photo-box ratio-4x3 brief-cover">
              <img v-if="selectedPackage.cover" :src="selectedPackage.cover" :alt="selectedPackage.name" />
            </div>
            <div class="brief-info">
              <div class="brief-name">{{ selectedPackage.name }}</div>
              <div class="text-muted">
                {{ selectedPackage.durationDesc || '时长待定' }} · 最多 {{ selectedPackage.maxPeople || 1 }} 人 ·
                精修 {{ selectedPackage.retouchCount || 0 }} 张
              </div>
              <div class="brief-price">
                <span class="price">{{ yuan(selectedPackage.price) }}</span>
                <span class="text-muted">定金 {{ yuan(selectedPackage.deposit) }}</span>
              </div>
            </div>
          </div>
        </section>

        <section class="panel step">
          <div class="step-head">
            <span class="step-no">2</span>
            <span class="step-title">选择拍摄日期</span>
            <el-select
              v-model="form.photographerId"
              placeholder="全部摄影师"
              clearable
              class="ph-select"
              @change="onPhotographerChange"
            >
              <el-option v-for="p in photographers" :key="p.id" :label="p.name" :value="p.id" />
            </el-select>
          </div>

          <div v-loading="loadingCalendar" class="cal-grid">
            <div v-for="d in days" :key="d.date" class="cal-cell-wrap">
              <button
                class="cal-cell"
                :class="{ active: selectedDate === d.date, disabled: !d.bookable }"
                @click="pickDate(d)"
              >
                <div class="cal-date">{{ dateText(d.date).slice(5) }}</div>
                <div class="cal-week text-muted">{{ weekdayLabel(d.weekday) }}</div>
                <div
                  class="slot-chip"
                  :class="[
                    `state-${d.amState}`,
                    {
                      'is-disabled': d.amState !== 'AVAILABLE',
                      'is-selected': selectedDate === d.date && selectedPeriod === 'AM'
                    }
                  ]"
                  @click.stop="pickPeriod(d, 'AM')"
                >
                  上午<template v-if="d.amState === 'AVAILABLE'"> · {{ d.amAvailable }}</template>
                </div>
                <div
                  class="slot-chip"
                  :class="[
                    `state-${d.pmState}`,
                    {
                      'is-disabled': d.pmState !== 'AVAILABLE',
                      'is-selected': selectedDate === d.date && selectedPeriod === 'PM'
                    }
                  ]"
                  @click.stop="pickPeriod(d, 'PM')"
                >
                  下午<template v-if="d.pmState === 'AVAILABLE'"> · {{ d.pmAvailable }}</template>
                </div>
              </button>
            </div>
          </div>
          <div class="legend">
            <span class="slot-chip state-AVAILABLE is-disabled">可预约</span>
            <span class="slot-chip state-FULL is-disabled">已约满</span>
            <span class="slot-chip state-CLOSED is-disabled">已关闭</span>
          </div>
        </section>

        <section class="panel step">
          <div class="step-head">
            <span class="step-no">3</span>
            <span class="step-title">选择档期</span>
            <span class="text-muted step-sub">
              {{
                selectedDate
                  ? dateText(selectedDate) + (selectedPeriod ? ' · ' + periodLabel(selectedPeriod) : '')
                  : '请先选择日期'
              }}
            </span>
          </div>
          <div v-loading="loadingSlots">
            <div v-if="!selectedDate" class="empty-box">请先在上方选择拍摄日期</div>
            <div v-else-if="!visibleSlots.length" class="empty-box">
              {{ selectedPeriod ? '该时段暂无可预约档期' : '该日期暂无可预约档期' }}
            </div>
            <div v-else class="slot-list-wrap">
              <div v-if="conflictedSlotId" class="conflict-tip">
                该时段刚刚被预约，请重新选择；已高亮本日其他空闲档期
              </div>
              <div class="slot-list">
                <button
                  v-for="s in visibleSlots"
                  :key="s.id"
                  class="slot-card"
                  :class="{
                    selected: selectedSlotId === s.id,
                    disabled: s.displayState !== 'AVAILABLE',
                    recommend: !!conflictedSlotId && s.displayState === 'AVAILABLE'
                  }"
                  @click="pickSlot(s)"
                >
                  <div class="slot-card-top">
                    <span class="slot-period">{{ periodLabel(s.period) }}</span>
                    <span class="slot-time text-muted">{{ shortTime(s.startTime) }}–{{ shortTime(s.endTime) }}</span>
                  </div>
                  <div class="slot-ph">{{ s.photographerName }}</div>
                  <div class="slot-state">
                    <span class="slot-chip" :class="`state-${s.displayState}`">{{ slotStateLabel(s.displayState) }}</span>
                  </div>
                </button>
              </div>
            </div>
          </div>
        </section>

        <section class="panel step">
          <div class="step-head">
            <span class="step-no">4</span>
            <span class="step-title">填写预约信息</span>
          </div>
          <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
            <div class="form-grid">
              <el-form-item label="联系人姓名" prop="contactName">
                <el-input v-model="form.contactName" maxlength="20" placeholder="请填写联系人姓名" />
              </el-form-item>
              <el-form-item label="联系电话" prop="contactPhone">
                <el-input v-model="form.contactPhone" maxlength="11" placeholder="11 位手机号" />
              </el-form-item>
              <el-form-item label="拍摄人数" prop="peopleCount">
                <el-input-number v-model="form.peopleCount" :min="1" :max="Math.max(1, maxPeople)" />
                <span class="text-muted people-tip">最多 {{ maxPeople }} 人</span>
              </el-form-item>
              <el-form-item label="备注（选填）" prop="customerRemark">
                <el-input
                  v-model="form.customerRemark"
                  type="textarea"
                  :rows="2"
                  maxlength="200"
                  show-word-limit
                  placeholder="拍摄偏好、特殊需求等"
                />
              </el-form-item>
            </div>
            <el-form-item prop="agreeNotice">
              <el-checkbox v-model="form.agreeNotice">
                我已阅读并同意预约须知（拍摄前 {{ shop.cancelLimitHours || 48 }} 小时以上可取消）
              </el-checkbox>
            </el-form-item>
          </el-form>
        </section>
      </div>

      <aside class="booking-side">
        <div class="panel summary">
          <div class="panel-title">预约信息</div>
          <div class="sum-row">
            <span class="sum-label">套餐</span>
            <span class="sum-value">{{ selectedPackage ? selectedPackage.name : '未选择' }}</span>
          </div>
          <div class="sum-row">
            <span class="sum-label">拍摄日期</span>
            <span class="sum-value">{{ selectedDate ? dateText(selectedDate) : '未选择' }}</span>
          </div>
          <div class="sum-row">
            <span class="sum-label">档期</span>
            <span class="sum-value">
              <template v-if="selectedSlot">
                {{ periodLabel(selectedSlot.period) }} {{ shortTime(selectedSlot.startTime) }}–{{ shortTime(selectedSlot.endTime) }}
              </template>
              <template v-else>未选择</template>
            </span>
          </div>
          <div class="sum-row">
            <span class="sum-label">摄影师</span>
            <span class="sum-value">{{ selectedSlot ? selectedSlot.photographerName : '-' }}</span>
          </div>
          <div class="sum-row">
            <span class="sum-label">人数</span>
            <span class="sum-value">{{ form.peopleCount }} 人</span>
          </div>
          <div class="sum-total">
            <span>套餐价</span>
            <span class="price">{{ selectedPackage ? yuan(selectedPackage.price) : '-' }}</span>
          </div>
          <div class="sum-row">
            <span class="sum-label">定金</span>
            <span class="sum-value">{{ selectedPackage ? yuan(selectedPackage.deposit) : '-' }}</span>
          </div>
          <el-button
            type="primary"
            class="accent-btn submit-btn"
            size="large"
            :loading="submitting"
            @click="submit"
          >
            提交预约
          </el-button>
          <p class="text-muted sum-tip">
            同一时间最多 {{ shop.maxActiveOrders || 3 }} 个进行中的预约；提交后档期会为你锁定，等待门店审核。
          </p>
        </div>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.booking-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: var(--gap-lg);
  align-items: start;
}

.booking-main {
  display: flex;
  flex-direction: column;
  gap: var(--gap-lg);
  min-width: 0;
}

.step {
  padding: var(--gap-lg);
}

.step-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: var(--gap-md);
}

.step-no {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: var(--ink-900);
  color: #fff;
  font-size: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.step-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-900);
}

.step-sub {
  font-size: 12.5px;
}

.ph-select {
  margin-left: auto;
  width: 170px;
}

.full-select {
  width: 100%;
}

.pkg-brief {
  margin-top: 14px;
  display: flex;
  gap: 14px;
  padding: 12px;
  border-radius: var(--radius-md);
  background: var(--ink-050);
}

.brief-cover {
  width: 120px;
  flex-shrink: 0;
}

.brief-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 13px;
}

.brief-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-900);
}

.brief-price {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-top: 2px;
}

.cal-grid {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 8px;
}

.cal-cell {
  width: 100%;
  padding: 10px 6px;
  border-radius: var(--radius-md);
  border: 1px solid var(--card-border);
  background: var(--white);
  cursor: pointer;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  font-family: inherit;
  transition: border-color 0.15s, box-shadow 0.15s;
}

.cal-cell:hover:not(.disabled):not(.active) {
  border-color: var(--card-border-strong);
}

.cal-cell.active {
  border-color: var(--accent);
  box-shadow: 0 0 0 2px var(--accent-soft);
}

.cal-cell.disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.cal-date {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-900);
}

.cal-week {
  font-size: 11px;
}

.cal-cell .slot-chip {
  width: 100%;
  min-height: 24px;
  font-size: 11px;
  padding: 2px 4px;
  cursor: inherit;
}

.cal-cell .slot-chip:not(.is-disabled):hover {
  border-color: var(--accent-border);
}

.cal-cell .slot-chip.is-disabled {
  cursor: not-allowed;
}

.legend {
  margin-top: 12px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.legend .slot-chip {
  cursor: default;
}

.slot-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 12px;
}

.conflict-tip {
  margin-bottom: 12px;
  padding: 8px 12px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--accent-border);
  background: var(--accent-soft);
  font-size: 13px;
  color: var(--accent);
}

.slot-card {
  text-align: left;
  padding: 14px 16px;
  border-radius: var(--radius-md);
  border: 1px solid var(--card-border);
  background: var(--white);
  cursor: pointer;
  font-family: inherit;
  display: flex;
  flex-direction: column;
  gap: 6px;
  transition: border-color 0.15s, box-shadow 0.15s;
}

.slot-card:hover:not(.disabled):not(.selected):not(.recommend) {
  border-color: var(--card-border-strong);
}

.slot-card.selected {
  border-color: var(--accent);
  box-shadow: 0 0 0 2px var(--accent-soft);
}

.slot-card.recommend {
  border-style: dashed;
  border-color: var(--accent);
  background: var(--accent-soft);
}

.slot-card.disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

.slot-card-top {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.slot-period {
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-900);
}

.slot-time {
  font-size: 12px;
}

.slot-ph {
  font-size: 13px;
  color: var(--ink-700);
}

.people-tip {
  margin-left: 10px;
  font-size: 12px;
}

.booking-side {
  position: sticky;
  top: calc(var(--bar-height) + var(--gap-lg));
}

.summary {
  padding: var(--gap-lg);
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.sum-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 13px;
}

.sum-label {
  color: var(--ink-400);
  flex-shrink: 0;
}

.sum-value {
  color: var(--ink-800);
  text-align: right;
}

.sum-total {
  margin-top: 6px;
  padding-top: 12px;
  border-top: 1px solid var(--ink-100);
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  font-size: 14px;
}

.submit-btn {
  margin-top: 8px;
  width: 100%;
  height: 44px;
  font-size: 15px;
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

.sum-tip {
  margin: 0;
  font-size: 12px;
  line-height: 1.7;
}

@media (max-width: 1080px) {
  .booking-layout {
    grid-template-columns: 1fr;
  }
  .booking-side {
    position: static;
  }
}

@media (max-width: 720px) {
  .cal-grid {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}
</style>
