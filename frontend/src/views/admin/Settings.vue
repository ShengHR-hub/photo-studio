<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '@/api'
import { timeText } from '@/utils/format'

const GROUPS = [
  { title: '预约规则', keys: ['cancel_limit_hours', 'bookable_days', 'max_active_orders'] },
  { title: '档期时间', keys: ['slot_am_start', 'slot_am_end', 'slot_pm_start', 'slot_pm_end'] },
  { title: '门店信息', keys: ['shop_name', 'shop_phone', 'shop_address'] },
  { title: '界面', keys: ['glass_enabled'] }
]

const LABELS = {
  cancel_limit_hours: '最短取消提前小时',
  bookable_days: '可预约窗口（天）',
  max_active_orders: '同时进行订单上限',
  slot_am_start: '上午档开始',
  slot_am_end: '上午档结束',
  slot_pm_start: '下午档开始',
  slot_pm_end: '下午档结束',
  shop_name: '门店名称',
  shop_phone: '联系电话',
  shop_address: '门店地址',
  glass_enabled: '毛玻璃效果'
}

const loading = ref(false)
const saving = ref(false)
const items = ref([])
const values = reactive({})
const originals = reactive({})

const grouped = computed(() => {
  const byKey = {}
  for (const it of items.value) byKey[it.cfgKey] = it
  const used = new Set()
  const groups = GROUPS.map((g) => ({
    title: g.title,
    items: g.keys.map((k) => byKey[k]).filter(Boolean)
  }))
  for (const g of GROUPS) for (const k of g.keys) used.add(k)
  const rest = items.value.filter((it) => !used.has(it.cfgKey))
  if (rest.length) groups.push({ title: '其他参数', items: rest })
  return groups.filter((g) => g.items.length)
})

const dirty = computed(() => items.value.some((it) => values[it.cfgKey] !== originals[it.cfgKey]))

async function load() {
  loading.value = true
  try {
    const res = await adminApi.settings()
    items.value = res.data || []
    for (const it of items.value) {
      values[it.cfgKey] = it.cfgValue == null ? '' : String(it.cfgValue)
      originals[it.cfgKey] = values[it.cfgKey]
    }
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loading.value = false
  }
}

async function save() {
  saving.value = true
  try {
    await adminApi.updateSettings({
      items: items.value.map((it) => ({ cfgKey: it.cfgKey, cfgValue: String(values[it.cfgKey]) }))
    })
    ElMessage.success('参数已保存')
    await load()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    saving.value = false
  }
}

function revert() {
  for (const it of items.value) values[it.cfgKey] = originals[it.cfgKey]
}

onMounted(load)
</script>

<template>
  <div v-loading="loading" class="set-page">
    <div class="panel head-panel">
      <span class="text-muted">修改后立即生效，时间类参数请使用 HH:mm 格式</span>
      <div class="row">
        <el-button :disabled="!dirty" @click="revert">还原</el-button>
        <el-button type="primary" class="accent-btn" :disabled="!dirty" :loading="saving" @click="save">保存修改</el-button>
      </div>
    </div>

    <div v-for="group in grouped" :key="group.title" class="panel group-panel">
      <h3 class="sec-title">{{ group.title }}</h3>
      <div class="set-list">
        <div v-for="it in group.items" :key="it.cfgKey" class="set-row">
          <div class="set-meta">
            <span class="set-label">{{ LABELS[it.cfgKey] || it.cfgKey }}</span>
            <span class="set-key">{{ it.cfgKey }}</span>
            <span v-if="it.remark" class="set-remark">{{ it.remark }}</span>
          </div>
          <div class="set-value">
            <el-switch
              v-if="it.cfgKey === 'glass_enabled'"
              v-model="values[it.cfgKey]"
              active-value="1"
              inactive-value="0"
            />
            <el-input v-else v-model="values[it.cfgKey]" size="small" />
            <span v-if="it.updateTime" class="set-time">更新于 {{ timeText(it.updateTime) }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.set-page {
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

.group-panel {
  padding: var(--gap-lg);
}

.sec-title {
  margin: 0 0 12px;
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-900);
}

.set-list {
  display: flex;
  flex-direction: column;
}

.set-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: var(--gap-md);
  align-items: center;
  padding: 12px 0;
  border-top: 1px solid var(--card-border);
}

.set-row:first-child {
  border-top: none;
  padding-top: 0;
}

.set-meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.set-label {
  font-size: 14px;
  color: var(--ink-900);
}

.set-key {
  font-family: var(--font-mono, monospace);
  font-size: 12px;
  color: var(--ink-400);
}

.set-remark {
  font-size: 12px;
  color: var(--ink-500);
}

.set-value {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
}

.set-value :deep(.el-input) {
  width: 100%;
}

.set-time {
  font-size: 11px;
  color: var(--ink-400);
}

@media (max-width: 900px) {
  .set-row {
    grid-template-columns: 1fr;
  }
  .set-value {
    align-items: flex-start;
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
