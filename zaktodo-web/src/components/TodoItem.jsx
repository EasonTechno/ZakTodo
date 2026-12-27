import React, { useState } from 'react';
import { friendlyDate, categoryColor } from '../utils.js';

// 单个任务项卡片：复选框 / 标题 / 分类 / 日期 / 删除按钮
function TodoItem({ todo, onToggle, onDelete, enterDelay = 0 }) {
  const cat = categoryColor(todo.category);
  const isCompleted = !!todo.completed;
  const [leaving, setLeaving] = useState(false);

  const handleDelete = () => {
    // 先播放淡出动画再回调删除
    setLeaving(true);
    setTimeout(() => onDelete(todo), 280);
  };

  return (
    <div
      className={`glass-card glass-hover p-4 flex items-start gap-3 group relative ${
        leaving ? 'animate-card-leave' : 'animate-card-enter'
      }`}
      style={leaving ? undefined : { animationDelay: `${enterDelay}ms` }}
    >
      {/* 复选框 */}
      <button
        onClick={() => onToggle(todo)}
        aria-label={isCompleted ? '标记为未完成' : '标记为已完成'}
        className="mt-0.5 w-6 h-6 rounded-full flex items-center justify-center shrink-0 transition-all duration-300 relative"
        style={{
          border: isCompleted
            ? '2px solid transparent'
            : '2px solid rgba(79, 70, 229, 0.45)',
          background: isCompleted
            ? '#4f46e5'
            : 'rgba(255, 255, 255, 0.6)',
          boxShadow: isCompleted
            ? '0 4px 12px rgba(79, 70, 229, 0.22), inset 0 1px 0 rgba(255, 255, 255, 0.18)'
            : 'inset 0 1px 0 rgba(255, 255, 255, 0.9)',
          cursor: 'pointer',
        }}
      >
        {isCompleted && (
          <svg
            viewBox="0 0 24 24"
            width="13"
            height="13"
            fill="none"
            stroke="#fff"
            strokeWidth="3.2"
            strokeLinecap="round"
            strokeLinejoin="round"
            style={{ animation: 'fadeIn 0.2s ease forwards' }}
          >
            <polyline points="20 6 9 17 4 12" />
          </svg>
        )}
      </button>

      {/* 主体内容 */}
      <div className="flex-1 min-w-0">
        <h3
          className="text-[15px] font-medium leading-snug break-words transition-all duration-300"
          style={{
            color: isCompleted ? '#94a3b8' : '#1e293b',
            textDecoration: isCompleted ? 'line-through' : 'none',
            textDecorationColor: isCompleted ? 'rgba(148, 163, 184, 0.6)' : 'auto',
            textDecorationThickness: isCompleted ? '1.5px' : 'auto',
          }}
        >
          {todo.title}
        </h3>
        <div className="flex items-center flex-wrap gap-2 mt-2">
          {/* 分类标签 */}
          <span
            className="text-[11px] px-2 py-0.5 rounded-md font-semibold tracking-wide transition-transform"
            style={{
              background: cat.bg,
              color: cat.color,
              border: `1px solid ${cat.border}`,
            }}
          >
            {todo.category}
          </span>
          {/* 日期 */}
          <span className="text-[11px] text-ink-faint flex items-center gap-1">
            <svg
              viewBox="0 0 24 24"
              width="11"
              height="11"
              fill="none"
              stroke="currentColor"
              strokeWidth="2"
              strokeLinecap="round"
              strokeLinejoin="round"
            >
              <rect x="3" y="4" width="18" height="18" rx="2" />
              <line x1="16" y1="2" x2="16" y2="6" />
              <line x1="8" y1="2" x2="8" y2="6" />
              <line x1="3" y1="10" x2="21" y2="10" />
            </svg>
            {friendlyDate(todo.date)}
          </span>
        </div>
      </div>

      {/* 删除按钮：悬浮显示 */}
      <button
        onClick={handleDelete}
        aria-label="删除任务"
        className="reveal-on-hover w-8 h-8 rounded-lg flex items-center justify-center transition-all duration-200"
        style={{
          background: 'rgba(239, 68, 68, 0.10)',
          color: '#ef4444',
          border: '1px solid rgba(239, 68, 68, 0.22)',
        }}
        onMouseEnter={(e) => {
          e.currentTarget.style.background = 'rgba(239, 68, 68, 0.18)';
          e.currentTarget.style.borderColor = 'rgba(239, 68, 68, 0.4)';
        }}
        onMouseLeave={(e) => {
          e.currentTarget.style.background = 'rgba(239, 68, 68, 0.10)';
          e.currentTarget.style.borderColor = 'rgba(239, 68, 68, 0.22)';
        }}
      >
        <svg
          viewBox="0 0 24 24"
          width="14"
          height="14"
          fill="none"
          stroke="currentColor"
          strokeWidth="2"
          strokeLinecap="round"
          strokeLinejoin="round"
        >
          <polyline points="3 6 5 6 21 6" />
          <path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6" />
          <path d="M10 11v6M14 11v6" />
          <path d="M9 6V4a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2" />
        </svg>
      </button>
    </div>
  );
}

export default TodoItem;
