// 订单 12 态状态机字典：标签 + Element Plus 标签色，全站统一使用
export const ORDER_STATUS = {
  PENDING_PAY: { label: '待支付', type: 'warning' },
  PENDING_ACCEPT: { label: '待接单', type: 'warning' },
  ACCEPTED: { label: '已接单待拍摄', type: 'primary' },
  SHOT_DONE: { label: '拍摄完成', type: 'primary' },
  SELECTING: { label: '选片中', type: 'primary' },
  RETOUCHING: { label: '精修中', type: 'primary' },
  PENDING_ACCEPTANCE: { label: '待验收', type: 'warning' },
  REVISION_REQUESTED: { label: '返修中', type: 'warning' },
  COMPLETED: { label: '已完成', type: 'success' },
  CANCELLED: { label: '已取消', type: 'info' },
  DISPUTED: { label: '申诉中', type: 'danger' },
  ARBITRATED_REFUND: { label: '仲裁退款', type: 'danger' },
}

/** 状态取值兜底：未知状态原样展示 */
export function statusOf(status) {
  return ORDER_STATUS[status] || { label: status || '未知', type: 'info' }
}

/** 金额分转元的展示已由后端 DECIMAL 返回承担，这里只做千分位与两位小数 */
export function fmtPrice(value) {
  const num = Number(value)
  if (Number.isNaN(num)) return '0.00'
  return num.toFixed(2)
}

/** 时段字典 */
export const TIME_SLOTS = {
  MORNING: '上午 09:00–13:00',
  AFTERNOON: '下午 14:00–18:00',
}