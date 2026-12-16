<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { clientApi } from '@/api'
import { authStore } from '@/stores/auth'
import { timeText } from '@/utils/format'

const router = useRouter()

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10 })

async function load() {
  loading.value = true
  try {
    const res = await clientApi.messages({ page: query.page, size: query.size })
    list.value = (res.data && res.data.records) || []
    total.value = (res.data && res.data.total) || 0
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loading.value = false
  }
}

async function refreshUnread() {
  try {
    const res = await clientApi.unreadCount()
    authStore.setUnread((res.data && res.data.unreadCount) || 0)
  } catch {
    /* 忽略 */
  }
}

async function markRead(msg) {
  if (msg.isRead === 1) return
  try {
    await clientApi.markRead(msg.id)
    msg.isRead = 1
    refreshUnread()
  } catch {
    /* 提示由拦截器处理 */
  }
}

async function markAll() {
  try {
    await clientApi.markAllRead()
    list.value.forEach((m) => (m.isRead = 1))
    authStore.setUnread(0)
    ElMessage.success('全部消息已标为已读')
  } catch {
    /* 提示由拦截器处理 */
  }
}

function openOrder(msg) {
  markRead(msg)
  if (msg.orderId) router.push(`/app/orders/${msg.orderId}`)
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">我的消息</h1>
        <p class="page-desc">共 {{ total }} 条消息</p>
      </div>
      <el-button :disabled="!list.some((m) => m.isRead !== 1)" @click="markAll">全部标为已读</el-button>
    </div>

    <div v-loading="loading" class="msg-list">
      <div v-if="!list.length && !loading" class="panel empty-box">暂无消息</div>

      <div
        v-for="m in list"
        :key="m.id"
        class="panel msg-card"
        :class="{ unread: m.isRead !== 1 }"
        @click="markRead(m)"
      >
        <div class="msg-head">
          <div class="msg-title">
            <span v-if="m.isRead !== 1" class="dot" />
            {{ m.title }}
          </div>
          <span class="text-muted">{{ timeText(m.createTime) }}</span>
        </div>
        <div class="msg-content">{{ m.content }}</div>
        <div v-if="m.orderId" class="msg-foot">
          <button class="link-btn" @click.stop="openOrder(m)">查看订单 {{ m.orderNo || '' }} →</button>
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
  </div>
</template>

<style scoped>
.msg-list {
  display: flex;
  flex-direction: column;
  gap: var(--gap-sm);
  min-height: 200px;
}

.msg-card {
  padding: 16px 20px;
  cursor: pointer;
  transition: border-color 0.15s;
}

.msg-card:hover {
  border-color: var(--card-border-strong);
}

.msg-card.unread {
  background: rgba(255, 255, 255, 0.98);
  border-color: var(--accent-border);
}

.msg-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 12.5px;
}

.msg-title {
  font-size: 14.5px;
  font-weight: 600;
  color: var(--ink-900);
  display: flex;
  align-items: center;
  gap: 8px;
}

.dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--accent);
  flex-shrink: 0;
}

.msg-content {
  margin-top: 6px;
  font-size: 13.5px;
  color: var(--ink-600);
  white-space: pre-wrap;
}

.msg-foot {
  margin-top: 8px;
}

.link-btn {
  border: none;
  background: none;
  padding: 0;
  font-size: 12.5px;
  color: var(--ink-500);
  cursor: pointer;
  font-family: inherit;
}

.link-btn:hover {
  color: var(--ink-900);
}
</style>
