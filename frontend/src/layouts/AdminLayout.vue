<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authStore } from '@/stores/auth'
import { publicApi } from '@/api'

const route = useRoute()
const router = useRouter()

const groups = [
  {
    title: '概览',
    items: [{ path: '/admin/dashboard', label: '工作台', icon: 'DataBoard' }]
  },
  {
    title: '预约管理',
    items: [
      { path: '/admin/audit', label: '预约审核', icon: 'Stamp' },
      { path: '/admin/slots', label: '档期管理', icon: 'Calendar' },
      { path: '/admin/orders', label: '订单管理', icon: 'Tickets' }
    ]
  },
  {
    title: '内容管理',
    items: [
      { path: '/admin/categories', label: '套餐类型', icon: 'Menu' },
      { path: '/admin/packages', label: '套餐管理', icon: 'Goods' },
      { path: '/admin/photographers', label: '摄影师', icon: 'Camera' },
      { path: '/admin/banners', label: '轮播图', icon: 'Picture' }
    ]
  },
  {
    title: '客户管理',
    items: [
      { path: '/admin/customers', label: '客户档案', icon: 'User' },
      { path: '/admin/reviews', label: '评价管理', icon: 'ChatDotSquare' },
      { path: '/admin/users', label: '客户账号', icon: 'UserFilled' }
    ]
  },
  {
    title: '系统',
    items: [{ path: '/admin/settings', label: '系统参数', icon: 'Setting' }]
  }
]

const collapsed = ref(false)
const user = computed(() => authStore.state.user || {})
const pageTitle = computed(() => route.meta.title || '管理后台')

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
    /* 门店信息失败不影响后台 */
  }
})
</script>

<template>
  <div class="app-bg" />
  <div class="app-shell admin-shell" :class="{ collapsed }">
    <aside class="glass-sidebar side">
      <div class="side-brand">
        <span class="brand-mark" />
        <span v-show="!collapsed" class="brand-name">光屿影像 ·<br />摄影工作室预约管理系统</span>
      </div>

      <nav class="side-nav">
        <div v-for="g in groups" :key="g.title" class="nav-group">
          <div v-show="!collapsed" class="nav-group-title">{{ g.title }}</div>
          <router-link
            v-for="item in g.items"
            :key="item.path"
            :to="item.path"
            class="nav-item"
            :class="{ active: isActive(item.path) }"
            :title="collapsed ? item.label : undefined"
          >
            <el-icon class="nav-icon"><component :is="item.icon" /></el-icon>
            <span v-show="!collapsed">{{ item.label }}</span>
          </router-link>
        </div>
      </nav>
    </aside>

    <div class="admin-body">
      <header class="glass-bar admin-topbar">
        <div class="topbar-left">
          <el-button text class="collapse-btn" @click="collapsed = !collapsed">
            <el-icon><Expand v-if="collapsed" /><Fold v-else /></el-icon>
          </el-button>
          <h1 class="topbar-title">{{ pageTitle }}</h1>
        </div>

        <el-dropdown trigger="click" @command="onCommand">
          <div class="user-chip">
            <el-avatar :size="30" :src="user.avatar || undefined" class="avatar">
              {{ (user.nickname || user.username || '管').slice(0, 1) }}
            </el-avatar>
            <span class="user-name">{{ user.nickname || user.username || '管理员' }}</span>
            <el-icon><ArrowDown /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="/admin/password">修改密码</el-dropdown-item>
              <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </header>

      <main class="admin-main">
        <router-view />
      </main>
    </div>
  </div>
</template>

<style scoped>
.admin-shell {
  display: flex;
  min-height: 100vh;
}

.side {
  position: sticky;
  top: 0;
  height: 100vh;
  width: var(--sidebar-width);
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  transition: width 0.2s ease;
  z-index: 20;
}

.admin-shell.collapsed .side {
  width: 64px;
}

.side-brand {
  height: var(--bar-height);
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 14px;
  border-bottom: 1px solid var(--card-border);
  flex-shrink: 0;
}

.brand-mark {
  width: 26px;
  height: 26px;
  border-radius: 7px;
  background: var(--ink-900);
  position: relative;
  flex-shrink: 0;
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
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0;
  color: var(--ink-900);
  white-space: nowrap;
  line-height: 1.35;
}

.side-nav {
  flex: 1;
  overflow-y: auto;
  padding: 12px 10px 24px;
}

.nav-group {
  margin-bottom: 14px;
}

.nav-group-title {
  padding: 4px 10px 6px;
  font-size: 11px;
  letter-spacing: 0.08em;
  color: var(--ink-400);
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: var(--radius-sm);
  font-size: 13.5px;
  color: var(--ink-600);
  white-space: nowrap;
  transition: background 0.15s, color 0.15s;
}

.nav-item:hover {
  background: rgba(31, 31, 31, 0.05);
  color: var(--ink-900);
}

.nav-item.active {
  background: var(--ink-900);
  color: #fff;
}

.nav-icon {
  font-size: 16px;
  flex-shrink: 0;
}

.admin-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.admin-topbar {
  position: sticky;
  top: 0;
  z-index: 10;
  height: var(--bar-height);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--gap-lg);
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.collapse-btn {
  font-size: 17px;
  color: var(--ink-600);
}

.topbar-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--ink-900);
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

.avatar {
  background: var(--ink-200);
  color: var(--ink-700);
  font-size: 13px;
}

.user-name {
  font-size: 13px;
  color: var(--ink-800);
}

.admin-main {
  flex: 1;
  padding: var(--gap-lg);
  min-width: 0;
}

@media (max-width: 900px) {
  .side {
    width: 64px;
  }
  .brand-name,
  .nav-group-title,
  .nav-item span {
    display: none !important;
  }
  .user-name {
    display: none;
  }
}
</style>
