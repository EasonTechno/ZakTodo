// Calendar.jsx - Web 端漂亮的玻璃拟态日历组件
import React, { useState, useMemo } from 'react';
import { todayStr } from '../utils';

function Calendar({ value, onChange }) {
  const [currentDate, setCurrentDate] = useState(() => {
    const d = value ? new Date(value) : new Date();
    return { year: d.getFullYear(), month: d.getMonth() };
  });

  const { year, month } = currentDate;

  const firstDayOfMonth = useMemo(() => new Date(year, month, 1).getDay(), [year, month]);
  const daysInMonth = useMemo(() => new Date(year, month + 1, 0).getDate(), [year, month]);

  const prevMonthDays = useMemo(() => {
    const prevMonth = new Date(year, month, 0).getDate();
    return Array.from({ length: firstDayOfMonth }, (_, i) => prevMonth - firstDayOfMonth + 1 + i);
  }, [firstDayOfMonth, year, month]);

  const nextMonthDays = useMemo(() => {
    const totalCells = 42;
    const filled = prevMonthDays.length + daysInMonth;
    const needed = totalCells - filled;
    return Array.from({ length: needed }, (_, i) => i + 1);
  }, [prevMonthDays.length, daysInMonth]);

  const handlePrevMonth = () => {
    setCurrentDate((prev) => prev.month === 0 ? { year: prev.year - 1, month: 11 } : { year: prev.year, month: prev.month - 1 });
  };

  const handleNextMonth = () => {
    setCurrentDate((prev) => prev.month === 11 ? { year: prev.year + 1, month: 0 } : { year: prev.year, month: prev.month + 1 });
  };

  const formatDate = (day) => {
    const m = String(month + 1).padStart(2, '0');
    const d = String(day).padStart(2, '0');
    return `${year}-${m}-${d}`;
  };

  const isSelected = (day) => value === formatDate(day);
  const isToday = (day) => todayStr(0) === formatDate(day);

  const handleSelect = (day) => onChange(formatDate(day));

  const monthNames = ['一月', '二月', '三月', '四月', '五月', '六月', '七月', '八月', '九月', '十月', '十一月', '十二月'];
  const weekDays = ['日', '一', '二', '三', '四', '五', '六'];

  return (
    <div className="glass-card p-4">
      <div className="flex items-center justify-between mb-4">
        <button
          onClick={handlePrevMonth}
          className="w-8 h-8 rounded-lg flex items-center justify-center bg-slate-50/80 hover:bg-slate-100 transition-colors"
        >
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="#64748b" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M15 18l-6-6 6-6" />
          </svg>
        </button>
        <span className="font-display font-semibold text-ink">{monthNames[month]} {year}</span>
        <button
          onClick={handleNextMonth}
          className="w-8 h-8 rounded-lg flex items-center justify-center bg-slate-50/80 hover:bg-slate-100 transition-colors"
        >
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="#64748b" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M9 18l6-6-6-6" />
          </svg>
        </button>
      </div>

      <div className="grid grid-cols-7 gap-1 mb-2">
        {weekDays.map((day) => (
          <span key={day} className="text-center text-[10px] font-semibold text-ink-faint uppercase tracking-wider">
            {day}
          </span>
        ))}
      </div>

      <div className="grid grid-cols-7 gap-1">
        {prevMonthDays.map((day) => (
          <button
            key={`prev-${day}`}
            className="h-8 rounded-lg text-center text-xs text-ink-faint/60 cursor-not-allowed"
            disabled
          >
            {day}
          </button>
        ))}

        {Array.from({ length: daysInMonth }, (_, i) => i + 1).map((day) => {
          const selected = isSelected(day);
          const today = isToday(day);
          return (
            <button
              key={day}
              onClick={() => handleSelect(day)}
              className={`h-8 rounded-lg text-center text-sm font-medium transition-all duration-200 relative
                ${selected ? 'bg-primary text-white shadow-glow-primary' : ''}
                ${today && !selected ? 'bg-primary/10 text-primary border border-primary/30' : ''}
                ${!selected && !today ? 'hover:bg-slate-100 text-ink' : ''}
              `}
            >
              {day}
              {today && <span className="absolute bottom-0.5 left-1/2 -translate-x-1/2 w-1 h-1 rounded-full bg-current" />}
            </button>
          );
        })}

        {nextMonthDays.map((day) => (
          <button
            key={`next-${day}`}
            className="h-8 rounded-lg text-center text-xs text-ink-faint/60 cursor-not-allowed"
            disabled
          >
            {day}
          </button>
        ))}
      </div>
    </div>
  );
}

export default Calendar;
