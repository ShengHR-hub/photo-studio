<script setup>
import { onMounted, reactive, ref } from 'vue'
import { publicApi } from '@/api'

const loading = ref(false)
const categories = ref([])
const list = ref([])
const total = ref(0)
const previewUrl = ref('')
const previewVisible = ref(false)
const previewTitle = ref('')

const query = reactive({ categoryId: null, featured: null, page: 1, size: 12 })

async function loadCategories() {
  try {
    const res = await publicApi.categories()
    categories.value = res.data || []
  } catch {
    categories.value = []
  }
}

async function load() {
  loading.value = true
  try {
    const res = await publicApi.gallery({
      categoryId: query.categoryId || undefined,
      featured: query.featured === null ? undefined : query.featured,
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

function pickCategory(id) {
  query.categoryId = id
  query.page = 1
  load()
}

function toggleFeatured() {
  query.featured = query.featured === true ? null : true
  query.page = 1
  load()
}

function preview(sample) {
  previewUrl.value = sample.url
  previewTitle.value = sample.title || sample.packageName || ''
  previewVisible.value = true
}

onMounted(() => {
  loadCategories()
  load()
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">样片作品集</h1>
        <p class="page-desc">共 {{ total }} 张样片</p>
      </div>
    </div>

    <div class="panel filter-bar">
      <div class="cat-tabs">
        <button class="cat-tab" :class="{ active: !query.categoryId }" @click="pickCategory(null)">全部</button>
        <button
          v-for="c in categories"
          :key="c.id"
          class="cat-tab"
          :class="{ active: query.categoryId === c.id }"
          @click="pickCategory(c.id)"
        >
          {{ c.name }}
        </button>
      </div>
      <el-checkbox :model-value="query.featured === true" @change="toggleFeatured">只看精选</el-checkbox>
    </div>

    <div v-loading="loading">
      <div v-if="!list.length && !loading" class="panel empty-box">暂无样片</div>
      <div v-else class="grid gallery-grid">
        <div
          v-for="s in list"
          :key="s.id"
          class="photo-box ratio-3x4 gallery-item"
          @click="preview(s)"
        >
          <img :src="s.url" :alt="s.title || ''" loading="lazy" />
          <span v-if="s.isFeatured === 1" class="badge badge-danger feat">精选</span>
          <div class="cap">
            <div class="cap-title">{{ s.title || s.packageName }}</div>
            <div class="cap-sub">{{ s.categoryName }}</div>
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

    <el-dialog v-model="previewVisible" :title="previewTitle" width="720px">
      <div class="preview-box">
        <img :src="previewUrl" alt="" />
      </div>
    </el-dialog>
  </div>
</template>

<style scoped>
.filter-bar {
  padding: 14px 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: var(--gap-lg);
}

.cat-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.cat-tab {
  border: none;
  background: transparent;
  padding: 6px 14px;
  border-radius: 999px;
  font-size: 13.5px;
  color: var(--ink-600);
  cursor: pointer;
  font-family: inherit;
}

.cat-tab:hover {
  background: rgba(31, 31, 31, 0.05);
}

.cat-tab.active {
  background: var(--ink-900);
  color: #fff;
}

.gallery-grid {
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
}

.gallery-item {
  cursor: zoom-in;
  border: 1px solid var(--card-border);
}

.feat {
  position: absolute;
  right: 10px;
  top: 10px;
}

.cap {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 26px 12px 10px;
  color: #fff;
  background: linear-gradient(180deg, rgba(0, 0, 0, 0) 0%, rgba(0, 0, 0, 0.6) 100%);
}

.cap-title {
  font-size: 13px;
  font-weight: 600;
}

.cap-sub {
  font-size: 11.5px;
  opacity: 0.85;
}

.preview-box {
  display: flex;
  justify-content: center;
  background: var(--ink-050);
  border-radius: var(--radius-md);
  overflow: hidden;
}

.preview-box img {
  max-width: 100%;
  max-height: 70vh;
  object-fit: contain;
}
</style>
