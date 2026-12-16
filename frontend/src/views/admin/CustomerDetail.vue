<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import { authStore } from '@/stores/auth'
import StatusTag from '@/components/StatusTag.vue'
import { CHANNELS, STYLE_TAGS, dateText, timeText, yuan } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const profileId = computed(() => Number(route.params.id))
const currentAdminId = computed(() => (authStore.state.user || {}).id)

const loading = ref(false)
const saving = ref(false)
const tab = ref('orders')

const profile = ref(null)
const orders = ref([])
const notes = ref([])
const reviews = ref([])

const form = reactive({
  name: '',
  phone: '',
  gender: 0,
  wechat: '',
  styleTags: [],
  shootTypes: '',
  specialNote: ''
})

const noteForm = reactive({ channel: 1, orderId: null, content: '' })
const noteSaving = ref(false)

function fillForm(p) {
  form.name = p.name || ''
  form.phone = p.phone || ''
  form.gender = p.gender === null || p.gender === undefined ? 0 : p.gender
  form.wechat = p.wechat || ''
  form.styleTags = String(p.styleTags || '')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
  form.shootTypes = p.shootTypes || ''
  form.specialNote = p.specialNote || ''
}

async function load() {
  loading.value = true
  try {
    const res = await adminApi.customerDetail(profileId.value)
    const d = res.data || {}
    profile.value = d.profile || null
    orders.value = d.orders || []
    notes.value = d.notes || []
    reviews.value = d.reviews || []
    if (profile.value) fillForm(profile.value)
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loading.value = false
  }
}

async function saveProfile() {
  if (form.name.trim().length < 2 || form.name.trim().length > 20) {
    ElMessage.warning('姓名需为 2-20 个字符')
    return
  }
  if (!/^1[3-9]\d{9}$/.test(form.phone.trim())) {
    ElMessage.warning('请输入正确的 11 位手机号')
    return
  }
  saving.value = true
  try {
    await adminApi.customerUpdate(profileId.value, {
      name: form.name.trim(),
      phone: form.phone.trim(),
      gender: form.gender,
      wechat: form.wechat.trim() || undefined,
      styleTags: form.styleTags.join(',') || undefined,
      shootTypes: form.shootTypes.trim() || undefined,
      specialNote: form.specialNote.trim() || undefined
    })
    ElMessage.success('档案已保存')
    load()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    saving.value = false
  }
}

async function addNote() {
  const content = noteForm.content.trim()
  if (content.length < 5 || content.length > 500) {
    ElMessage.warning('沟通内容需为 5-500 字')
    return
  }
  noteSaving.value = true
  try {
    await adminApi.noteCreate(profileId.value, {
      channel: noteForm.channel,
      orderId: noteForm.orderId || undefined,
      content
    })
    ElMessage.success('沟通记录已添加')
    noteForm.content = ''
    noteForm.orderId = null
    load()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    noteSaving.value = false
  }
}

