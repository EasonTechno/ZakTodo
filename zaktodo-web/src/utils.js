// 通用工具函数

/**
 * 返回 YYYY-MM-DD 格式的今日日期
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
 * 周几标签
 */
export function weekdayLabels() {
  return ['一', '二', '三', '四', '五', '六', '日'];
}

/**
 * 分类配色映射（浅色版）：用于分类标签
 * - bg: 浅色玻璃背景
 * - color: 文字色（深色，保证对比度）
 * - border: 描边色（与主色同系）
 * - solid: 实心色（用于进度条/装饰点）
 */
export function categoryColor(category) {
  const map = {
    工作: {
      bg: 'rgba(79, 70, 229, 0.12)',
      color: '#4338ca',
      border: 'rgba(79, 70, 229, 0.26)',
      solid: '#4f46e5',
    },
    学习: {
      bg: 'rgba(14, 165, 233, 0.12)',
      color: '#075985',
      border: 'rgba(14, 165, 233, 0.28)',
      solid: '#0ea5e9',
    },
    生活: {
      bg: 'rgba(16, 185, 129, 0.12)',
      color: '#047857',
      border: 'rgba(16, 185, 129, 0.28)',
      solid: '#10b981',
    },
    运动: {
      bg: 'rgba(245, 158, 11, 0.14)',
      color: '#b45309',
      border: 'rgba(245, 158, 11, 0.3)',
      solid: '#f59e0b',
    },
    其他: {
      bg: 'rgba(236, 72, 153, 0.12)',
      color: '#9d174d',
      border: 'rgba(236, 72, 153, 0.28)',
      solid: '#ec4899',
    },
  };
  return map[category] || map['其他'];
}

export const CATEGORIES = ['工作', '学习', '生活', '运动', '其他'];
