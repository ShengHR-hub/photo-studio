<script setup>
import { timeText } from '@/utils/format'

defineProps({
  logs: { type: Array, default: () => [] }
})

const ROLE_LABEL = { ADMIN: '管理员', CUSTOMER: '客户', SYSTEM: '系统' }

function roleLabel(role) {
  return ROLE_LABEL[role] || role || '-'
}
</script>

<template>
  <div v-if="!logs.length" class="empty-box">暂无流转记录</div>
  <el-timeline v-else class="order-timeline">
    <el-timeline-item
      v-for="log in logs"
      :key="log.id"
      :timestamp="timeText(log.createTime)"
      placement="top"
      type="primary"
    >
      <div class="tl-line">
        <span class="tl-event">{{ log.eventLabel }}</span>
        <span v-if="log.fromLabel" class="tl-arrow">{{ log.fromLabel }} → {{ log.toLabel }}</span>
        <span v-else class="tl-arrow">{{ log.toLabel }}</span>
        <span class="badge">{{ roleLabel(log.operatorRole) }}</span>
      </div>
      <div v-if="log.remark" class="tl-remark">{{ log.remark }}</div>
    </el-timeline-item>
  </el-timeline>
</template>

<style scoped>
.order-timeline {
  padding-left: 4px;
}

.tl-line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.tl-event {
  font-weight: 600;
  color: var(--ink-900);
}

.tl-arrow {
  font-size: 12px;
  color: var(--ink-500);
}

.tl-remark {
  margin-top: 4px;
  font-size: 12.5px;
  color: var(--ink-600);
  white-space: pre-wrap;
  word-break: break-word;
}
</style>
