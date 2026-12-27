import React from 'react';

// 左侧固定侧边栏：Logo / 快速统计 / 导航 / 同步状态
function Sidebar({ activePage, onChangePage, stats, syncState, apiBase }) {
  // 快速统计：今日待完成 / 今日已完成 / 本周完成
  const todayTotal = stats?.todayTotal || 0;
  const todayCompleted = stats?.todayCompleted || 0;
  const pendingToday = Math.max(0, todayTotal - todayCompleted);
  const weekCompleted = stats?.weekCompleted || 0;

  const navItems = [
    { id: 'todos', label: '待办事项', desc: 'Tasks', icon: TodoIcon },
    { id: 'stats', label: '统计数据', desc: 'Insights', icon: ChartIcon },
    { id: 'settings', label: '设置', desc: 'Preferences', icon: GearIcon },
  ];

  return (
    <aside className="w-[280px] shrink-0 h-screen sticky top-0 p-4 flex flex-col gap-4">
      {/* Logo 区域 */}
      <div className="glass-panel p-5 flex items-center gap-3 animate-fade-in-up">
        <div
          className="w-12 h-12 rounded-2xl flex items-center justify-center shrink-0 relative overflow-hidden"
          style={{
            background: '#4f46e5',
            boxShadow:
              '0 6px 18px rgba(79, 70, 229, 0.28), inset 0 1px 0 rgba(255, 255, 255, 0.22)',
          }}
        >
          {/* 内部高光：保留作为品牌签名细节 */}
          <span
            className="absolute -top-1 -left-1 w-6 h-6 rounded-full opacity-40"
            style={{ background: 'radial-gradient(circle, rgba(255,255,255,0.7) 0%, transparent 70%)' }}
          />
          <span className="font-display text-2xl font-black text-white relative z-10" style={{ fontStyle: 'italic' }}>
            Z
          </span>
        </div>
        <div className="min-w-0">
          <h1 className="font-display text-xl font-bold tracking-tight text-ink leading-none">
            <span className="text-gradient">ZakTodo</span>
          </h1>
          <p className="text-[11px] text-ink-faint mt-1.5 tracking-wide uppercase">待办 · 多端互通</p>
        </div>
      </div>

      {/* 快速统计 */}
      <div className="glass-panel p-5 animate-fade-in-up" style={{ animationDelay: '60ms' }}>
        <div className="flex items-center justify-between mb-3">
          <p className="text-[10px] text-ink-faint uppercase tracking-[0.18em] font-semibold">概览</p>
          <span className="text-[10px] text-ink-faint">Today</span>
        </div>
        <div className="space-y-2.5">
          <QuickStatRow label="今日待办" value={pendingToday} solid="#4f46e5" />
          <QuickStatRow label="今日完成" value={todayCompleted} solid="#10b981" />
          <QuickStatRow label="本周完成" value={weekCompleted} solid="#f59e0b" />
        </div>
      </div>

      {/* 导航菜单 */}
      <nav className="glass-panel p-3 flex-1 animate-fade-in-up" style={{ animationDelay: '120ms' }}>
        <p className="text-[10px] text-ink-faint uppercase tracking-[0.18em] font-semibold mb-2 px-3 pt-2">
          导航
        </p>
        <ul className="space-y-1">
          {navItems.map((item) => {
            const active = activePage === item.id;
            const Icon = item.icon;
            return (
              <li key={item.id} className="relative">
                <button
                  onClick={() => onChangePage(item.id)}
                  className={`relative w-full flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition-all duration-200 ${
                    active
                      ? 'text-ink'
                      : 'text-ink-soft hover:text-ink'
                  }`}
                  style={{
                    background: active
                      ? 'rgba(79, 70, 229, 0.10)'
                      : 'transparent',
                    border: active
                      ? '1px solid rgba(79, 70, 229, 0.20)'
                      : '1px solid transparent',
                  }}
                >
                  {/* 活跃左侧彩色指示条：纯靛蓝实色，去除紫渐变和发光 */}
                  {active && (
                    <span
                      className="absolute left-0 top-1/2 -translate-y-1/2 w-[3px] h-5 rounded-full"
                      style={{
                        background: '#4f46e5',
                      }}
                    />
                  )}
                  <span
                    className={`w-7 h-7 rounded-lg flex items-center justify-center transition-colors ${
                      active ? 'text-primary' : 'text-ink-faint'
                    }`}
                    style={{
                      background: active ? 'rgba(79, 70, 229, 0.12)' : 'rgba(255, 255, 255, 0.4)',
                    }}
                  >
                    <Icon />
                  </span>
                  <span className="flex-1 text-left">{item.label}</span>
                </button>
              </li>
            );
          })}
        </ul>
      </nav>

      {/* 同步状态 */}
      <div className="glass-panel p-4 animate-fade-in-up" style={{ animationDelay: '180ms' }}>
        <div className="flex items-center gap-2 mb-2">
          <span
            className={`inline-block w-2 h-2 rounded-full ${
              syncState === 'synced'
                ? 'bg-success'
                : syncState === 'syncing'
                ? 'bg-warning animate-sync-pulse'
                : syncState === 'error'
                ? 'bg-danger'
                : 'bg-ink-faint'
            }`}
          />
          <span className="text-xs text-ink-soft font-medium">
            {syncState === 'synced' && '已同步'}
            {syncState === 'syncing' && '同步中…'}
            {syncState === 'error' && '同步失败'}
            {syncState === 'idle' && '未同步'}
          </span>
          <span className="ml-auto text-[10px] text-ink-faint uppercase tracking-wider">
            {syncState === 'synced' ? 'Online' : syncState === 'syncing' ? 'Sync' : syncState === 'error' ? 'Error' : 'Idle'}
          </span>
        </div>
        <p className="text-[11px] text-ink-faint leading-relaxed truncate font-mono" title={apiBase}>
          {apiBase}
        </p>
      </div>
    </aside>
  );
}

// 快速统计行
function QuickStatRow({ label, value, solid }) {
  return (
    <div className="flex items-center justify-between">
      <div className="flex items-center gap-2.5">
        <span
          className="inline-block w-1 h-5 rounded-full"
          style={{
            background: solid,
            boxShadow: `0 0 6px ${solid}55`,
          }}
        />
        <span className="text-[13px] text-ink-soft">{label}</span>
      </div>
      <span className="font-num text-xl font-semibold text-ink tabular-nums">
        {value}
      </span>
    </div>
  );
}

// 内联图标组件（线条风格）
function TodoIcon() {
  return (
    <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M9 11l3 3L22 4" />
      <path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11" />
    </svg>
  );
}
function ChartIcon() {
  return (
    <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <line x1="18" y1="20" x2="18" y2="10" />
      <line x1="12" y1="20" x2="12" y2="4" />
      <line x1="6" y1="20" x2="6" y2="14" />
    </svg>
  );
}
function GearIcon() {
  return (
    <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <circle cx="12" cy="12" r="3" />
      <path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1 0 2.83 2 2 0 0 1-2.83 0l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83 0 2 2 0 0 1 0-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1-2-2 2 2 0 0 1 2-2h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 0-2.83 2 2 0 0 1 2.83 0l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 2-2 2 2 0 0 1 2 2v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 0 2 2 0 0 1 0 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 2 2 2 2 0 0 1-2 2h-.09a1.65 1.65 0 0 0-1.51 1z" />
    </svg>
  );
}

export default Sidebar;
