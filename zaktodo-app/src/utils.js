// 通用工具函数

/**
 * 返回 YYYY-MM-DD 格式的今日日期
 * @param {number} offsetDays - 相对今天的天数偏移
 */
export function todayStr(offsetDays = 0) {
  const d = new Date();
  if (offsetDays) d.setDate(d.getDate() + offsetDays);
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

/**
 * 中文友好日期：今天/明天/昨天/格式化
 */
export function friendlyDate(dateStr) {
  if (!dateStr) return '';
  const today = todayStr(0);
  const tomorrow = todayStr(1);
  const yesterday = todayStr(-1);
  if (dateStr === today) return '今天';
  if (dateStr === tomorrow) return '明天';
  if (dateStr === yesterday) return '昨天';
  return dateStr;
}

/**
 * 格式化日期为「M月D日 周X」
 */
export function formatFullDate(dateStr) {
  if (!dateStr) return '';
  const d = new Date(dateStr);
  if (Number.isNaN(d.getTime())) return dateStr;
  const weekLabels = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];
  return `${d.getMonth() + 1}月${d.getDate()}日 ${weekLabels[d.getDay()]}`;
}

/**
 * 获取本周一到本周日的日期数组
 */
export function getWeekDates() {
  const d = new Date();
  const day = d.getDay(); // 0=周日
  const diff = day === 0 ? -6 : 1 - day;
  const monday = new Date(d);
  monday.setDate(d.getDate() + diff);
  const dates = [];
  for (let i = 0; i < 7; i++) {
    const cur = new Date(monday);
    cur.setDate(monday.getDate() + i);
    const y = cur.getFullYear();
    const m = String(cur.getMonth() + 1).padStart(2, '0');
    const dd = String(cur.getDate()).padStart(2, '0');
    dates.push(`${y}-${m}-${dd}`);
  }
  return dates;
}

/**
 * 周几标签（周一到周日）
 */
export function weekdayLabels() {
  return ['一', '二', '三', '四', '五', '六', '日'];
}

/**
 * 分类配色映射（浅色版）：用于浅色背景上的分类标签
 * 返回 { bg, color, border }
 * - color 使用 600 系深色，确保浅底可读
 */
export function categoryColor(category) {
  const map = {
    工作: { bg: 'rgba(99,102,241,0.12)', color: '#4f46e5', border: 'rgba(99,102,241,0.32)' },
    学习: { bg: 'rgba(59,130,246,0.12)', color: '#2563eb', border: 'rgba(59,130,246,0.32)' },
    生活: { bg: 'rgba(16,185,129,0.12)', color: '#059669', border: 'rgba(16,185,129,0.32)' },
    运动: { bg: 'rgba(245,158,11,0.12)', color: '#d97706', border: 'rgba(245,158,11,0.32)' },
    其他: { bg: 'rgba(236,72,153,0.12)', color: '#db2777', border: 'rgba(236,72,153,0.32)' },
  };
  return map[category] || map['其他'];
}

export const CATEGORIES = ['工作', '学习', '生活', '运动', '其他'];
