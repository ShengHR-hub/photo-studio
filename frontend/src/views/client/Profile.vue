<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { clientApi, publicApi } from '@/api'
import { authStore } from '@/stores/auth'
import { STYLE_TAGS, timeText } from '@/utils/format'

const loading = ref(true)
const saving = ref(false)
const account = ref({})
const shootTypeOptions = ref([])

const form = reactive({
  nickname: '',
  name: '',
  gender: 0,
  wechat: '',
  styleTags: [],
  shootTypes: [],
  specialNote: ''
})

const genderOptions = [
  { value: 0, label: '保密' },
  { value: 1, label: '男' },
  { value: 2, label: '女' }
]

function splitTags(v) {
  if (!v) return []
  return String(v)
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
}

async function load() {
  loading.value = true
  try {
    const [profileRes, accountRes, catRes] = await Promise.all([
      clientApi.profile(),
      clientApi.account(),
      publicApi.categories()
    ])
    const p = profileRes.data || {}
    account.value = accountRes.data || {}
    shootTypeOptions.value = (catRes.data || []).map((c) => c.name)
    form.nickname = account.value.nickname || ''
    form.name = p.name || ''
    form.gender = p.gender === null || p.gender === undefined ? 0 : p.gender
    form.wechat = p.wechat || ''
    form.styleTags = splitTags(p.styleTags)
    form.shootTypes = splitTags(p.shootTypes)
    form.specialNote = p.specialNote || ''
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    loading.value = false
  }
}

async function save() {
  if (form.name && (form.name.trim().length < 2 || form.name.trim().length > 20)) {
    ElMessage.warning('姓名需为 2-20 个字符')
    return
  }
  saving.value = true
  try {
    await clientApi.updateProfile({
      nickname: form.nickname.trim(),
      name: form.name.trim(),
      gender: form.gender,
      wechat: form.wechat.trim(),
      styleTags: form.styleTags.join(','),
      shootTypes: form.shootTypes.join(','),
      specialNote: form.specialNote.trim()
    })
    if (account.value.nickname !== form.nickname.trim()) {
      authStore.setUser(Object.assign({}, authStore.state.user, { nickname: form.nickname.trim() }))
    }
    ElMessage.success('资料已保存')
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
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <h1 class="page-title">个人资料</h1>
        <p class="page-desc">这些信息会帮助摄影师更好地了解你的拍摄偏好</p>
      </div>
    </div>

    <div class="profile-layout">
      <section class="panel account-card">
        <div class="panel-title">账号信息</div>
        <div class="acc-avatar">
          <el-avatar :size="60" :src="account.avatar || undefined" class="avatar">
            {{ (account.nickname || account.username || '客').slice(0, 1) }}
          </el-avatar>
          <div>
            <div class="acc-name">{{ account.nickname || account.username }}</div>
            <div class="text-muted">{{ account.phone || account.username }}</div>
          </div>
        </div>
        <ul class="acc-list">
          <li><span>登录账号</span><b>{{ account.username }}</b></li>
          <li><span>手机号</span><b>{{ account.phone || '-' }}</b></li>
          <li><span>最近登录</span><b>{{ timeText(account.lastLoginTime) }}</b></li>
          <li><span>注册时间</span><b>{{ timeText(account.createTime) }}</b></li>
        </ul>
        <router-link to="/app/password">
          <el-button class="full-btn">修改密码</el-button>
        </router-link>
      </section>

      <section class="panel form-card">
        <div class="panel-title">基本资料</div>
        <el-form :model="form" label-position="top" class="profile-form">
          <div class="form-grid">
            <el-form-item label="昵称">
              <el-input v-model="form.nickname" maxlength="20" placeholder="展示在顶栏的昵称" />
            </el-form-item>
            <el-form-item label="姓名">
              <el-input v-model="form.name" maxlength="20" placeholder="预约联系人姓名" />
            </el-form-item>
            <el-form-item label="性别">
              <el-radio-group v-model="form.gender">
                <el-radio v-for="g in genderOptions" :key="g.value" :value="g.value">{{ g.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="微信号">
              <el-input v-model="form.wechat" maxlength="40" placeholder="便于门店联系（选填）" />
            </el-form-item>
            <el-form-item label="喜欢的风格" class="full">
              <el-select
                v-model="form.styleTags"
                multiple
                filterable
                allow-create
                default-first-option
                placeholder="可多选，也可直接输入"
                class="full-select"
              >
                <el-option v-for="t in STYLE_TAGS" :key="t" :label="t" :value="t" />
              </el-select>
            </el-form-item>
            <el-form-item label="常拍类型" class="full">
              <el-select
                v-model="form.shootTypes"
                multiple
                filterable
                allow-create
                default-first-option
                placeholder="可多选"
                class="full-select"
              >
                <el-option v-for="t in shootTypeOptions" :key="t" :label="t" :value="t" />
              </el-select>
            </el-form-item>
            <el-form-item label="特殊说明" class="full">
              <el-input
                v-model="form.specialNote"
                type="textarea"
                :rows="3"
                maxlength="200"
                show-word-limit
                placeholder="例如：希望自然光、怕镜头等"
              />
            </el-form-item>
          </div>
          <div class="form-foot">
            <el-button @click="load">重置</el-button>
            <el-button type="primary" class="accent-btn" :loading="saving" @click="save">保存资料</el-button>
          </div>
        </el-form>
      </section>
    </div>
  </div>
</template>

<style scoped>
.profile-layout {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
  gap: var(--gap-lg);
  align-items: start;
}

.account-card {
  padding: var(--gap-lg);
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.acc-avatar {
  display: flex;
  align-items: center;
  gap: 14px;
}

.avatar {
  background: var(--ink-200);
  color: var(--ink-700);
}

.acc-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--ink-900);
}

.acc-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
  font-size: 13px;
}

.acc-list li {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.acc-list span {
  color: var(--ink-400);
}

.acc-list b {
  font-weight: 500;
  color: var(--ink-800);
}

.full-btn {
  width: 100%;
}

.form-card {
  padding: var(--gap-lg);
}

.full-select {
  width: 100%;
}

.form-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 8px;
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

@media (max-width: 980px) {
  .profile-layout {
    grid-template-columns: 1fr;
  }
}
</style>
