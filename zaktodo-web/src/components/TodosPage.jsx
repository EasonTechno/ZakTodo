import React, { useMemo, useState } from 'react';
import TodoItem from './TodoItem.jsx';
import AddTaskForm from './AddTaskForm.jsx';
import { friendlyDate, todayStr } from '../utils.js';

// 待办事项页面：标题 + 日期 + 添加表单 + 双栏列表（待完成 / 已完成）
function TodosPage({ todos, loading, error, onAdd, onToggle, onDelete, onRetry }) {
  const [filter, setFilter] = useState('all'); // all / today / week

  // 按筛选条件过滤
  const filtered = useMemo(() => {
    if (!todos) return [];
    const today = todayStr(0);
    if (filter === 'today') {
      return todos.filter((t) => t.date === today);
    }
    if (filter === 'week') {
      // 简单按 7 天内筛选
      const now = new Date();
      const weekAgo = new Date(now);
      weekAgo.setDate(now.getDate() - 7);
      return todos.filter((t) => new Date(t.date) >= weekAgo);
    }
    return todos;
  }, [todos, filter]);

  const pending = useMemo(() => filtered.filter((t) => !t.completed), [filtered]);
  const completed = useMemo(() => filtered.filter((t) => t.completed), [filtered]);

  const today = new Date();
  const dateStr = today.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    weekday: 'long',
  });

  // 分割日期中的数字与文字
  const monthDay = today.toLocaleDateString('zh-CN', { month: 'long', day: 'numeric' });
  const weekday = today.toLocaleDateString('zh-CN', { weekday: 'long' });

  return (
    <div className="space-y-6">
      {/* 顶部标题区 */}
      <div className="flex items-end justify-between flex-wrap gap-3 animate-fade-in-up">
        <div className="flex items-end gap-5">
          {/* 大日期 */}
          <div className="flex flex-col items-start leading-none">
            <span className="font-num text-[64px] font-light text-ink leading-none tabular-nums">
              {String(today.getDate()).padStart(2, '0')}
            </span>
          </div>
          <div className="pb-1.5">
            <h2 className="font-display text-2xl font-semibold tracking-tight text-ink leading-tight">
              待办事项
            </h2>
            <p className="text-xs text-ink-soft mt-1.5 flex items-center gap-2">
              <span className="text-ink-faint">{weekday}</span>
              <span className="inline-block w-1 h-1 rounded-full bg-ink-faint/60" />
              <span>{monthDay}</span>
            </p>
          </div>
        </div>

        {/* 筛选器 */}
        <div
          className="flex gap-1 p-1 rounded-xl"
          style={{
            background: 'rgba(255, 255, 255, 0.55)',
            border: '1px solid rgba(255, 255, 255, 0.8)',
            boxShadow: 'inset 0 1px 0 rgba(255, 255, 255, 0.9)',
          }}
        >
          {[
            { id: 'all', label: '全部' },
            { id: 'today', label: '今日' },
            { id: 'week', label: '本周' },
          ].map((f) => (
            <button
              key={f.id}
              onClick={() => setFilter(f.id)}
              className="px-3.5 py-1.5 rounded-lg text-xs font-semibold transition-all duration-200"
              style={{
                background:
                  filter === f.id
                    ? '#4f46e5'
                    : 'transparent',
                color: filter === f.id ? '#fff' : '#64748b',
                boxShadow:
                  filter === f.id
                    ? '0 2px 8px rgba(79, 70, 229, 0.22)'
                    : 'none',
              }}
            >
              {f.label}
            </button>
          ))}
        </div>
      </div>

      {/* 添加任务表单 */}
      <AddTaskForm onAdd={onAdd} />

      {/* 错误提示 */}
      {error && (
        <div
          className="glass-panel p-4 flex items-center justify-between animate-fade-in-up"
          style={{ borderColor: 'rgba(239, 68, 68, 0.32)' }}
        >
          <div className="flex items-center gap-2">
            <span
              className="w-6 h-6 rounded-lg flex items-center justify-center text-white text-xs font-bold"
              style={{ background: '#ef4444' }}
            >
              !
            </span>
            <span className="text-sm text-ink-soft">{error}</span>
          </div>
          <button
            onClick={onRetry}
            className="px-3 py-1.5 rounded-lg text-xs font-semibold transition-all"
            style={{
              background: 'rgba(239, 68, 68, 0.12)',
              color: '#dc2626',
              border: '1px solid rgba(239, 68, 68, 0.28)',
            }}
          >
            重试
          </button>
        </div>
      )}

      {/* 加载状态：骨架使用中性色，避免 indigo 紫调 */}
      {loading && (!todos || todos.length === 0) && (
        <div className="space-y-3">
          {[1, 2, 3].map((i) => (
            <div key={i} className="glass-card p-4 animate-pulse" style={{ animationDelay: `${i * 80}ms` }}>
              <div className="flex items-center gap-3">
                <div className="w-6 h-6 rounded-full bg-slate-200/70" />
                <div className="flex-1 space-y-2">
                  <div className="h-3 bg-slate-200/80 rounded w-2/3" />
                  <div className="h-2 bg-slate-100 rounded w-1/3" />
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* 空状态 */}
      {!loading && filtered.length === 0 && !error && (
        <div className="glass-panel p-12 text-center animate-fade-in-up">
          <div
            className="w-16 h-16 mx-auto rounded-2xl flex items-center justify-center mb-4"
            style={{
              background: 'rgba(79, 70, 229, 0.10)',
              border: '1px solid rgba(79, 70, 229, 0.20)',
            }}
          >
            <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="#4f46e5" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M9 11l3 3L22 4" />
              <path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11" />
            </svg>
          </div>
          <p className="font-display text-base font-semibold text-ink">暂无任务</p>
          <p className="text-ink-soft text-sm mt-1">在上方添加你的第一个任务</p>
        </div>
      )}

      {/* 双栏列表：待完成 / 已完成 */}
      {filtered.length > 0 && (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          {/* 待完成 */}
          <div>
            <div className="flex items-center justify-between mb-3 px-1">
              <h3 className="text-sm font-semibold text-ink flex items-center gap-2">
                <span
                  className="inline-block w-1.5 h-1.5 rounded-full"
                  style={{
                    background: '#4f46e5',
                  }}
                />
                待完成
                <span className="font-num text-ink-faint text-xs ml-0.5">({pending.length})</span>
              </h3>
            </div>
            <div className="space-y-3">
              {pending.length === 0 ? (
                <div className="glass rounded-2xl p-6 text-center text-sm text-ink-soft">
                  全部搞定，干得漂亮 🎉
                </div>
              ) : (
                pending.map((todo, idx) => (
                  <TodoItem
                    key={todo.id}
                    todo={todo}
                    onToggle={onToggle}
                    onDelete={onDelete}
                    enterDelay={idx * 40}
                  />
                ))
              )}
            </div>
          </div>

          {/* 已完成 */}
          <div>
            <div className="flex items-center justify-between mb-3 px-1">
              <h3 className="text-sm font-semibold text-ink flex items-center gap-2">
                <span
                  className="inline-block w-1.5 h-1.5 rounded-full bg-success"
                />
                已完成
                <span className="font-num text-ink-faint text-xs ml-0.5">({completed.length})</span>
              </h3>
            </div>
            <div className="space-y-3">
              {completed.length === 0 ? (
                <div className="glass rounded-2xl p-6 text-center text-sm text-ink-soft">
                  还没有完成的任务
                </div>
              ) : (
                completed.map((todo, idx) => (
                  <TodoItem
                    key={todo.id}
                    todo={todo}
                    onToggle={onToggle}
                    onDelete={onDelete}
                    enterDelay={idx * 40}
                  />
                ))
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

export default TodosPage;
