/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: {
    extend: {
      colors: {
        // 浅色玻璃拟态主题：主色 Indigo 500，常见现代 UI 配色
        primary: '#6366f1', // 靛蓝主色（Indigo 500）
        secondary: '#8b5cf6', // 紫色辅助（Violet 500，仅用于分类等次要场景）
        accent: '#f59e0b', // 琥珀强调
        success: '#10b981',
        danger: '#ef4444',
        warning: '#f59e0b',
        ink: '#1e293b', // 文字主色（深蓝灰）
        'ink-soft': '#64748b', // 文字次色
        'ink-faint': '#94a3b8', // 文字浅色
      },
      fontFamily: {
        sans: ['"Plus Jakarta Sans"', '"Noto Sans SC"', 'system-ui', 'sans-serif'],
        display: ['"Fraunces"', 'Georgia', 'serif'],
        mono: ['"Fraunces"', 'Georgia', 'serif'],
      },
      backgroundImage: {
        // 品牌渐变：靛蓝同色相深浅过渡
        'gradient-primary': 'linear-gradient(135deg, #4f46e5 0%, #6366f1 100%)',
        // 背景浅色纯色（粒子云提供色彩层次）
        'gradient-warm': 'linear-gradient(135deg, #fafaf9 0%, #f1f5f9 100%)',
      },
      boxShadow: {
        // 玻璃阴影：中性深色，克制高级
        glass: '0 4px 24px rgba(15, 23, 42, 0.06), 0 1px 2px rgba(15, 23, 42, 0.04), inset 0 1px 0 rgba(255, 255, 255, 0.9)',
        'glass-lg': '0 8px 32px rgba(15, 23, 42, 0.08), 0 2px 4px rgba(15, 23, 42, 0.06), inset 0 1px 0 rgba(255, 255, 255, 1)',
        'glow-primary': '0 8px 28px rgba(99, 102, 241, 0.22)',
      },
      transitionTimingFunction: {
        'soft': 'cubic-bezier(0.22, 1, 0.36, 1)',
      },
    },
  },
  plugins: [],
}
