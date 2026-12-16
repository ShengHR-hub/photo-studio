<script setup>
import { useRouter } from 'vue-router'
import { authStore, homePathOf } from '@/stores/auth'

const router = useRouter()

function back() {
  router.push(authStore.state.token ? homePathOf(authStore.state.user) : '/login')
}
</script>

<template>
  <div class="app-bg" />
  <div class="err-wrap">
    <div class="err-card panel">
      <div class="err-code">403</div>
      <div class="err-title">没有访问权限</div>
      <p class="err-desc">当前账号无权访问该页面，如需管理后台权限请联系门店管理员。</p>
      <el-button type="primary" class="accent-btn" @click="back">返回首页</el-button>
    </div>
  </div>
</template>

<style scoped>
.err-wrap {
  position: relative;
  z-index: 1;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
}

.err-card {
  width: 100%;
  max-width: 420px;
  padding: 44px 32px;
  text-align: center;
}

.err-code {
  font-family: var(--font-serif);
  font-size: 64px;
  line-height: 1;
  color: var(--ink-900);
}

.err-title {
  margin-top: 12px;
  font-size: 18px;
  font-weight: 600;
}

.err-desc {
  margin: 8px 0 24px;
  font-size: 13px;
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
