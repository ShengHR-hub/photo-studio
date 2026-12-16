<script setup>
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authStore } from '@/stores/auth'
import { publicApi } from '@/api'

const route = useRoute()
const router = useRouter()

const navItems = [
  { path: '/app/home', label: '首页' },
  { path: '/app/packages', label: '套餐' },
  { path: '/app/booking', label: '在线预约' },
  { path: '/app/orders', label: '我的订单' },
  { path: '/app/messages', label: '消息', badge: true }
]

const unread = computed(() => authStore.state.unreadCount)
const user = computed(() => authStore.state.user || {})

function isActive(path) {
  return route.path === path || route.path.startsWith(path + '/')
}

function onCommand(cmd) {
  if (cmd === 'logout') {
    authStore.clear()
    ElMessage.success('已退出登录')
    router.push('/login')
    return
  }
  router.push(cmd)
}

onMounted(async () => {
  try {
    const res = await publicApi.shop()
    document.body.classList.toggle('no-glass', !!(res.data && res.data.glassEnabled === 0))
  } catch {
    /* 门店信息失败不影响导航 */
  }
})
</script>

<template>
  <div class="app-bg" />
  <div class="app-shell client-shell">
    <header class="glass-bar topbar">
      <div class="topbar-inner">
        <router-link to="/app/home" class="brand">
          <span class="brand-mark" />
          <span class="brand-name">光屿影像 · 摄影工作室预约管理系统</span>
        </router-link>

        <nav class="nav">
          <router-link
            v-for="item in navItems"
            :key="item.path"
            :to="item.path"
            class="nav-item"
            :class="{ active: isActive(item.path) }"
          >
            {{ item.label }}
            <span v-if="item.badge && unread > 0" class="nav-badge">{{ unread > 99 ? '99+' : unread }}</span>
          </router-link>
        </nav>

        <el-dropdown trigger="click" @command="onCommand">
          <div class="user-chip">
            <el-avatar :size="30" :src="user.avatar || undefined" class="avatar">
              {{ (user.nickname || user.username || '客').slice(0, 1) }}
            </el-avatar>
            <span class="user-name">{{ user.nickname || user.username || '客户' }}</span>
            <el-icon><ArrowDown /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="/app/profile">个人资料</el-dropdown-item>
              <el-dropdown-item command="/app/password">修改密码</el-dropdown-item>
              <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>

    <main class="client-main">
      <router-view />
    </main>

    <footer class="client-foot">
      <span>光屿影像 · 摄影工作室预约管理系统</span>
    </footer>
  </div>
</template>

<style scoped>
.topbar {
  position: sticky;
  top: 0;
  z-index: 100;
  height: var(--bar-height);
}

.topbar-inner {
  max-width: 1320px;
  height: 100%;
  margin: 0 auto;
  padding: 0 var(--gap-lg);
  display: flex;
  align-items: center;
  gap: var(--gap-xl);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.brand-mark {
  width: 26px;
  height: 26px;
  border-radius: 7px;
  background: var(--ink-900);
  position: relative;
}

.brand-mark::after {
  content: '';
  position: absolute;
  inset: 7px;
  border-radius: 50%;
  border: 2px solid #fff;
  box-shadow: inset 0 0 0 3px var(--ink-900);
}

.brand-name {
  font-family: var(--font-serif);
  font-size: 16px;
  font-weight: 600;
  color: var(--ink-900);
  letter-spacing: 0.04em;
  white-space: nowrap;
}

.nav {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
}

.nav-item {
  position: relative;
  padding: 6px 14px;
  border-radius: 999px;
  font-size: 14px;
  color: var(--ink-600);
  transition: background 0.15s, color 0.15s;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.nav-item:hover {
  background: rgba(31, 31, 31, 0.05);
  color: var(--ink-900);
}

.nav-item.active {
  background: var(--ink-900);
  color: #fff;
}

.nav-badge {
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 9px;
  background: var(--accent);
  color: #fff;
  font-size: 11px;
  line-height: 18px;
  text-align: center;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 10px 4px 4px;
  border-radius: 999px;
  cursor: pointer;
  border: 1px solid var(--card-border);
  background: rgba(255, 255, 255, 0.7);
}

.user-chip:hover {
  border-color: var(--card-border-strong);
}

.avatar {
  background: var(--ink-200);
  color: var(--ink-700);
  font-size: 13px;
}

.user-name {
  font-size: 13px;
  color: var(--ink-800);
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.client-main {
  min-height: calc(100vh - var(--bar-height) - 60px);
}

.client-foot {
  padding: 20px;
  text-align: center;
  font-size: 12px;
  color: var(--ink-400);
}

@media (max-width: 900px) {
  .topbar-inner {
    gap: var(--gap-md);
    padding: 0 var(--gap-md);
  }
  .nav-item {
    padding: 6px 10px;
    font-size: 13px;
  }
  .user-name {
    display: none;
  }
}
</style>
