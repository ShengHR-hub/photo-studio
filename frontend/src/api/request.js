import axios from 'axios'
import { ElMessage } from 'element-plus'

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api',
  timeout: 30000
})

// PRD BR-USR-02：Axios 拦截器统一加 Authorization: Bearer 头
service.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('ps_token')
    if (token) {
      config.headers.Authorization = 'Bearer ' + token
    }
    return config
  },
  (error) => Promise.reject(error)
)

let redirecting = false

service.interceptors.response.use(
  (response) => {
    // 文件导出等非 JSON 响应直接返回
    if (response.config.responseType === 'blob') {
      return response
    }
    const body = response.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 0) {
        return body
      }
      if (body.code === 401) {
        handleUnauthorized()
        return Promise.reject(body)
      }
      // PRD 9.4：统一拦截错误并用 ElMessage 提示中文信息，不暴露堆栈
      if (!response.config.silent) {
        ElMessage.error(body.msg || '操作失败')
      }
      return Promise.reject(body)
    }
    return body
  },
  (error) => {
    if (error.response && error.response.status === 401) {
      handleUnauthorized()
      return Promise.reject(error)
    }
    const msg =
      (error.response && error.response.data && error.response.data.msg) ||
      (error.code === 'ECONNABORTED' ? '请求超时，请稍后重试' : '网络异常，请检查后端是否已启动')
    if (!error.config || !error.config.silent) {
      ElMessage.error(msg)
    }
    return Promise.reject(error)
  }
)

function handleUnauthorized() {
  if (redirecting) return
  redirecting = true
  localStorage.removeItem('ps_token')
  localStorage.removeItem('ps_user')
  const current = window.location.pathname + window.location.search
  if (!current.startsWith('/login')) {
    window.location.href = '/login?redirect=' + encodeURIComponent(current)
  }
  setTimeout(() => {
    redirecting = false
  }, 1500)
}

export default service
