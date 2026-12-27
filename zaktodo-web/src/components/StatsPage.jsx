import React, { useMemo } from 'react';
import { getWeekDates, weekdayLabels, categoryColor, CATEGORIES } from '../utils.js';

// 统计数据页面：4 个卡片 + 本周柱状图 + 分类进度条
function StatsPage({ stats, todos, loading }) {
  const weekDates = useMemo(() => getWeekDates(), []);
  const weekLabels = weekdayLabels();

  // 计算本周每日完成数（基于 todos 的 date 与 completed）
  const weekData = useMemo(() => {
    const map = new Map();
    for (const d of weekDates) map.set(d, 0);
    for (const t of todos || []) {
      if (t.completed && map.has(t.date)) {
        map.set(t.date, map.get(t.date) + 1);
      }
    }
    return weekDates.map((d) => map.get(d) || 0);
  }, [weekDates, todos]);

  const maxWeek = Math.max(1, ...weekData);
  const weekTotal = weekData.reduce((s, n) => s + n, 0);

  // 卡片数据：使用 Fraunces 大数字 + 实色图标背景（去除跨色相渐变）
  const cards = [
    {
      label: '本周完成',
      value: stats?.weekCompleted ?? 0,
      unit: '项',
      solid: '#4f46e5',
      icon: CheckIcon,
      trend: weekTotal > 0 ? `共 ${weekTotal} 项` : '暂无记录',
    },
    {
      label: '日均任务',
      value: stats?.dailyAverage ?? 0,
      unit: '项 / 天',
      solid: '#0ea5e9',
      icon: PulseIcon,
      trend: '近 7 日平均',
    },
    {
      label: '完成率',
      value: stats?.completionRate ?? 0,
      unit: '%',
      solid: '#10b981',
      icon: PercentIcon,
      trend: '已完成 / 总数',
    },
    {
      label: '连续打卡',
      value: stats?.streakDays ?? 0,
      unit: '天',
      solid: '#f59e0b',
      icon: FlameIcon,
      trend: '保持节奏',
    },
  ];

  // 分类统计：补齐所有分类
  const catMap = useMemo(() => {
    const m = new Map();
    for (const c of CATEGORIES) m.set(c, { total: 0, completed: 0 });
    for (const row of stats?.categoryStats || []) {
      m.set(row.category, { total: row.total, completed: row.completed });
    }
    return Array.from(m.entries()).map(([category, v]) => ({
      category,
      ...v,
      rate: v.total > 0 ? Math.round((v.completed / v.total) * 100) : 0,
    }));
  }, [stats]);

  const totalAll = catMap.reduce((s, r) => s + r.total, 0) || 1;

  return (
    <div className="space-y-6">
      {/* 标题 */}
      <div className="flex items-end justify-between animate-fade-in-up">
        <div className="flex items-end gap-5">
          <div>
            <h2 className="font-display text-2xl font-semibold tracking-tight text-ink leading-tight">
              统计数据
            </h2>
            <p className="text-xs text-ink-soft mt-1.5">追踪你的生产力与习惯</p>
          </div>
        </div>
        {loading && (
          <span
            className="text-[11px] text-ink-soft px-2.5 py-1 rounded-full font-medium"
            style={{
              background: 'rgba(245, 158, 11, 0.12)',
              border: '1px solid rgba(245, 158, 11, 0.28)',
              color: '#b45309',
            }}
          >
            刷新中…
          </span>
        )}
      </div>

      {/* 4 个统计卡片 */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {cards.map((c, i) => {
          const Icon = c.icon;
          return (
            <div
              key={c.label}
              className="glass-card glass-hover p-5 relative overflow-hidden animate-card-enter"
              style={{ animationDelay: `${i * 70}ms` }}
            >
              <div className="relative">
                <div className="flex items-center justify-between mb-4">
                  <span className="text-[10px] text-ink-faint uppercase tracking-[0.18em] font-semibold">
                    {c.label}
                  </span>
                  <span
                    className="w-8 h-8 rounded-xl flex items-center justify-center text-white"
                    style={{
                      background: c.solid,
                      boxShadow: `0 4px 12px ${c.solid}28, inset 0 1px 0 rgba(255, 255, 255, 0.20)`,
                    }}
                  >
                    <Icon />
                  </span>
                </div>
                <div className="flex items-baseline gap-1.5">
                  <span className="font-num text-[42px] font-light text-ink leading-none tabular-nums animate-number-rise">
                    {c.value}
                  </span>
                  <span className="text-[11px] text-ink-soft font-medium">{c.unit}</span>
                </div>
                <p className="text-[11px] text-ink-faint mt-3 flex items-center gap-1.5">
                  <span
                    className="inline-block w-1 h-1 rounded-full"
                    style={{ background: c.solid }}
                  />
                  {c.trend}
                </p>
              </div>
            </div>
          );
        })}
      </div>

      {/* 本周任务趋势柱状图 */}
      <div className="glass-panel p-6 animate-fade-in-up" style={{ animationDelay: '120ms' }}>
        <div className="flex items-center justify-between mb-6">
          <div>
            <h3 className="font-display text-base font-semibold text-ink">本周任务完成趋势</h3>
            <p className="text-[11px] text-ink-soft mt-1">单位：项</p>
          </div>
          <div className="flex items-center gap-3 text-[11px] text-ink-soft">
            <span className="flex items-center gap-1.5">
              <span
                className="inline-block w-2 h-2 rounded-sm"
                style={{ background: '#4f46e5' }}
              />
              已完成
            </span>
            <span className="text-ink-faint">合计 {weekTotal}</span>
          </div>
        </div>
        <div className="flex items-end justify-between gap-3 h-44 relative">
          {/* 横向网格线 */}
          <div className="absolute inset-0 flex flex-col justify-between pointer-events-none">
            {[0, 1, 2, 3].map((i) => (
              <div key={i} className="border-t border-dashed border-slate-200/70" />
            ))}
          </div>
          {weekData.map((v, i) => {
            const h = (v / maxWeek) * 100;
            const isToday = i === (new Date().getDay() + 6) % 7;
            return (
              <div key={i} className="flex-1 relative flex flex-col items-center gap-2 z-10">
                <div className="flex-1 w-full flex items-end justify-center">
                  <div className="relative w-full max-w-[36px] flex items-end justify-center" style={{ height: '100%' }}>
                    <div
                      className="w-full rounded-t-lg transition-all duration-700 relative group"
                      style={{
                        height: `${Math.max(4, h)}%`,
                        background: 'linear-gradient(180deg, #6366f1 0%, #4f46e5 100%)',
                        boxShadow: v > 0 ? '0 4px 14px rgba(79, 70, 229, 0.18)' : 'none',
                      }}
                    >
                      {/* 数值悬浮提示 */}
                      <span
                        className="absolute -top-7 left-1/2 -translate-x-1/2 text-[11px] font-semibold text-ink opacity-0 group-hover:opacity-100 transition-opacity"
                        style={{ fontFamily: 'Fraunces, serif' }}
                      >
                        {v}
                      </span>
                      {/* 顶部高光：保留作为玻璃质感的细节签名 */}
                      <span
                        className="absolute top-0 left-0 right-0 h-1 rounded-t-lg opacity-50"
                        style={{ background: 'linear-gradient(180deg, rgba(255,255,255,0.5) 0%, transparent 100%)' }}
                      />
                    </div>
                  </div>
                </div>
                <span
                  className={`text-[11px] ${
                    isToday ? 'text-ink font-bold' : 'text-ink-soft'
                  }`}
                >
                  {weekLabels[i]}
                </span>
                {isToday && (
                  <span
                    className="absolute -bottom-2 w-1 h-1 rounded-full"
                    style={{ background: '#4f46e5' }}
                  />
                )}
              </div>
            );
          })}
        </div>
      </div>

      {/* 分类统计进度条 */}
      <div className="glass-panel p-6 animate-fade-in-up" style={{ animationDelay: '180ms' }}>
        <div className="flex items-center justify-between mb-5">
          <div>
            <h3 className="font-display text-base font-semibold text-ink">分类统计</h3>
            <p className="text-[11px] text-ink-soft mt-1">基于任务总数</p>
          </div>
          <span className="text-[11px] text-ink-soft">
            共 <span className="font-num text-ink font-semibold">{totalAll}</span> 项
          </span>
        </div>
        <div className="space-y-4">
          {catMap.map((row, idx) => {
            const cat = categoryColor(row.category);
            const widthPct = (row.total / totalAll) * 100;
            const completePct = (row.completed / totalAll) * 100;
            return (
              <div key={row.category} className="animate-card-enter" style={{ animationDelay: `${idx * 60}ms` }}>
                <div className="flex items-center justify-between mb-1.5">
                  <div className="flex items-center gap-2">
                    <span
                      className="inline-block w-2 h-2 rounded-full"
                      style={{
                        background: cat.solid,
                      }}
                    />
                    <span className="text-sm text-ink font-medium">{row.category}</span>
                  </div>
                  <span className="text-xs text-ink-soft">
                    <span className="text-ink font-num font-semibold">{row.completed}</span>
                    <span className="mx-1 text-ink-faint">/</span>
                    <span className="font-num">{row.total}</span>
                    <span
                      className="ml-2 px-1.5 py-0.5 rounded-md text-[10px] font-semibold"
                      style={{
                        background: cat.bg,
                        color: cat.color,
                        border: `1px solid ${cat.border}`,
                      }}
                    >
                      {row.rate}%
                    </span>
                  </span>
                </div>
                {/* 进度条：实色高亮，去除彩色发光 */}
                <div
                  className="relative h-2 rounded-full overflow-hidden"
                  style={{
                    background: 'rgba(255, 255, 255, 0.6)',
                    border: '1px solid rgba(255, 255, 255, 0.8)',
                    boxShadow: 'inset 0 1px 0 rgba(255, 255, 255, 0.9)',
                  }}
                >
                  {/* 总占比背景条 */}
                  <div
                    className="absolute top-0 left-0 h-full rounded-full transition-all duration-700"
                    style={{
                      width: `${widthPct}%`,
                      background: cat.bg,
                      border: `1px solid ${cat.border}`,
                    }}
                  />
                  {/* 完成部分高亮条：纯实色，不再使用渐变和发光 */}
                  <div
                    className="absolute top-0 left-0 h-full rounded-full transition-all duration-700"
                    style={{
                      width: `${completePct}%`,
                      background: cat.solid,
                    }}
                  />
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}

// 内联图标组件
function CheckIcon() {
  return (
    <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round">
      <polyline points="20 6 9 17 4 12" />
    </svg>
  );
}
function PulseIcon() {
  return (
    <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M22 12h-4l-3 9L9 3l-3 9H2" />
    </svg>
  );
}
function PercentIcon() {
  return (
    <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round">
      <line x1="19" y1="5" x2="5" y2="19" />
      <circle cx="6.5" cy="6.5" r="2.5" />
      <circle cx="17.5" cy="17.5" r="2.5" />
    </svg>
  );
}
function FlameIcon() {
  return (
    <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M8.5 14.5A2.5 2.5 0 0 0 11 12c0-1.38-.5-2-1-3-1.072-2.143-.224-4.054 2-6 .5 2.5 2 4.9 4 6.5 2 1.6 3 3.5 3 5.5a7 7 0 1 1-14 0c0-1.153.433-2.294 1-3a2.5 2.5 0 0 0 2.5 2.5z" />
    </svg>
  );
}

export default StatsPage;
