<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'
import { authStore, homePathOf } from '@/stores/auth'

const router = useRouter()

const formRef = ref(null)
const loading = ref(false)
const form = reactive({ phone: '', name: '', password: '', confirmPassword: '' })

const rules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的 11 位手机号', trigger: 'blur' }
  ],
  name: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名需为 2-20 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    {
      pattern: /^(?=.*[A-Za-z])(?=.*\d)\S{8,20}$/,
      message: '密码需为 8-20 位且同时包含字母和数字',
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== form.password) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const res = await authApi.register({
      phone: form.phone.trim(),
      name: form.name.trim(),
      password: form.password,
      confirmPassword: form.confirmPassword
    })
    authStore.setSession(res.data.token, res.data.user)
    ElMessage.success('注册成功，已自动登录')
    router.replace(homePathOf(res.data.user))
  } catch {
    /* 错误提示由拦截器统一处理 */
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="app-bg" />
  <div class="auth-wrap">
    <div class="auth-card panel">
      <div class="auth-main">
        <h1 class="auth-title">注册账号</h1>
        <p class="auth-sub">注册后即可在线预约拍摄档期</p>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submit">
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" placeholder="11 位手机号" size="large" maxlength="11" clearable />
          </el-form-item>
          <el-form-item label="姓名" prop="name">
            <el-input v-model="form.name" placeholder="用于预约联系人" size="large" maxlength="20" clearable />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="8-20 位，需含字母和数字"
              size="large"
              show-password
            />
          </el-form-item>
          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              type="password"
              placeholder="请再次输入密码"
              size="large"
              show-password
            />
          </el-form-item>
          <el-button type="primary" class="accent-btn submit-btn" :loading="loading" @click="submit">
            注册并登录
          </el-button>
        </el-form>

        <div class="auth-foot">
          <span>已有账号？</span>
          <router-link to="/login" class="link">去登录</router-link>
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
  max-width: 460px;
}

.auth-main {
  padding: 36px 32px;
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
</style>
