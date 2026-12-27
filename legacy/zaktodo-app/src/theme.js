// 共享浅色主题配置
// 与 Web 端 (zaktodo-web/src/index.css + tailwind.config.js) 保持一致
// 参考 Apple HIG 浅色玻璃拟态设计

export const theme = {
  // 背景与玻璃
  bg: '#f8fafc', // 浅色背景（Slate 50）
  glass: 'rgba(255, 255, 255, 0.65)', // 玻璃容器底色
  glassPanel: 'rgba(255, 255, 255, 0.55)', // 大块玻璃面板
  glassCard: 'rgba(255, 255, 255, 0.62)', // 卡片玻璃
  glassBorder: 'rgba(255, 255, 255, 0.8)', // 玻璃边框高光
  glassBorderSoft: 'rgba(255, 255, 255, 0.78)',
  glassInputBg: 'rgba(255, 255, 255, 0.7)', // 输入框背景
  glassInputFocusBg: 'rgba(255, 255, 255, 0.92)',

  // 文字色
  text: '#1e293b', // 主文字（Slate 800）
  textSoft: '#64748b', // 次文字（Slate 500）
  textFaint: '#94a3b8', // 浅文字（Slate 400）
  textInverse: '#ffffff', // 反白文字
  placeholder: 'rgba(100, 116, 139, 0.6)', // 占位符

  // 主色与状态色
  primary: '#6366f1', // Indigo 500
  primaryDark: '#4f46e5', // Indigo 600（按下/悬浮）
  primarySoft: 'rgba(99, 102, 241, 0.12)', // 主色浅底
  primaryBorder: 'rgba(99, 102, 241, 0.22)',
  primaryBorderStrong: 'rgba(99, 102, 241, 0.50)',
  primaryGlow: 'rgba(99, 102, 241, 0.22)',
  secondary: '#8b5cf6', // Violet 500
  success: '#10b981', // Emerald 500
  danger: '#ef4444', // Red 500
  warning: '#f59e0b', // Amber 500

  // 边框与分割
  border: 'rgba(15, 23, 42, 0.06)',
  borderSoft: 'rgba(15, 23, 42, 0.04)',
  borderStrong: 'rgba(15, 23, 42, 0.12)',
  divider: 'rgba(15, 23, 42, 0.06)',

  // 阴影（与 Web 端 boxShadow.glass 对齐）
  // 注意：安卓上 elevation 会创建方形阴影，与 borderRadius 不兼容
  // 所以 elevation 设为 0，仅用 iOS 的 shadow 属性
  shadow: {
    glass: {
      shadowColor: '#0f172a',
      shadowOffset: { width: 0, height: 4 },
      shadowOpacity: 0.06,
      shadowRadius: 24,
      elevation: 0,
    },
    glassLg: {
      shadowColor: '#0f172a',
      shadowOffset: { width: 0, height: 8 },
      shadowOpacity: 0.08,
      shadowRadius: 32,
      elevation: 0,
    },
    glow: {
      shadowColor: '#6366f1',
      shadowOffset: { width: 0, height: 4 },
      shadowOpacity: 0.20,
      shadowRadius: 16,
      elevation: 0,
    },
    fab: {
      shadowColor: '#6366f1',
      shadowOffset: { width: 0, height: 4 },
      shadowOpacity: 0.30,
      shadowRadius: 12,
      elevation: 0,
    },
  },

  // 粒子云配置（与 Web 端 .particle-1 ~ .particle-4 对齐）
  // RN 没有 CSS filter:blur，使用低透明度 LinearGradient 近似
  particles: [
    { color: 'rgba(99, 102, 241, 0.18)', size: 500, position: { top: -120, left: -120 } }, // 靛蓝
    { color: 'rgba(168, 85, 247, 0.14)', size: 400, position: { top: '32%', right: -100 } }, // 紫
    { color: 'rgba(59, 130, 246, 0.14)', size: 450, position: { bottom: -120, left: '30%' } }, // 蓝
    { color: 'rgba(236, 72, 153, 0.10)', size: 350, position: { top: '52%', left: '8%' } }, // 粉
  ],

  // 圆角
  radius: {
    sm: 10,
    md: 12,
    lg: 16,
    xl: 18,
    xxl: 24,
    pill: 999,
  },

  // 缓动函数（参考 Web 端 cubic-bezier(0.22, 1, 0.36, 1)）
  easing: 'cubic-bezier(0.22, 1, 0.36, 1)',
};

export default theme;
