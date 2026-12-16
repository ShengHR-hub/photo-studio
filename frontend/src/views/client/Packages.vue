<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { publicApi } from '@/api'
import { yuan } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const categories = ref([])
const list = ref([])
const total = ref(0)

const query = reactive({
  categoryId: route.query.categoryId ? Number(route.query.categoryId) : null,
  keyword: route.query.keyword || '',
  sort: route.query.sort || 'default',
  page: 1,
  size: 12
})

const sortOptions = [
  { value: 'default', label: '综合排序' },
  { value: 'price_asc', label: '价格从低到高' },
  { value: 'price_desc', label: '价格从高到低' }
]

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
    const res = await publicApi.packages({
      categoryId: query.categoryId || undefined,
      keyword: query.keyword || undefined,
      sort: query.sort,
      page: query.page,
      size: query.size
    })
    list.value = (res.data && res.data.records) || []
    total.value = (res.data && res.data.total) || 0
  } catch {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function syncRoute() {
  const q = {}
  if (query.categoryId) q.categoryId = query.categoryId
  if (query.keyword) q.keyword = query.keyword
  if (query.sort && query.sort !== 'default') q.sort = query.sort
  router.replace({ path: '/app/packages', query: q })
}

function pickCategory(id) {
  query.categoryId = id
  query.page = 1
  syncRoute()
  load()
}

function onSearch() {
  query.page = 1
  syncRoute()
  load()
}

function onSortChange() {
  query.page = 1
  syncRoute()
  load()
}

function onPageChange(p) {
  query.page = p
  load()
}

watch(
  () => route.query.categoryId,
  (v) => {
    const next = v ? Number(v) : null
    if (next !== query.categoryId) {
      query.categoryId = next
      query.page = 1
      load()
    }
  }
)

onMounted(() => {
  loadCategories()
  load()
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">套餐</h1>
        <p class="page-desc">共 {{ total }} 个可预约套餐</p>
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
      <div class="filter-right">
        <el-input
          v-model="query.keyword"
          placeholder="搜索套餐名称"
          clearable
          class="kw-input"
          @keyup.enter="onSearch"
          @clear="onSearch"
        />
        <el-select v-model="query.sort" class="sort-select" @change="onSortChange">
          <el-option v-for="o in sortOptions" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>
        <el-button type="primary" @click="onSearch">查询</el-button>
      </div>
    </div>

    <div v-loading="loading" class="list-area">
      <div v-if="!list.length && !loading" class="panel empty-box">没有符合条件的套餐</div>
      <div v-else class="grid pkg-grid">
        <router-link
          v-for="pkg in list"
          :key="pkg.id"
          :to="`/app/packages/${pkg.id}`"
          class="panel pkg-card"
        >
          <div class="photo-box ratio-4x3">
            <img v-if="pkg.cover" :src="pkg.cover" :alt="pkg.name" loading="lazy" />
            <div v-else class="img-empty">暂无图片</div>
            <span class="badge pkg-cat">{{ pkg.categoryName }}</span>
            <span v-if="pkg.isRecommend === 1" class="badge badge-danger pkg-rec">推荐</span>
          </div>
          <div class="pkg-body">
            <div class="pkg-name">{{ pkg.name }}</div>
            <div class="pkg-meta text-muted">
              {{ pkg.durationDesc || '时长待定' }} · 服装 {{ pkg.outfitCount || 0 }} 套 · 精修
              {{ pkg.retouchCount || 0 }} 张
            </div>
            <div class="row-between">
              <span class="price">{{ yuan(pkg.price) }}</span>
              <span class="text-muted pkg-deposit">定金 {{ yuan(pkg.deposit) }}</span>
            </div>
          </div>
        </router-link>
      </div>

      <el-pagination
        v-if="total > query.size"
        v-model:current-page="query.page"
        :page-size="query.size"
        :total="total"
        layout="total, prev, pager, next"
        background
        @current-change="onPageChange"
      />
    </div>
  </div>
</template>

<style scoped>
.filter-bar {
  padding: 16px 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: var(--gap-lg);
}

.cat-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.cat-tab {
  border: 1px solid transparent;
  background: transparent;
  padding: 6px 14px;
  border-radius: 999px;
  font-size: 13.5px;
  color: var(--ink-600);
  cursor: pointer;
  font-family: inherit;
  transition: background 0.15s, color 0.15s;
}

.cat-tab:hover {
  background: rgba(31, 31, 31, 0.05);
  color: var(--ink-900);
}

.cat-tab.active {
  background: var(--ink-900);
  color: #fff;
}

.filter-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.kw-input {
  width: 200px;
}

.sort-select {
  width: 150px;
}

.list-area {
  min-height: 200px;
}

.pkg-grid {
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
}

.pkg-card {
  overflow: hidden;
  display: flex;
  flex-direction: column;
  transition: transform 0.2s, box-shadow 0.2s;
}

.pkg-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

.pkg-cat {
  position: absolute;
  left: 10px;
  top: 10px;
}

.pkg-rec {
  position: absolute;
  right: 10px;
  top: 10px;
}

.img-empty {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--ink-400);
  font-size: 12px;
}

.pkg-body {
  padding: 14px 16px 16px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.pkg-name {
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-900);
}

.pkg-meta {
  font-size: 12.5px;
}

.pkg-deposit {
  font-size: 12px;
}
</style>
