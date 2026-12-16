/** 统一格式化工具 */

export function yuan(v) {
  if (v === null || v === undefined || v === '') return '-'
  const n = Number(v)
  if (Number.isNaN(n)) return '-'
  return n.toFixed(2)
}

export function dateText(v) {
  if (!v) return '-'
  return String(v).slice(0, 10)
}

export function timeText(v) {
  if (!v) return '-'
  return String(v).replace('T', ' ').slice(0, 16)
}

const WEEK = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

/** 后端 SlotCalendarDayVO.weekday 为 ISO 星期（1=周一 … 7=周日） */
const WEEK_ISO = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']

export function weekdayLabel(iso) {
  return WEEK_ISO[(Number(iso) || 1) - 1] || ''
}

/** 档期显示状态 → 中文（与后端 SlotDisplayState 一致） */
export const SLOT_STATE_LABEL = {
  AVAILABLE: '可预约',
  PENDING: '待审核',
  CONFIRMED: '已确认',
  FULL: '已约满',
  CLOSED: '已关闭'
}

export function slotStateLabel(state) {
  return SLOT_STATE_LABEL[state] || state || '-'
}

export function weekdayOf(dateStr) {
  if (!dateStr) return ''
  const d = new Date(String(dateStr).slice(0, 10) + 'T00:00:00')
  return WEEK[d.getDay()] || ''
}

export function shortDate(dateStr) {
  if (!dateStr) return ''
  const s = String(dateStr).slice(0, 10)
  return s.slice(5).replace('-', '/')
}

export function periodLabel(period) {
  return period === 'AM' ? '上午' : period === 'PM' ? '下午' : period || '-'
}

export function periodTime(period) {
  return period === 'AM' ? '09:00–12:00' : period === 'PM' ? '14:00–17:30' : ''
}

/** 后端把 LocalTime 序列化成 "09:00:00"，展示时去掉秒 */
export function shortTime(t) {
  return t ? String(t).slice(0, 5) : ''
}

/** 后端把多值字段拼成 " / " 或 "," 分隔的字符串，这里还原成数组 */
export function splitNames(v) {
  if (!v) return []
  if (Array.isArray(v)) return v
  return String(v)
    .split(/\s*\/\s*|,/)
    .map((s) => s.trim())
    .filter(Boolean)
}

/** 订单状态 → 徽标类型 */
export function statusTagType(status) {
  switch (Number(status)) {
    case 10:
      return 'warning'
    case 20:
      return 'primary'
    case 30:
    case 40:
      return 'info'
    case 50:
      return 'success'
    case 60:
      return 'success'
    case 90:
    case 91:
      return 'danger'
    default:
      return 'info'
  }
}

/** 与后端 OrderService.applyTab 的 tab 取值一一对应 */
export const ORDER_TABS = [
  { key: 'all', label: '全部' },
  { key: 'pending', label: '待审核' },
  { key: 'shoot', label: '待拍摄' },
  { key: 'select', label: '待选片' },
  { key: 'deliver', label: '待交付' },
  { key: 'review', label: '待评价' },
  { key: 'done', label: '已完成' },
  { key: 'closed', label: '已取消·驳回' }
]

export const DEPOSIT_STATUS = [
  { value: 0, label: '未收' },
  { value: 1, label: '已收' },
  { value: 2, label: '已退' }
]

export const DEPOSIT_LABEL = { 0: '未收', 1: '已收', 2: '已退' }

export const STYLE_TAGS = ['清新', '日系', '韩系', '复古', '胶片', '中式', '森系', '简约', '纪实', '夜景']

export const REJECT_REASONS = ['摄影师临时有事', '信息不完整', '门店安排调整', '档期冲突']

export const CANCEL_REASONS = ['客户要求', '爽约', '门店原因', '档期调整']

export const CLOSE_REASONS = ['门店休息', '摄影师请假', '其他']

export const CHANNELS = [
  { value: 1, label: '电话' },
  { value: 2, label: '微信' },
  { value: 3, label: '到店' },
  { value: 4, label: '其他' }
]

/** 后端返回的 actions 字符串 → 前端按钮 */
export const ACTION_LABEL = {
  cancel: '取消预约',
  review: '去评价',
  approve: '审核通过',
  reject: '驳回',
  shoot: '标记已拍摄',
  select: '登记选片',
  deliver: '登记交付',
  deposit: '定金登记',
  reschedule: '改期'
}

export function fileNameOf(disposition, fallback) {
  if (!disposition) return fallback
  const m = /filename\*?=(?:UTF-8'')?"?([^";]+)"?/i.exec(disposition)
  return m ? decodeURIComponent(m[1]) : fallback
}

export function downloadBlob(response, fallbackName) {
  const disposition = response.headers && response.headers['content-disposition']
  const name = fileNameOf(disposition, fallbackName)
  const blob = new Blob([response.data], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = name
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  URL.revokeObjectURL(url)
}
