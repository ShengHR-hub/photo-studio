import { createRouter, createWebHistory } from 'vue-router'
import { authStore, homePathOf } from '@/stores/auth'

const routes = [
  {
    path: '/',
    redirect: () => (authStore.state.token ? homePathOf(authStore.state.user) : '/login')
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/auth/Login.vue'),
    meta: { title: '登录', guestOnly: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/auth/Register.vue'),
    meta: { title: '注册', guestOnly: true }
  },
  {
    path: '/app',
    component: () => import('@/layouts/ClientLayout.vue'),
    meta: { role: 'CUSTOMER' },
    children: [
      { path: '', redirect: '/app/home' },
      { path: 'home', name: 'ClientHome', component: () => import('@/views/client/Home.vue'), meta: { title: '首页' } },
      { path: 'packages', name: 'ClientPackages', component: () => import('@/views/client/Packages.vue'), meta: { title: '套餐' } },
      { path: 'packages/:id', name: 'ClientPackageDetail', component: () => import('@/views/client/PackageDetail.vue'), meta: { title: '套餐详情' } },
      { path: 'booking', name: 'ClientBooking', component: () => import('@/views/client/Booking.vue'), meta: { title: '在线预约' } },
      { path: 'booking/result/:orderNo', name: 'ClientBookingResult', component: () => import('@/views/client/BookingResult.vue'), meta: { title: '预约成功' } },
      { path: 'orders', name: 'ClientOrders', component: () => import('@/views/client/Orders.vue'), meta: { title: '我的订单' } },
      { path: 'orders/:id', name: 'ClientOrderDetail', component: () => import('@/views/client/OrderDetail.vue'), meta: { title: '订单详情' } },
      { path: 'orders/:id/review', name: 'ClientReview', component: () => import('@/views/client/Review.vue'), meta: { title: '评价' } },
      { path: 'gallery', name: 'ClientGallery', component: () => import('@/views/client/Gallery.vue'), meta: { title: '样片作品集' } },
      { path: 'photographers', name: 'ClientPhotographers', component: () => import('@/views/client/Photographers.vue'), meta: { title: '摄影师' } },
      { path: 'messages', name: 'ClientMessages', component: () => import('@/views/client/Messages.vue'), meta: { title: '我的消息' } },
      { path: 'profile', name: 'ClientProfile', component: () => import('@/views/client/Profile.vue'), meta: { title: '个人资料' } },
      { path: 'password', name: 'ClientPassword', component: () => import('@/views/client/Password.vue'), meta: { title: '修改密码' } }
    ]
  },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { role: 'ADMIN' },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', name: 'AdminDashboard', component: () => import('@/views/admin/Dashboard.vue'), meta: { title: '工作台' } },
      { path: 'slots', name: 'AdminSlots', component: () => import('@/views/admin/Slots.vue'), meta: { title: '档期管理' } },
      { path: 'audit', name: 'AdminAudit', component: () => import('@/views/admin/Audit.vue'), meta: { title: '预约审核' } },
      { path: 'orders', name: 'AdminOrders', component: () => import('@/views/admin/Orders.vue'), meta: { title: '订单管理' } },
      { path: 'orders/:id', name: 'AdminOrderDetail', component: () => import('@/views/admin/OrderDetail.vue'), meta: { title: '订单详情' } },
      { path: 'categories', name: 'AdminCategories', component: () => import('@/views/admin/Categories.vue'), meta: { title: '套餐类型' } },
      { path: 'packages', name: 'AdminPackages', component: () => import('@/views/admin/Packages.vue'), meta: { title: '套餐管理' } },
      { path: 'packages/edit/:id', name: 'AdminPackageEdit', component: () => import('@/views/admin/PackageEdit.vue'), meta: { title: '编辑套餐' } },
      { path: 'packages/new', name: 'AdminPackageNew', component: () => import('@/views/admin/PackageEdit.vue'), meta: { title: '新增套餐' } },
      { path: 'photographers', name: 'AdminPhotographers', component: () => import('@/views/admin/Photographers.vue'), meta: { title: '摄影师管理' } },
      { path: 'banners', name: 'AdminBanners', component: () => import('@/views/admin/Banners.vue'), meta: { title: '轮播图管理' } },
      { path: 'customers', name: 'AdminCustomers', component: () => import('@/views/admin/Customers.vue'), meta: { title: '客户档案' } },
      { path: 'customers/:id', name: 'AdminCustomerDetail', component: () => import('@/views/admin/CustomerDetail.vue'), meta: { title: '档案详情' } },
      { path: 'reviews', name: 'AdminReviews', component: () => import('@/views/admin/Reviews.vue'), meta: { title: '评价管理' } },
      { path: 'users', name: 'AdminUsers', component: () => import('@/views/admin/Users.vue'), meta: { title: '客户账号' } },
      { path: 'settings', name: 'AdminSettings', component: () => import('@/views/admin/Settings.vue'), meta: { title: '系统参数' } },
      { path: 'password', name: 'AdminPassword', component: () => import('@/views/client/Password.vue'), meta: { title: '修改密码' } }
    ]
  },
  { path: '/403', name: 'Forbidden', component: () => import('@/views/error/403.vue'), meta: { title: '无权限' } },
  { path: '/:pathMatch(.*)*', name: 'NotFound', component: () => import('@/views/error/404.vue'), meta: { title: '页面不存在' } }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

/** PRD F-USR-06：前端路由守卫只用于体验，安全以后端为准 */
router.beforeEach((to) => {
  const token = authStore.state.token
  const user = authStore.state.user
  const needRole = to.matched.map((r) => r.meta && r.meta.role).filter(Boolean).pop()

  if (to.meta.guestOnly && token) {
    return homePathOf(user)
  }
  if (!needRole) {
    return true
  }
  if (!token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (needRole === 'ADMIN' && (!user || user.role !== 'ADMIN')) {
    return '/403'
  }
  if (needRole === 'CUSTOMER' && user && user.role === 'ADMIN') {
    return '/admin/dashboard'
  }
  return true
})

router.afterEach((to) => {
  const systemName = '光屿影像 · 摄影工作室预约管理系统'
  document.title = to.meta.title ? to.meta.title + ' · ' + systemName : systemName
})

export default router
