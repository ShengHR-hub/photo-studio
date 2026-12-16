<script setup>
import { onMounted, ref } from 'vue'
import { publicApi } from '@/api'
import { splitNames } from '@/utils/format'

const loading = ref(false)
const list = ref([])

async function load() {
  loading.value = true
  try {
    const res = await publicApi.photographers()
    list.value = res.data || []
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <h1 class="page-title">摄影师</h1>
        <p class="page-desc">共 {{ list.length }} 位摄影师</p>
      </div>
    </div>

    <div v-if="!list.length && !loading" class="panel empty-box">暂无摄影师信息</div>

    <div class="grid ph-grid">
      <div v-for="p in list" :key="p.id" class="panel ph-card">
        <div class="ph-head">
          <el-avatar :size="64" :src="p.avatar || undefined" class="ph-avatar">{{ p.name.slice(0, 1) }}</el-avatar>
          <div>
            <div class="ph-name">{{ p.name }}</div>
            <div class="text-muted ph-title">{{ p.title }} · 从业 {{ p.years || 0 }} 年</div>
            <div class="ph-tags">
              <span v-for="tag in splitNames(p.specialtyNames)" :key="tag" class="badge">{{ tag }}</span>
            </div>
          </div>
        </div>
        <p class="ph-intro">{{ p.intro || '这位摄影师还没有填写简介。' }}</p>
        <div v-if="(p.sampleUrls || []).length" class="ph-samples">
          <div v-for="(url, idx) in p.sampleUrls.slice(0, 4)" :key="idx" class="photo-box ratio-1x1">
            <img :src="url" alt="" loading="lazy" />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.ph-grid {
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
}

.ph-card {
  padding: 22px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.ph-head {
  display: flex;
  gap: 16px;
  align-items: center;
}

.ph-avatar {
  background: var(--ink-200);
  color: var(--ink-700);
  flex-shrink: 0;
}

.ph-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--ink-900);
}

.ph-title {
  font-size: 12.5px;
  margin-top: 2px;
}

.ph-tags {
  margin-top: 8px;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.ph-intro {
  margin: 0;
  font-size: 13.5px;
  color: var(--ink-600);
  line-height: 1.8;
}

.ph-samples {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 8px;
}
</style>
