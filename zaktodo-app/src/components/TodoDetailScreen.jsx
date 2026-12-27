// TodoDetailScreen.jsx - 任务详情页面（浅色版）
import React, { useState, useEffect, useCallback } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  Pressable,
  TextInput,
  Alert,
  Platform,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { theme } from '../theme';
import { friendlyDate, todayStr } from '../utils';
import Calendar from './Calendar';

function TodoDetailScreen({ todo, onBack, onUpdate, onDelete, onAddSubtask }) {
  const [title, setTitle] = useState(todo?.title || '');
  const [category, setCategory] = useState(todo?.category || '工作');
  const [date, setDate] = useState(todo?.date || '');
  const [showCalendar, setShowCalendar] = useState(false);
  const [subtasks, setSubtasks] = useState(todo?.subtasks || []);
  const [newSubtask, setNewSubtask] = useState('');

  useEffect(() => {
    if (todo) {
      setTitle(todo.title);
      setCategory(todo.category);
      setDate(todo.date);
      setSubtasks(todo.subtasks || []);
    }
  }, [todo]);

  const categories = ['工作', '生活', '学习', '健身', '其他'];

  const handleSave = useCallback(async () => {
    if (!title.trim()) {
      Alert.alert('提示', '请输入任务标题');
      return;
    }
    try {
      await onUpdate({
        ...todo,
        title: title.trim(),
        category,
        date,
        subtasks,
      });
      onBack();
    } catch (err) {
      Alert.alert('保存失败', err.message);
    }
  }, [title, category, date, subtasks, todo, onUpdate, onBack]);

  const handleDelete = useCallback(() => {
    Alert.alert(
      '删除任务',
      `确定要删除「${todo?.title}」吗？`,
      [
        { text: '取消', style: 'cancel' },
        { text: '删除', style: 'destructive', onPress: () => { onDelete(todo); onBack(); } },
      ],
      { cancelable: true }
    );
  }, [todo, onDelete, onBack]);

  const handleAddSubtask = useCallback(() => {
    if (!newSubtask.trim()) return;
    const newItem = {
      id: Date.now(),
      title: newSubtask.trim(),
      completed: false,
    };
    setSubtasks([...subtasks, newItem]);
    setNewSubtask('');
  }, [newSubtask, subtasks]);

  const handleToggleSubtask = useCallback((index) => {
    const updated = [...subtasks];
    updated[index] = { ...updated[index], completed: !updated[index].completed };
    setSubtasks(updated);
  }, [subtasks]);

  const handleRemoveSubtask = useCallback((index) => {
    setSubtasks(subtasks.filter((_, i) => i !== index));
  }, [subtasks]);

  const completedSubtasks = subtasks.filter((s) => s.completed).length;
  const isCompleted = !!todo?.completed;

  return (
    <View style={styles.safe}>
      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
        showsVerticalScrollIndicator={false}
      >
        {/* 顶部导航 */}
        <View style={styles.header}>
          <Pressable
            style={({ pressed }) => [styles.backBtn, pressed && styles.backBtnPressed]}
            onPress={onBack}
          >
            <Ionicons name="chevron-left" size={24} color={theme.text} />
          </Pressable>
          <Text style={styles.headerTitle}>任务详情</Text>
          <Pressable
            style={({ pressed }) => [styles.deleteBtn, pressed && styles.deleteBtnPressed]}
            onPress={handleDelete}
          >
            <Ionicons name="trash-outline" size={20} color={theme.danger} />
          </Pressable>
        </View>

        {/* 完成状态 */}
        <View style={styles.statusWrap}>
          <Pressable
            style={[styles.statusBtn, isCompleted && styles.statusBtnDone]}
            onPress={() => onUpdate({ ...todo, completed: !isCompleted })}
          >
            {isCompleted ? (
              <Ionicons name="checkmark-circle" size={20} color="#ffffff" />
            ) : (
              <Ionicons name="circle-outline" size={20} color={theme.textSoft} />
            )}
            <Text style={[styles.statusText, isCompleted && styles.statusTextDone]}>
              {isCompleted ? '已完成' : '标记完成'}
            </Text>
          </Pressable>
        </View>

        {/* 标题输入 */}
        <View style={styles.card}>
          <TextInput
            style={styles.titleInput}
            value={title}
            onChangeText={setTitle}
            placeholder="输入任务标题"
            placeholderTextColor={theme.placeholder}
            maxLength={100}
          />
        </View>

        {/* 分类选择 */}
        <View style={styles.card}>
          <Text style={styles.sectionLabel}>分类</Text>
          <View style={styles.categoryWrap}>
            {categories.map((cat) => (
              <Pressable
                key={cat}
                style={[styles.categoryChip, category === cat && styles.categoryChipActive]}
                onPress={() => setCategory(cat)}
              >
                <Text style={[styles.categoryText, category === cat && styles.categoryTextActive]}>
                  {cat}
                </Text>
              </Pressable>
            ))}
          </View>
        </View>

        {/* 日期选择 */}
        <View style={styles.card}>
          <Text style={styles.sectionLabel}>日期</Text>
          <Pressable
            style={({ pressed }) => [styles.datePicker, pressed && styles.datePickerPressed]}
            onPress={() => setShowCalendar(!showCalendar)}
          >
            <Ionicons name="calendar-outline" size={18} color={theme.textSoft} />
            <Text style={styles.dateText}>
              {date ? friendlyDate(date) : '选择日期'}
            </Text>
            <Ionicons
              name="chevron-down"
              size={16}
              color={theme.textFaint}
              style={{ transform: [{ rotate: showCalendar ? '180deg' : '0deg' }] }}
            />
          </Pressable>
          {showCalendar && (
            <View style={styles.calendarWrap}>
              <Calendar
                selectedDate={date}
                onSelectDate={(d) => {
                  setDate(d);
                  setShowCalendar(false);
                }}
                minDate={todayStr(-7)}
              />
            </View>
          )}
        </View>

        {/* 子任务 */}
        <View style={styles.card}>
          <View style={styles.sectionHeader}>
            <Text style={styles.sectionLabel}>子任务</Text>
            {subtasks.length > 0 && (
              <Text style={styles.subtaskCount}>
                {completedSubtasks}/{subtasks.length}
              </Text>
            )}
          </View>

          {/* 添加子任务 */}
          <View style={styles.addSubtaskRow}>
            <TextInput
              style={styles.subtaskInput}
              value={newSubtask}
              onChangeText={setNewSubtask}
              placeholder="添加子任务"
              placeholderTextColor={theme.placeholder}
              onSubmitEditing={handleAddSubtask}
            />
            <Pressable
              style={({ pressed }) => [styles.addSubtaskBtn, pressed && styles.addSubtaskBtnPressed]}
              onPress={handleAddSubtask}
            >
              <Ionicons name="add" size={18} color="#ffffff" />
            </Pressable>
          </View>

          {/* 子任务列表 */}
          <View style={styles.subtaskList}>
            {subtasks.map((subtask, index) => (
              <View key={subtask.id} style={styles.subtaskRow}>
                <Pressable
                  style={[styles.subtaskCheckbox, subtask.completed && styles.subtaskCheckboxDone]}
                  onPress={() => handleToggleSubtask(index)}
                >
                  {subtask.completed ? (
                    <Ionicons name="checkmark" size={14} color="#ffffff" />
                  ) : null}
                </Pressable>
                <Text
                  style={[styles.subtaskTitle, subtask.completed && styles.subtaskTitleDone]}
                >
                  {subtask.title}
                </Text>
                <Pressable
                  style={({ pressed }) => [styles.removeSubtaskBtn, pressed && styles.removeSubtaskBtnPressed]}
                  onPress={() => handleRemoveSubtask(index)}
                >
                  <Ionicons name="close-outline" size={14} color={theme.textFaint} />
                </Pressable>
              </View>
            ))}
          </View>
        </View>

        <View style={{ height: 120 }} />
      </ScrollView>

      {/* 底部保存按钮 */}
      <View style={styles.footer}>
        <Pressable
          style={({ pressed }) => [styles.saveBtn, pressed && styles.saveBtnPressed]}
          onPress={handleSave}
        >
          <Text style={styles.saveBtnText}>保存修改</Text>
        </Pressable>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  safe: {
    flex: 1,
  },
  scroll: {
    flex: 1,
  },
  scrollContent: {
    paddingHorizontal: 18,
    paddingTop: Platform.OS === 'ios' ? 56 : 40,
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 18,
  },
  backBtn: {
    width: 40,
    height: 40,
    borderRadius: 12,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: 'rgba(15,23,42,0.04)',
  },
  backBtnPressed: {
    backgroundColor: 'rgba(15,23,42,0.08)',
  },
  headerTitle: {
    color: theme.text,
    fontSize: 18,
    fontWeight: '700',
  },
  deleteBtn: {
    width: 40,
    height: 40,
    borderRadius: 12,
    alignItems: 'center',
    justifyContent: 'center',
  },
  deleteBtnPressed: {
    backgroundColor: 'rgba(239,68,68,0.12)',
  },
  statusWrap: {
    marginBottom: 18,
  },
  statusBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    paddingHorizontal: 16,
    paddingVertical: 12,
    borderRadius: 14,
    backgroundColor: 'rgba(15,23,42,0.04)',
    borderWidth: 1,
    borderColor: theme.border,
  },
  statusBtnDone: {
    backgroundColor: theme.success,
    borderColor: theme.success,
  },
  statusText: {
    color: theme.textSoft,
    fontSize: 14,
    fontWeight: '600',
  },
  statusTextDone: {
    color: '#ffffff',
  },
  card: {
    borderRadius: 18,
    borderWidth: 1,
    borderColor: theme.glassBorder,
    padding: 16,
    backgroundColor: theme.glassCard,
    ...theme.shadow.glass,
    marginBottom: 14,
  },
  titleInput: {
    fontSize: 20,
    fontWeight: '700',
    color: theme.text,
    backgroundColor: 'transparent',
  },
  sectionLabel: {
    color: theme.textSoft,
    fontSize: 12,
    marginBottom: 12,
  },
  sectionHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 12,
  },
  subtaskCount: {
    color: theme.textSoft,
    fontSize: 12,
    fontWeight: '600',
  },
  categoryWrap: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 8,
  },
  categoryChip: {
    paddingHorizontal: 14,
    paddingVertical: 8,
    borderRadius: 10,
    borderWidth: 1,
    borderColor: theme.border,
    backgroundColor: 'rgba(15,23,42,0.02)',
  },
  categoryChipActive: {
    borderColor: theme.primaryBorder,
    backgroundColor: theme.primarySoft,
  },
  categoryText: {
    color: theme.textSoft,
    fontSize: 13,
    fontWeight: '600',
  },
  categoryTextActive: {
    color: theme.primaryDark,
  },
  datePicker: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    paddingVertical: 12,
    backgroundColor: theme.glassInputBg,
    borderRadius: 12,
    paddingHorizontal: 14,
  },
  datePickerPressed: {
    backgroundColor: theme.glassInputFocusBg,
  },
  dateText: {
    flex: 1,
    color: theme.text,
    fontSize: 14,
    fontWeight: '500',
  },
  calendarWrap: {
    marginTop: 12,
  },
  addSubtaskRow: {
    flexDirection: 'row',
    gap: 8,
    marginBottom: 12,
  },
  subtaskInput: {
    flex: 1,
    paddingHorizontal: 14,
    paddingVertical: 10,
    borderRadius: 12,
    backgroundColor: theme.glassInputBg,
    borderWidth: 1,
    borderColor: theme.glassBorderSoft,
    color: theme.text,
    fontSize: 14,
  },
  addSubtaskBtn: {
    width: 44,
    height: 44,
    borderRadius: 12,
    backgroundColor: theme.primary,
    alignItems: 'center',
    justifyContent: 'center',
    ...theme.shadow.glow,
  },
  addSubtaskBtnPressed: {
    transform: [{ scale: 0.96 }],
    backgroundColor: theme.primaryDark,
  },
  subtaskList: {
    gap: 8,
  },
  subtaskRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
  },
  subtaskCheckbox: {
    width: 22,
    height: 22,
    borderRadius: 11,
    borderWidth: 1.5,
    borderColor: 'rgba(15,23,42,0.20)',
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: 'rgba(255,255,255,0.5)',
  },
  subtaskCheckboxDone: {
    backgroundColor: theme.success,
    borderColor: theme.success,
  },
  subtaskTitle: {
    flex: 1,
    color: theme.text,
    fontSize: 14,
  },
  subtaskTitleDone: {
    textDecorationLine: 'line-through',
    color: theme.textFaint,
  },
  removeSubtaskBtn: {
    padding: 6,
    borderRadius: 8,
  },
  removeSubtaskBtnPressed: {
    backgroundColor: 'rgba(239,68,68,0.10)',
  },
  footer: {
    position: 'absolute',
    left: 0,
    right: 0,
    bottom: 0,
    paddingHorizontal: 18,
    paddingVertical: 16,
    paddingBottom: Platform.OS === 'ios' ? 32 : 16,
    backgroundColor: 'rgba(248,250,252,0.95)',
    backdropFilter: 'blur(20px)',
    borderTopWidth: 1,
    borderTopColor: theme.divider,
  },
  saveBtn: {
    paddingVertical: 14,
    borderRadius: 14,
    backgroundColor: theme.primary,
    alignItems: 'center',
    ...theme.shadow.glow,
  },
  saveBtnPressed: {
    transform: [{ scale: 0.98 }],
    backgroundColor: theme.primaryDark,
  },
  saveBtnText: {
    color: '#ffffff',
    fontSize: 15,
    fontWeight: '700',
  },
});

export default TodoDetailScreen;
