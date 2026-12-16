<script setup>
import { onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { authStore } from '@/stores/auth'
import { clientApi } from '@/api'

const route = useRoute()

async function refreshUnread() {
  if (!authStore.state.token || authStore.isAdmin.value) return
  try {
    const res = await clientApi.unreadCount()
    authStore.setUnread((res.data && res.data.unreadCount) || 0)
  } catch {
    /* 未读数失败不影响页面 */
  }
}

onMounted(refreshUnread)
watch(() => route.fullPath, refreshUnread)
</script>

<template>
  <router-view />
</template>
