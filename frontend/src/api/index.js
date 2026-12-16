import request from './request'

export const authApi = {
  login: (data) => request.post('/auth/login', data),
  register: (data) => request.post('/auth/register', data),
  changePassword: (data) => request.put('/auth/password', data),
  me: () => request.get('/auth/me')
}

export const publicApi = {
  home: () => request.get('/client/public/home'),
  categories: () => request.get('/client/public/categories'),
  packages: (params) => request.get('/client/public/packages', { params }),
  packageDetail: (id) => request.get(`/client/public/packages/${id}`),
  slots: (params) => request.get('/client/public/slots', { params }),
  calendar: (params) => request.get('/client/public/slots/calendar', { params }),
  photographers: () => request.get('/client/public/photographers'),
  gallery: (params) => request.get('/client/public/gallery', { params }),
  banners: () => request.get('/client/public/banners'),
  shop: () => request.get('/client/public/shop')
}

export const clientApi = {
  home: () => request.get('/client/home'),
  orders: (params) => request.get('/client/orders', { params }),
  orderDetail: (id) => request.get(`/client/orders/${id}`),
  submitBooking: (data) => request.post('/client/orders', data),
  cancelOrder: (id, data) => request.put(`/client/orders/${id}/cancel`, data || {}),
  submitReview: (id, data) => request.post(`/client/orders/${id}/review`, data),
  profile: () => request.get('/client/profile'),
  account: () => request.get('/client/profile/account'),
  updateProfile: (data) => request.put('/client/profile', data),
  messages: (params) => request.get('/client/messages', { params }),
  unreadCount: () => request.get('/client/messages/unread-count', { silent: true }),
  markRead: (id) => request.put(`/client/messages/${id}/read`),
  markAllRead: () => request.put('/client/messages/read-all')
}

export const adminApi = {
  dashboard: () => request.get('/admin/dashboard'),

  // 档期
  slotPage: (params) => request.get('/admin/slots', { params }),
  slotWeek: (params) => request.get('/admin/slots/week', { params }),
  slotCreate: (data) => request.post('/admin/slots', data),
  slotBatch: (data) => request.post('/admin/slots/batch', data),
  slotStatus: (id, data) => request.put(`/admin/slots/${id}/status`, data),
  slotDelete: (id) => request.delete(`/admin/slots/${id}`),
  slotExport: (params) => request.get('/admin/slots/export', { params, responseType: 'blob' }),

  // 订单
  orderPage: (params) => request.get('/admin/orders', { params }),
  orderPending: (params) => request.get('/admin/orders/pending', { params }),
  orderDetail: (id) => request.get(`/admin/orders/${id}`),
  orderExport: (params) => request.get('/admin/orders/export', { params, responseType: 'blob' }),
  approve: (id, data) => request.put(`/admin/orders/${id}/approve`, data || {}),
  batchApprove: (data) => request.put('/admin/orders/batch-approve', data),
  reject: (id, data) => request.put(`/admin/orders/${id}/reject`, data),
  shoot: (id, data) => request.put(`/admin/orders/${id}/shoot`, data || {}),
  select: (id, data) => request.put(`/admin/orders/${id}/select`, data),
  deliver: (id, data) => request.put(`/admin/orders/${id}/deliver`, data),
  cancel: (id, data) => request.put(`/admin/orders/${id}/cancel`, data),
  deposit: (id, data) => request.put(`/admin/orders/${id}/deposit`, data),
  reschedule: (id, data) => request.put(`/admin/orders/${id}/reschedule`, data),

  // 套餐与类型
  categoryList: () => request.get('/admin/categories'),
  categoryCreate: (data) => request.post('/admin/categories', data),
  categoryUpdate: (id, data) => request.put(`/admin/categories/${id}`, data),
  categoryStatus: (id, data) => request.put(`/admin/categories/${id}/status`, data),
  categoryDelete: (id) => request.delete(`/admin/categories/${id}`),

  packagePage: (params) => request.get('/admin/packages', { params }),
  packageDetail: (id) => request.get(`/admin/packages/${id}`),
  packageCreate: (data) => request.post('/admin/packages', data),
  packageUpdate: (id, data) => request.put(`/admin/packages/${id}`, data),
  packageStatus: (id, data) => request.put(`/admin/packages/${id}/status`, data),
  packageRecommend: (id, data) => request.put(`/admin/packages/${id}/recommend`, data),
  packageDelete: (id) => request.delete(`/admin/packages/${id}`),

  sampleList: (packageId) => request.get('/admin/samples', { params: { packageId } }),
  sampleCreate: (packageId, data) => request.post('/admin/samples', data, { params: { packageId } }),
  sampleUpdate: (id, data) => request.put(`/admin/samples/${id}`, data),
  sampleFeatured: (id, data) => request.put(`/admin/samples/${id}/featured`, data),
  sampleCover: (id) => request.put(`/admin/samples/${id}/cover`),
  sampleSort: (packageId, data) => request.put('/admin/samples/sort', data, { params: { packageId } }),
  sampleDelete: (id) => request.delete(`/admin/samples/${id}`),

  // 摄影师
  photographerList: () => request.get('/admin/photographers'),
  photographerCreate: (data) => request.post('/admin/photographers', data),
  photographerUpdate: (id, data) => request.put(`/admin/photographers/${id}`, data),
  photographerStatus: (id, data) => request.put(`/admin/photographers/${id}/status`, data),
  photographerDisableImpact: (id) => request.get(`/admin/photographers/${id}/disable-impact`),
  photographerDelete: (id) => request.delete(`/admin/photographers/${id}`),

  // 轮播图
  bannerList: () => request.get('/admin/banners'),
  bannerCreate: (data) => request.post('/admin/banners', data),
  bannerUpdate: (id, data) => request.put(`/admin/banners/${id}`, data),
  bannerDelete: (id) => request.delete(`/admin/banners/${id}`),

  // 客户档案
  customerPage: (params) => request.get('/admin/customers', { params }),
  customerDetail: (id) => request.get(`/admin/customers/${id}`),
  customerCreate: (data) => request.post('/admin/customers', data),
  customerUpdate: (id, data) => request.put(`/admin/customers/${id}`, data),
  noteCreate: (id, data) => request.post(`/admin/customers/${id}/notes`, data),
  noteDelete: (noteId) => request.delete(`/admin/customers/notes/${noteId}`),

  // 评价
  reviewPage: (params) => request.get('/admin/reviews', { params }),
  reviewVisible: (id, data) => request.put(`/admin/reviews/${id}/visible`, data),
  reviewReply: (id, data) => request.put(`/admin/reviews/${id}/reply`, data),

  // 用户
  userPage: (params) => request.get('/admin/users', { params }),
  userStatus: (id, data) => request.put(`/admin/users/${id}/status`, data),
  userResetPassword: (id) => request.post(`/admin/users/${id}/reset-password`),

  // 系统参数
  settings: () => request.get('/admin/settings'),
  updateSettings: (data) => request.put('/admin/settings', data),

  // 上传
  upload: (file, folder) => {
    const fd = new FormData()
    fd.append('file', file)
    return request.post('/admin/files/upload', fd, {
      params: { folder },
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}
