// Calendar.jsx - 漂亮的玻璃拟态日历组件
// 支持月份切换、日期选择、今天高亮、选中高亮
import React, { useState, useMemo } from 'react';
import { View, Text, StyleSheet, Pressable } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { LinearGradient } from 'expo-linear-gradient';
import { todayStr } from '../utils';
import { theme } from '../theme';

function Calendar({ value, onChange }) {
  const [currentDate, setCurrentDate] = useState(() => {
    const d = value ? new Date(value) : new Date();
    return { year: d.getFullYear(), month: d.getMonth() };
  });

  const { year, month } = currentDate;

  const firstDayOfMonth = useMemo(() => {
    return new Date(year, month, 1).getDay();
  }, [year, month]);

  const daysInMonth = useMemo(() => {
    return new Date(year, month + 1, 0).getDate();
  }, [year, month]);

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
    setCurrentDate((prev) => {
      if (prev.month === 0) {
        return { year: prev.year - 1, month: 11 };
      }
      return { year: prev.year, month: prev.month - 1 };
    });
  };

  const handleNextMonth = () => {
    setCurrentDate((prev) => {
      if (prev.month === 11) {
        return { year: prev.year + 1, month: 0 };
      }
      return { year: prev.year, month: prev.month + 1 };
    });
  };

  const formatDate = (day) => {
    const m = String(month + 1).padStart(2, '0');
    const d = String(day).padStart(2, '0');
    return `${year}-${m}-${d}`;
  };

  const isSelected = (day) => value === formatDate(day);
  const isToday = (day) => todayStr(0) === formatDate(day);

  const handleSelect = (day) => {
    onChange(formatDate(day));
  };

  const monthNames = ['一月', '二月', '三月', '四月', '五月', '六月', '七月', '八月', '九月', '十月', '十一月', '十二月'];
  const weekDays = ['日', '一', '二', '三', '四', '五', '六'];

  return (
    <View style={styles.container}>
      {/* 月份导航 */}
      <View style={styles.header}>
        <Pressable style={styles.navBtn} onPress={handlePrevMonth}>
          <Ionicons name="chevron-left" size={20} color={theme.textSoft} />
        </Pressable>
        <Text style={styles.monthTitle}>{monthNames[month]} {year}</Text>
        <Pressable style={styles.navBtn} onPress={handleNextMonth}>
          <Ionicons name="chevron-right" size={20} color={theme.textSoft} />
        </Pressable>
      </View>

      {/* 星期标签 */}
      <View style={styles.weekLabels}>
        {weekDays.map((day) => (
          <Text key={day} style={styles.weekLabel}>{day}</Text>
        ))}
      </View>

      {/* 日期网格 */}
      <View style={styles.daysGrid}>
        {/* 上月日期 */}
        {prevMonthDays.map((day) => (
          <Pressable key={`prev-${day}`} style={styles.dayCellDisabled}>
            <Text style={styles.dayTextDisabled}>{day}</Text>
          </Pressable>
        ))}

        {/* 本月日期 */}
        {Array.from({ length: daysInMonth }, (_, i) => i + 1).map((day) => {
          const selected = isSelected(day);
          const today = isToday(day);
          return (
            <Pressable
              key={day}
              style={({ pressed }) => [
                styles.dayCell,
                pressed && styles.dayCellPressed,
              ]}
              onPress={() => handleSelect(day)}
            >
              {selected ? (
                <LinearGradient
                  colors={[theme.primary, theme.primaryDark]}
                  start={{ x: 0, y: 0 }}
                  end={{ x: 1, y: 1 }}
                  style={styles.daySelected}
                >
                  <Text style={styles.dayTextSelected}>{day}</Text>
                  {today && <View style={styles.todayDot} />}
                </LinearGradient>
              ) : today ? (
                <View style={styles.dayToday}>
                  <Text style={styles.dayText}>{day}</Text>
                  <View style={styles.todayDot} />
                </View>
              ) : (
                <Text style={styles.dayText}>{day}</Text>
              )}
            </Pressable>
          );
        })}

        {/* 下月日期 */}
        {nextMonthDays.map((day) => (
          <Pressable key={`next-${day}`} style={styles.dayCellDisabled}>
            <Text style={styles.dayTextDisabled}>{day}</Text>
          </Pressable>
        ))}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    borderRadius: 18,
    borderWidth: 1,
    borderColor: theme.glassBorder,
    padding: 16,
    backgroundColor: theme.glassCard,
    ...theme.shadow.glass,
    overflow: 'hidden',
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 16,
  },
  navBtn: {
    width: 36,
    height: 36,
    borderRadius: 12,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: 'rgba(15,23,42,0.04)',
  },
  monthTitle: {
    color: theme.text,
    fontSize: 16,
    fontWeight: '700',
    letterSpacing: 0.3,
  },
  weekLabels: {
    flexDirection: 'row',
    marginBottom: 10,
  },
  weekLabel: {
    flex: 1,
    textAlign: 'center',
    color: theme.textSoft,
    fontSize: 12,
    fontWeight: '600',
    letterSpacing: 0.5,
  },
  daysGrid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
  },
  dayCell: {
    width: '14.28%',
    aspectRatio: 1,
    alignItems: 'center',
    justifyContent: 'center',
    borderRadius: 10,
    position: 'relative',
  },
  dayCellPressed: {
    backgroundColor: 'rgba(15,23,42,0.04)',
  },
  dayCellDisabled: {
    width: '14.28%',
    aspectRatio: 1,
    alignItems: 'center',
    justifyContent: 'center',
    borderRadius: 10,
  },
  dayText: {
    color: theme.text,
    fontSize: 14,
    fontWeight: '500',
  },
  dayTextDisabled: {
    color: theme.textFaint,
    fontSize: 13,
  },
  daySelected: {
    width: 38,
    height: 38,
    borderRadius: 12,
    alignItems: 'center',
    justifyContent: 'center',
    ...theme.shadow.glow,
  },
  dayTextSelected: {
    color: '#ffffff',
    fontSize: 15,
    fontWeight: '700',
  },
  dayToday: {
    width: 38,
    height: 38,
    borderRadius: 12,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: theme.primarySoft,
    borderWidth: 1,
    borderColor: theme.primaryBorder,
  },
  todayDot: {
    position: 'absolute',
    bottom: 5,
    width: 4,
    height: 4,
    borderRadius: 2,
    backgroundColor: '#ffffff',
  },
});

export default Calendar;
