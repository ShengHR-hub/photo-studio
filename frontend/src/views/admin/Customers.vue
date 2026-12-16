<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '@/api'
import { STYLE_TAGS, dateText } from '@/utils/format'

const GENDER_LABEL = { 0: '保密', 1: '男', 2: '女' }
const SOURCES = [
  { value: 1, label: '线上注册' },
  { value: 2, label: '线下录入' }
]

const loading = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({ keyword: '', source: null, styleTag: '', page: 1, size: 10 })

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({
  name: '',
  phone: '',
  gender: 0,
  wechat: '',
  styleTags: [],
  shootTypes: '',
  specialNote: ''
})

const rules = {
  name: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名需为 2-20 个字符', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的 11 位手机号', trigger: 'blur' }
  ]
}

async function load() {
  loading.value = true
  try {
    const res = await adminApi.customerPage({
      keyword: query.keyword.trim() || undefined,
      source: query.source === null || query.source === undefined ? undefined : query.source,
      styleTag: query.styleTag || undefined,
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
  query.source = null
  query.styleTag = ''
  query.page = 1
  load()
}

function openCreate() {
  form.name = ''
  form.phone = ''
  form.gender = 0
  form.wechat = ''
  form.styleTags = []
  form.shootTypes = ''
  form.specialNote = ''
  dialogVisible.value = true
}

async function save() {
  const ok = await formRef.value.validate().catch(() => false)
  if (!ok) return
  saving.value = true
  try {
    await adminApi.customerCreate({
      name: form.name.trim(),
      phone: form.phone.trim(),
      gender: form.gender,
      wechat: form.wechat.trim() || undefined,
      styleTags: form.styleTags.join(',') || undefined,
      shootTypes: form.shootTypes.trim() || undefined,
      specialNote: form.specialNote.trim() || undefined
    })
    ElMessage.success('档案已创建')
    dialogVisible.value = false
    load()
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="cust-page">
    <div class="panel filter-panel">
      <el-input v-model="query.keyword" placeholder="姓名 / 手机号" clearable class="f-item" @keyup.enter="search" />
      <el-select v-model="query.source" placeholder="全部来源" clearable class="f-item" @change="search">
        <el-option v-for="s in SOURCES" :key="s.value" :label="s.label" :value="s.value" />
      </el-select>
      <el-select v-model="query.styleTag" placeholder="偏好标签" clearable class="f-item" @change="search">
        <el-option v-for="t in STYLE_TAGS" :key="t" :label="t" :value="t" />
      </el-select>
      <div class="f-actions">
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <el-button type="primary" class="accent-btn" @click="openCreate">线下建档</el-button>
      </div>
    </div>

    <div v-loading="loading" class="panel list-panel">
      <div v-if="!list.length && !loading" class="empty-box">没有符合条件的客户档案</div>
      <div v-else class="table-wrap">
        <el-table :data="list" size="small">
          <el-table-column label="姓名" prop="name" width="110" />
          <el-table-column label="手机号" prop="phone" width="130" />
          <el-table-column label="性别" width="70" align="center">
            <template #default="{ row }">{{ GENDER_LABEL[row.gender] || '保密' }}</template>
          </el-table-column>
          <el-table-column label="微信" prop="wechat" width="130" show-overflow-tooltip />
          <el-table-column label="偏好标签" min-width="150" show-overflow-tooltip>
            <template #default="{ row }">{{ row.styleTags || '-' }}</template>
          </el-table-column>
          <el-table-column label="来源" width="100" align="center">
            <template #default="{ row }">
              <span class="badge" :class="row.source === 2 ? 'badge-info' : 'badge-ok'">{{ row.sourceLabel }}</span>
            </template>
          </el-table-column>
          <el-table-column label="订单数" prop="orderCount" width="80" align="center" />
          <el-table-column label="最近拍摄" width="110" align="center">
            <template #default="{ row }">{{ dateText(row.lastShootDate) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="100" align="right" fixed="right">
            <template #default="{ row }">
              <router-link :to="`/admin/customers/${row.id}`">
                <el-button link type="primary" size="small">查看档案</el-button>
              </router-link>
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

    <el-dialog v-model="dialogVisible" title="线下建档" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="form-grid">
          <el-form-item label="姓名" prop="name">
            <el-input v-model="form.name" maxlength="20" show-word-limit />
          </el-form-item>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" maxlength="11" placeholder="11 位手机号" />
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
          <el-form-item label="偏好标签" class="full">
            <el-select v-model="form.styleTags" multiple allow-create filterable placeholder="可多选，也可直接输入" style="width: 100%">
              <el-option v-for="t in STYLE_TAGS" :key="t" :label="t" :value="t" />
            </el-select>
          </el-form-item>
          <el-form-item label="常拍类型" class="full">
            <el-input v-model="form.shootTypes" maxlength="200" placeholder="例如：证件照、形象照" />
          </el-form-item>
          <el-form-item label="特殊说明" class="full">
            <el-input v-model="form.specialNote" type="textarea" :rows="3" maxlength="200" show-word-limit />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" class="accent-btn" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.cust-page {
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
