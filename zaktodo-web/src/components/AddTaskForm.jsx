import React, { useState } from 'react';
import { CATEGORIES, todayStr, categoryColor, formatFullDate } from '../utils.js';
import Calendar from './Calendar.jsx';

// 添加任务表单：标题输入 / 分类选择 / 日期 / 添加按钮
function AddTaskForm({ onAdd }) {
  const [title, setTitle] = useState('');
  const [category, setCategory] = useState('工作');
  const [date, setDate] = useState(todayStr(0));
  const [expanded, setExpanded] = useState(false);

  const handleSubmit = (e) => {
    e?.preventDefault?.();
    if (!title.trim()) return;
    onAdd({
      title: title.trim(),
      category,
      date: date || todayStr(0),
    });
    // 重置
    setTitle('');
    setCategory('工作');
    setDate(todayStr(0));
    setExpanded(false);
  };

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && (e.metaKey || e.ctrlKey)) {
      handleSubmit();
    }
  };

  return (
    <form onSubmit={handleSubmit} className="glass-panel p-4 animate-fade-in-up" style={{ animationDelay: '60ms' }}>
      {/* 主输入行 */}
      <div className="flex items-center gap-2">
        {/* 加号图标按钮：展开/收起 */}
        <button
          type="button"
          onClick={() => setExpanded((v) => !v)}
          className="w-10 h-10 shrink-0 rounded-xl flex items-center justify-center transition-all duration-300"
          style={{
            background: expanded
              ? '#4f46e5'
              : 'rgba(255, 255, 255, 0.7)',
            border: expanded
              ? '1px solid rgba(79, 70, 229, 0.4)'
              : '1px solid rgba(255, 255, 255, 0.85)',
            color: expanded ? '#fff' : '#4f46e5',
            boxShadow: expanded
              ? '0 4px 14px rgba(79, 70, 229, 0.22), inset 0 1px 0 rgba(255, 255, 255, 0.18)'
              : 'inset 0 1px 0 rgba(255, 255, 255, 0.9)',
          }}
          aria-label="展开任务详情"
        >
          <svg
            viewBox="0 0 24 24"
            width="18"
            height="18"
            fill="none"
            stroke="currentColor"
            strokeWidth="2.5"
            strokeLinecap="round"
            strokeLinejoin="round"
            style={{
              transform: expanded ? 'rotate(45deg)' : 'rotate(0deg)',
              transition: 'transform 0.32s cubic-bezier(0.22, 1, 0.36, 1)',
            }}
          >
            <line x1="12" y1="5" x2="12" y2="19" />
            <line x1="5" y1="12" x2="19" y2="12" />
          </svg>
        </button>

        {/* 任务标题输入 */}
        <input
          type="text"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          onKeyDown={handleKeyDown}
          onFocus={() => !expanded && setExpanded(true)}
          placeholder="添加新任务，回车提交..."
          className="glass-input flex-1 px-4 py-2.5 text-sm"
        />

        {/* 提交按钮 */}
        <button
          type="submit"
          disabled={!title.trim()}
          className="btn-primary px-5 py-2.5 text-sm"
        >
          添加
        </button>
      </div>

      {/* 展开区：分类与日期 */}
      {expanded && (
        <div className="mt-4 pt-4 border-t border-indigo-100/80 animate-fade-in-up">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {/* 分类选择 */}
            <div>
              <label className="block text-[10px] text-ink-faint mb-2 uppercase tracking-[0.18em] font-semibold">
                分类
              </label>
              <div className="flex flex-wrap gap-2">
                {CATEGORIES.map((catName) => {
                  const active = category === catName;
                  const cat = categoryColor(catName);
                  return (
                    <button
                      key={catName}
                      type="button"
                      onClick={() => setCategory(catName)}
                      className="px-3 py-1.5 rounded-lg text-xs font-semibold transition-all duration-200 flex items-center gap-1.5"
                      style={{
                        background: active ? cat.bg : 'rgba(255, 255, 255, 0.55)',
                        border: active
                          ? `1px solid ${cat.border}`
                          : '1px solid rgba(255, 255, 255, 0.8)',
                        color: active ? cat.color : '#64748b',
                        boxShadow: active
                          ? `0 2px 8px ${cat.solid}22`
                          : 'inset 0 1px 0 rgba(255, 255, 255, 0.85)',
                      }}
                    >
                      <span
                        className="inline-block w-1.5 h-1.5 rounded-full"
                        style={{ background: cat.solid }}
                      />
                      {catName}
                    </button>
                  );
                })}
              </div>
            </div>

            {/* 日期选择 */}
            <div>
              <label className="block text-[10px] text-ink-faint mb-2 uppercase tracking-[0.18em] font-semibold">
                日期
              </label>
              <div className="flex items-center gap-2 mb-3">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="#64748b" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                  <rect x="3" y="4" width="18" height="18" rx="2" ry="2" />
                  <line x1="16" y1="2" x2="16" y2="6" />
                  <line x1="8" y1="2" x2="8" y2="6" />
                  <line x1="3" y1="10" x2="21" y2="10" />
                </svg>
                <span className="text-sm text-ink-soft">{formatFullDate(date)}</span>
              </div>
              <Calendar value={date} onChange={setDate} />
            </div>
          </div>
          <p className="mt-3 text-[11px] text-ink-faint flex items-center gap-1.5">
            <svg viewBox="0 0 24 24" width="11" height="11" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <circle cx="12" cy="12" r="10" />
              <line x1="12" y1="8" x2="12" y2="12" />
              <line x1="12" y1="16" x2="12.01" y2="16" />
            </svg>
            提示：Enter 快速提交，Cmd / Ctrl + Enter 同样有效
          </p>
        </div>
      )}
    </form>
  );
}

export default AddTaskForm;