async function removeNote(note) {
  const ok = await ElMessageBox.confirm('确认删除这条沟通记录吗？', '删除沟通记录', {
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
    /* 只能删除本人添加的记录，提示由拦截器处理 */
  }
}

onMounted(load)
watch(() => route.params.id, load)
</script>

<template>
  <div v-loading="loading" class="detail-page">
    <div class="panel head-panel">
      <div class="row">
        <el-button @click="router.push('/admin/customers')">返回列表</el-button>
        <div v-if="profile" class="head-info">
          <span class="head-name">{{ profile.name }}</span>
          <span class="head-phone">{{ profile.phone }}</span>
          <span class="badge" :class="profile.source === 2 ? 'badge-info' : 'badge-ok'">{{ profile.sourceLabel }}</span>
        </div>
      </div>
      <div v-if="profile" class="head-stat">
        <span>累计订单 <b>{{ profile.orderCount || 0 }}</b></span>
        <span>最近拍摄 <b>{{ dateText(profile.lastShootDate) }}</b></span>
      </div>
    </div>

    <div class="detail-grid">
      <div class="panel side-panel">
        <h3 class="sec-title">档案资料</h3>
        <el-form label-position="top">
          <el-form-item label="姓名">
            <el-input v-model="form.name" maxlength="20" show-word-limit />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="form.phone" maxlength="11" />
          </el-form-item>
          <el-form-item label="性别">
            <el-radio-group v-model="form.gender">
              <el-radio :value="0">保密</el-radio>
              <el-radio :value="1">男</el-radio>
              <el-radio :value="2">女</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="微信号">
            <el-input v-model="form.wechat" maxlength="30" />
          </el-form-item>
          <el-form-item label="偏好标签">
            <el-select v-model="form.styleTags" multiple allow-create filterable placeholder="可多选，也可直接输入" style="width: 100%">
              <el-option v-for="t in STYLE_TAGS" :key="t" :label="t" :value="t" />
            </el-select>
          </el-form-item>
          <el-form-item label="常拍类型">
            <el-input v-model="form.shootTypes" maxlength="200" />
          </el-form-item>
          <el-form-item label="特殊说明">
            <el-input v-model="form.specialNote" type="textarea" :rows="3" maxlength="200" show-word-limit />
          </el-form-item>
          <el-button type="primary" class="accent-btn" :loading="saving" @click="saveProfile">保存档案</el-button>
        </el-form>
      </div>

      <div class="panel main-panel">
        <el-tabs v-model="tab">
          <el-tab-pane :label="`历史订单（${orders.length}）`" name="orders">
            <div v-if="!orders.length" class="empty-box">该客户还没有订单</div>
            <div v-else class="table-wrap">
              <el-table :data="orders" size="small">
                <el-table-column label="订单号" prop="orderNo" width="170" />
                <el-table-column label="套餐" prop="pkgName" min-width="140" show-overflow-tooltip />
                <el-table-column label="摄影师" prop="photographerName" width="100" />
                <el-table-column label="拍摄日期" width="120" align="center">
                  <template #default="{ row }">{{ dateText(row.shootDate) }}</template>
                </el-table-column>
                <el-table-column label="金额" width="100" align="right">
                  <template #default="{ row }">{{ yuan(row.pkgPrice) }}</template>
                </el-table-column>
                <el-table-column label="状态" width="100">
                  <template #default="{ row }"><StatusTag :status="row.status" :label="row.statusLabel" /></template>
                </el-table-column>
                <el-table-column label="操作" width="80" align="right">
                  <template #default="{ row }">
                    <router-link :to="`/admin/orders/${row.id}`">
                      <el-button link type="primary" size="small">详情</el-button>
                    </router-link>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </el-tab-pane>

          <el-tab-pane :label="`沟通记录（${notes.length}）`" name="notes">
            <div class="note-editor">
              <div class="row">
                <el-select v-model="noteForm.channel" style="width: 110px">
                  <el-option v-for="c in CHANNELS" :key="c.value" :label="c.label" :value="c.value" />
                </el-select>
                <el-select v-model="noteForm.orderId" clearable placeholder="关联订单（选填）" style="width: 220px">
                  <el-option v-for="o in orders" :key="o.id" :label="o.orderNo" :value="o.id" />
                </el-select>
                <el-button type="primary" class="accent-btn" :loading="noteSaving" @click="addNote">添加记录</el-button>
              </div>
              <el-input
                v-model="noteForm.content"
                type="textarea"
                :rows="3"
                maxlength="500"
                show-word-limit
                placeholder="记录沟通要点，5-500 字"
              />
            </div>

            <div v-if="!notes.length" class="empty-box">还没有沟通记录</div>
            <div v-else class="note-list">
              <div v-for="n in notes" :key="n.id" class="note-item">
                <div class="row-between note-head">
                  <div class="row">
                    <span class="badge badge-info">{{ n.channelLabel }}</span>
                    <router-link v-if="n.orderId" :to="`/admin/orders/${n.orderId}`" class="note-order">{{ n.orderNo }}</router-link>
                    <span class="text-muted">{{ n.adminName || '管理员' }} · {{ timeText(n.createTime) }}</span>
                  </div>
                  <el-button
                    v-if="!n.adminId || n.adminId === currentAdminId"
                    link
                    type="danger"
                    size="small"
                    @click="removeNote(n)"
                  >
                    删除
                  </el-button>
                </div>
                <p class="note-content">{{ n.content }}</p>
              </div>
            </div>
          </el-tab-pane>

          <el-tab-pane :label="`评价（${reviews.length}）`" name="reviews">
            <div v-if="!reviews.length" class="empty-box">该客户还没有评价</div>
            <div v-else class="review-list">
              <div v-for="r in reviews" :key="r.id" class="review-item">
                <div class="row-between">
                  <span class="review-pkg">{{ r.pkgName || '套餐' }}</span>
                  <span class="text-muted">{{ timeText(r.createTime) }}</span>
                </div>
                <div class="row review-scores">
                  <span>拍摄 {{ r.shootScore }} 分</span>
                  <span>服务 {{ r.serviceScore }} 分</span>
                  <span v-if="r.isVisible === 0" class="badge badge-warn">已隐藏</span>
                </div>
                <p class="review-content">{{ r.content }}</p>
                <p v-if="r.reply" class="review-reply">商家回复：{{ r.reply }}</p>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>
  </div>
</template>

<style scoped>
.detail-page {
  display: flex;
  flex-direction: column;
  gap: var(--gap-md);
}

.head-panel {
  padding: 12px 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--gap-md);
}

.head-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.head-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--ink-900);
}

.head-phone {
  font-size: 13px;
  color: var(--ink-600);
}

.head-stat {
  display: flex;
  gap: 18px;
  font-size: 13px;
  color: var(--ink-600);
}

.head-stat b {
  color: var(--ink-900);
}

.detail-grid {
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
  gap: var(--gap-md);
  align-items: start;
}

.side-panel,
.main-panel {
  padding: var(--gap-lg);
}

.sec-title {
  margin: 0 0 12px;
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-900);
}

.note-editor {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding-bottom: 14px;
  margin-bottom: 14px;
  border-bottom: 1px solid var(--card-border);
}

.note-list,
.review-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.note-item,
.review-item {
  padding: 10px 12px;
  border: 1px solid var(--card-border);
  border-radius: var(--radius-md);
  background: rgba(255, 255, 255, 0.6);
}

.note-head {
  margin-bottom: 6px;
  font-size: 12px;
}

.note-order {
  font-size: 12px;
  color: var(--ink-600);
  border-bottom: 1px solid var(--card-border-strong);
}

.note-order:hover {
  color: var(--ink-900);
}

.note-content,
.review-content {
  margin: 0;
  font-size: 13px;
  color: var(--ink-800);
  line-height: 1.6;
  white-space: pre-wrap;
}

.review-pkg {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-900);
}

.review-scores {
  margin: 4px 0 6px;
  font-size: 12px;
  color: var(--ink-600);
  gap: 12px;
}

.review-reply {
  margin: 6px 0 0;
  padding-left: 10px;
  border-left: 2px solid var(--card-border-strong);
  font-size: 12px;
  color: var(--ink-600);
}

@media (max-width: 1100px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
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
