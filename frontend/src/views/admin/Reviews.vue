<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '@/api'
import { timeText } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const packages = ref([])

const query = reactive({ packageId: null, minScore: null, visible: null, page: 1, size: 10 })

const hideDialog = ref(false)
const hideTarget = ref(null)
const hideReason = ref('')
const hideSaving = ref(false)

const replyDialog = ref(false)
const replyTarget = ref(null)
const replyText = ref('')
const replySaving = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await adminApi.reviewPage({
      packageId: query.packageId || undefined,
      minScore: query.minScore === null || query.minScore === undefined ? undefined : query.minScore,
      visible: query.visible === null || query.visible === undefined ? undefined : query.visible,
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

async function loadPackages() {
  try {
    const res = await adminApi.packagePage({ page: 1, size: 200 })
    packages.value = (res.data && res.data.records) || []
  } catch {
    packages.value = []
  }
}

function search() {
  query.page = 1
  load()
}

function reset() {
  query.packageId = null
  query.minScore = null
  query.visible = null
  query.page = 1
  load()
}

function openHide(row) {
  hideTarget.value = row
  hideReason.value = ''
  hideDialog.value = true
}

async function confirmHide() {
  const reason = hideReason.value.trim()
  if (!reason) {
    ElMessage.warning('隐藏评价必须填写原因')
    return
  }
  hideSaving.value = true
  try {
    await adminApi.reviewVisible(hideTarget.value.id, { visible: 0, hideReason: reason })
    ElMessage.success('评价已隐藏')
    hideDialog.value = false
    load()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    hideSaving.value = false
  }
}

async function show(row) {
  try {
    await adminApi.reviewVisible(row.id, { visible: 1 })
    ElMessage.success('评价已恢复展示')
    load()
  } catch {
    load()
  }
}

function openReply(row) {
  replyTarget.value = row
  replyText.value = row.reply || ''
  replyDialog.value = true
}

async function confirmReply() {
  const reply = replyText.value.trim()
  if (!reply) {
    ElMessage.warning('请填写回复内容')
    return
  }
  replySaving.value = true
  try {
    await adminApi.reviewReply(replyTarget.value.id, { reply })
    ElMessage.success('回复已保存')
    replyDialog.value = false
    load()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    replySaving.value = false
  }
}

onMounted(() => {
  loadPackages()
  load()
})
</script>

<template>
  <div class="review-page">
    <div class="panel filter-panel">
      <el-select v-model="query.packageId" placeholder="全部套餐" clearable class="f-item" @change="search">
        <el-option v-for="p in packages" :key="p.id" :label="p.name" :value="p.id" />
      </el-select>
      <el-select v-model="query.minScore" placeholder="最低评分" clearable class="f-item" @change="search">
        <el-option v-for="n in 5" :key="n" :label="`${n} 分及以上`" :value="n" />
      </el-select>
      <el-select v-model="query.visible" placeholder="全部状态" clearable class="f-item" @change="search">
        <el-option label="展示中" :value="1" />
        <el-option label="已隐藏" :value="0" />
      </el-select>
      <div class="f-actions">
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </div>

    <div v-loading="loading" class="panel list-panel">
      <div v-if="!list.length && !loading" class="empty-box">没有符合条件的评价</div>
      <div v-else class="review-list">
        <div v-for="row in list" :key="row.id" class="review-card">
          <div class="row-between card-head">
            <div class="row head-left">
              <span class="customer">{{ row.customerName || '客户' }}</span>
              <span class="text-muted">{{ row.pkgName || '-' }}</span>
              <router-link v-if="row.orderId" :to="`/admin/orders/${row.orderId}`" class="order-link">{{ row.orderNo }}</router-link>
            </div>
            <span class="badge" :class="row.isVisible === 1 ? 'badge-ok' : 'badge-warn'">
              {{ row.isVisible === 1 ? '展示中' : '已隐藏' }}
            </span>
          </div>

          <div class="row scores">
            <span>拍摄 <b>{{ row.shootScore }}</b> 分</span>
            <span>服务 <b>{{ row.serviceScore }}</b> 分</span>
            <span v-if="row.photographerName" class="text-muted">摄影师：{{ row.photographerName }}</span>
            <span class="text-muted">{{ timeText(row.createTime) }}</span>
          </div>

          <p class="content">{{ row.content }}</p>
          <p v-if="row.isVisible === 0 && row.hideReason" class="hide-reason">隐藏原因：{{ row.hideReason }}</p>
          <div v-if="row.reply" class="reply">
            <span class="reply-label">商家回复（{{ timeText(row.replyTime) }}）</span>
            <p>{{ row.reply }}</p>
          </div>

          <div class="row card-ops">
            <el-button link type="primary" size="small" @click="openReply(row)">{{ row.reply ? '修改回复' : '回复' }}</el-button>
            <el-button v-if="row.isVisible === 1" link type="danger" size="small" @click="openHide(row)">隐藏</el-button>
            <el-button v-else link type="primary" size="small" @click="show(row)">恢复展示</el-button>
          </div>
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

    <el-dialog v-model="hideDialog" title="隐藏评价" width="480px">
      <p class="dialog-tip">隐藏后该评价不会展示在套餐详情页，请填写原因备查。</p>
      <el-input v-model="hideReason" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="例如：包含客户隐私信息" />
      <template #footer>
        <el-button @click="hideDialog = false">取消</el-button>
        <el-button type="danger" :loading="hideSaving" @click="confirmHide">确认隐藏</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="replyDialog" title="回复评价" width="480px">
      <el-input v-model="replyText" type="textarea" :rows="4" maxlength="300" show-word-limit placeholder="回复内容会展示在评价下方" />
      <template #footer>
        <el-button @click="replyDialog = false">取消</el-button>
        <el-button type="primary" class="accent-btn" :loading="replySaving" @click="confirmReply">保存回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.review-page {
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

.review-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.review-card {
  padding: 12px 14px;
  border: 1px solid var(--card-border);
  border-radius: var(--radius-md);
  background: rgba(255, 255, 255, 0.6);
}

.card-head {
  margin-bottom: 6px;
}

.head-left {
  gap: 10px;
  font-size: 13px;
}

.customer {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-900);
}

.order-link {
  font-size: 12px;
  color: var(--ink-600);
  border-bottom: 1px solid var(--card-border-strong);
}

.order-link:hover {
  color: var(--ink-900);
}

.scores {
  gap: 14px;
  font-size: 12px;
  color: var(--ink-600);
  margin-bottom: 8px;
}

.scores b {
  color: var(--ink-900);
}

.content {
  margin: 0;
  font-size: 13px;
  color: var(--ink-800);
  line-height: 1.6;
  white-space: pre-wrap;
}

.hide-reason {
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--ink-500);
}

.reply {
  margin-top: 8px;
  padding: 8px 10px;
  border-left: 2px solid var(--card-border-strong);
  background: rgba(31, 31, 31, 0.03);
  border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
}

.reply-label {
  font-size: 12px;
  color: var(--ink-500);
}

.reply p {
  margin: 4px 0 0;
  font-size: 13px;
  color: var(--ink-700);
  white-space: pre-wrap;
}

.card-ops {
  margin-top: 8px;
  gap: 4px;
}

.dialog-tip {
  margin: 0 0 10px;
  font-size: 13px;
  color: var(--ink-600);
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
