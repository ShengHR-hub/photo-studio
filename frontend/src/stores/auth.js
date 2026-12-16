import { reactive, computed } from 'vue'

const state = reactive({
  token: localStorage.getItem('ps_token') || '',
  user: JSON.parse(localStorage.getItem('ps_user') || 'null'),
  unreadCount: 0
})

export const authStore = {
  state,
  isLoggedIn: computed(() => !!state.token),
  role: computed(() => (state.user ? state.user.role : '')),
  isAdmin: computed(() => !!state.user && state.user.role === 'ADMIN'),

  setSession(token, user) {
    state.token = token
    state.user = user
    localStorage.setItem('ps_token', token)
    localStorage.setItem('ps_user', JSON.stringify(user))
  },

  setUser(user) {
    state.user = user
    localStorage.setItem('ps_user', JSON.stringify(user))
  },

  clear() {
    state.token = ''
    state.user = null
    state.unreadCount = 0
    localStorage.removeItem('ps_token')
    localStorage.removeItem('ps_user')
  },

  setUnread(n) {
    state.unreadCount = n || 0
  }
}

/** PRD 6.2：登录后按角色跳转 */
export function homePathOf(user) {
  return user && user.role === 'ADMIN' ? '/admin/dashboard' : '/app/home'
}
