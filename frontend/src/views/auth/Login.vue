<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'
import { authStore, homePathOf } from '@/stores/auth'

const router = useRouter()
const route = useRoute()

const formRef = ref(null)
const loading = ref(false)
const form = reactive({ account: '', password: '' })

const rules = {
  account: [{ required: true, message: '请输入手机号或用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const res = await authApi.login({ account: form.account.trim(), password: form.password })
    authStore.setSession(res.data.token, res.data.user)
    ElMessage.success('登录成功')
    const redirect = route.query.redirect
    router.replace(typeof redirect === 'string' && redirect ? redirect : homePathOf(res.data.user))
  } catch {
    /* 错误提示由拦截器统一处理 */
  } finally {
    loading.value = false
  }
}

function fill(account, password) {
  form.account = account
  form.password = password
}
</script>

<template>
  <div class="app-bg" />
  <div class="auth-wrap">
    <div class="auth-card panel">
      <div class="auth-side">
        <div class="auth-brand">
          <span class="brand-mark" />
          <span class="brand-name">光屿影像 · 摄影工作室预约管理系统</span>
        </div>
        <p class="auth-slogan serif-title">把每一次快门，都留成可以翻看的旧时光。</p>
        <ul class="auth-points">
          <li>在线选择套餐与拍摄档期</li>
          <li>订单进度与交付信息随时可查</li>
          <li>到店拍摄、选片、交付全流程留痕</li>
        </ul>
      </div>

      <div class="auth-main">
        <h1 class="auth-title">登录</h1>
        <p class="auth-sub">使用手机号或用户名登录</p>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submit">
          <el-form-item label="账号" prop="account">
            <el-input v-model="form.account" placeholder="手机号 / 用户名" size="large" clearable />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              size="large"
              show-password
            />
          </el-form-item>
          <el-button type="primary" class="accent-btn submit-btn" :loading="loading" @click="submit">
            登录
          </el-button>
        </el-form>

        <div class="auth-foot">
          <span>还没有账号？</span>
          <router-link to="/register" class="link">立即注册</router-link>
        </div>

        <div class="demo-box">
          <div class="demo-title">演示账号</div>
          <div class="demo-row">
            <span>管理员：admin / Studio2027</span>
            <el-button link type="primary" size="small" @click="fill('admin', 'Studio2027')">填入</el-button>
          </div>
          <div class="demo-row">
            <span>客户：13800000001 / Client2027</span>
            <el-button link type="primary" size="small" @click="fill('13800000001', 'Client2027')">填入</el-button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-wrap {
  position: relative;
  z-index: 1;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
}

.auth-card {
  width: 100%;
  max-width: 860px;
  display: grid;
  grid-template-columns: 1fr 1fr;
  overflow: hidden;
}

.auth-side {
  padding: 40px 36px;
  background: linear-gradient(160deg, #1f1f1f 0%, #2e2e2e 100%);
  color: #f2f2f2;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.auth-brand {
  display: flex;
  align-items: center;
  gap: 10px;
}

.brand-mark {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  background: #fff;
  position: relative;
}

.brand-mark::after {
  content: '';
  position: absolute;
  inset: 8px;
  border-radius: 50%;
  background: var(--ink-900);
}

.brand-name {
  font-family: var(--font-serif);
  font-size: 16px;
  letter-spacing: 0.04em;
}

.auth-slogan {
  font-size: 20px;
  line-height: 1.7;
  margin: 32px 0;
  color: #ffffff;
}

.auth-points {
  margin: 0;
  padding-left: 18px;
  font-size: 13px;
  color: #cfcfcf;
  line-height: 2;
}

.auth-main {
  padding: 40px 36px;
}

.auth-title {
  margin: 0;
  font-size: 22px;
  font-weight: 600;
  color: var(--ink-900);
}

.auth-sub {
  margin: 4px 0 20px;
  font-size: 13px;
  color: var(--ink-500);
}

.submit-btn {
  width: 100%;
  height: 42px;
  font-size: 15px;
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

.auth-foot {
  margin-top: 16px;
  font-size: 13px;
  color: var(--ink-500);
  display: flex;
  gap: 6px;
}

.link {
  color: var(--ink-900);
  font-weight: 600;
}

.demo-box {
  margin-top: 20px;
  padding: 10px 12px;
  border-radius: var(--radius-md);
  background: var(--ink-050);
  border: 1px solid var(--ink-100);
  font-size: 12px;
  color: var(--ink-600);
}

.demo-title {
  font-weight: 600;
  color: var(--ink-700);
  margin-bottom: 4px;
}

.demo-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

@media (max-width: 760px) {
  .auth-card {
    grid-template-columns: 1fr;
  }
  .auth-side {
    display: none;
  }
}
</style>
