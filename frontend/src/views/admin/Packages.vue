<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import { yuan } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const categories = ref([])

const query = reactive({ keyword: '', categoryId: null, status: null, page: 1, size: 10 })

async function loadCategories() {
  try {
    const res = await adminApi.categoryList()
    categories.value = res.data || []
  } catch {
    categories.value = []
  }
}

async function load() {
  loading.value = true
  try {
    const res = await adminApi.packagePage({
      keyword: query.keyword.trim() || undefined,
      categoryId: query.categoryId || undefined,
      status: query.status === null || query.status === undefined ? undefined : query.status,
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

function search() {
  query.page = 1
  load()
}

function reset() {
  query.keyword = ''
  query.categoryId = null
  query.status = null
  query.page = 1
  load()
}

async function toggleStatus(row) {
  const next = row.status === 1 ? 0 : 1
  try {
    await adminApi.packageStatus(row.id, { status: next })
    ElMessage.success(next === 1 ? '已上架' : '已下架')
    load()
  } catch {
    load()
  }
}

async function toggleRecommend(row) {
  const next = row.isRecommend === 1 ? 0 : 1
  try {
    await adminApi.packageRecommend(row.id, { status: next })
    ElMessage.success(next === 1 ? '已设为推荐' : '已取消推荐')
    load()
  } catch {
    load()
  }
}

async function remove(row) {
  const ok = await ElMessageBox.confirm(`确认删除套餐「${row.name}」吗？`, '删除套餐', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  }).catch(() => false)
  if (!ok) return
  try {
    await adminApi.packageDelete(row.id)
    ElMessage.success('已删除')
    load()
  } catch {
    /* 提示由拦截器处理 */
  }
}

onMounted(() => {
  loadCategories()
  load()
})
</script>

<template>
  <div class="pkg-page">
    <div class="panel filter-panel">
      <el-input v-model="query.keyword" placeholder="套餐名称" clearable class="f-item" @keyup.enter="search" />
      <el-select v-model="query.categoryId" placeholder="全部类型" clearable class="f-item" @change="search">
        <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable class="f-item" @change="search">
        <el-option label="已上架" :value="1" />
        <el-option label="已下架" :value="0" />
      </el-select>
      <div class="f-actions">
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <router-link to="/admin/packages/new">
          <el-button type="primary" class="accent-btn">新增套餐</el-button>
        </router-link>
      </div>
    </div>

    <div v-loading="loading" class="panel list-panel">
      <div v-if="!list.length && !loading" class="empty-box">没有符合条件的套餐</div>
      <div v-else class="table-wrap">
        <el-table :data="list" size="small">
          <el-table-column label="封面" width="90">
            <template #default="{ row }">
              <div class="photo-box ratio-4x3 cover-box">
                <img v-if="row.cover" :src="row.cover" alt="" />
              </div>
            </template>
          </el-table-column>
          <el-table-column label="名称" prop="name" min-width="180" show-overflow-tooltip />
          <el-table-column label="类型" prop="categoryName" width="110" />
          <el-table-column label="价格" width="100" align="right">
            <template #default="{ row }">{{ yuan(row.price) }}</template>
          </el-table-column>
          <el-table-column label="定金" width="90" align="right">
            <template #default="{ row }">{{ yuan(row.deposit) }}</template>
          </el-table-column>
          <el-table-column label="样片" prop="sampleCount" width="80" align="center" />
          <el-table-column label="订单" prop="orderCount" width="80" align="center" />
          <el-table-column label="推荐" width="90" align="center">
            <template #default="{ row }">
              <el-switch :model-value="row.isRecommend === 1" @change="toggleRecommend(row)" />
            </template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <el-switch :model-value="row.status === 1" @change="toggleStatus(row)" />
              <span class="status-text">{{ row.status === 1 ? '上架' : '下架' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="130" align="right" fixed="right">
            <template #default="{ row }">
              <router-link :to="`/admin/packages/edit/${row.id}`">
                <el-button link type="primary" size="small">编辑</el-button>
              </router-link>
              <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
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
.pkg-page {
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
  width: 170px;
}

.f-actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.list-panel {
  padding: var(--gap-md);
}

.cover-box {
  width: 64px;
  border-radius: var(--radius-sm);
}

.status-text {
  margin-left: 8px;
  font-size: 12px;
  color: var(--ink-500);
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
