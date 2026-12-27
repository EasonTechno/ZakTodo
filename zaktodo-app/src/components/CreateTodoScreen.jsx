// CreateTodoScreen.jsx - 新建任务独立页面（浅色版）
// 参考 Apple HIG：模态推入式独立页面，大标题 + 卡片分组表单
import React, { useState, useCallback, useRef, useEffect } from 'react';
import {
  View,
  Text,
  StyleSheet,
  Pressable,
  TextInput,
  ScrollView,
  KeyboardAvoidingView,
  Platform,
  Alert,
  StatusBar,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { LinearGradient } from 'expo-linear-gradient';
import { CATEGORIES, todayStr, formatFullDate } from '../utils';
import { theme } from '../theme';
import Calendar from './Calendar';

function CreateTodoScreen({ onSubmit, onCancel }) {
  const [title, setTitle] = useState('');
  const [category, setCategory] = useState('工作');
  const [date, setDate] = useState(todayStr(0));
  const [subtasks, setSubtasks] = useState([]);
  const [newSubtask, setNewSubtask] = useState('');
  const [showSubtasks, setShowSubtasks] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const titleRef = useRef(null);
  const subtaskRef = useRef(null);

  useEffect(() => {
    const t = setTimeout(() => titleRef.current?.focus(), 320);
    return () => clearTimeout(t);
  }, []);

  const handleAddSubtask = useCallback(() => {
    const trimmed = newSubtask.trim();
    if (!trimmed) return;
    setSubtasks((prev) => [
      ...prev,
      { id: Date.now() + Math.random(), title: trimmed, completed: false },
    ]);
    setNewSubtask('');
    subtaskRef.current?.focus();
  }, [newSubtask]);

  const handleToggleSubtask = useCallback((index) => {
    setSubtasks((prev) =>
      prev.map((s, i) =>
        i === index ? { ...s, completed: !s.completed } : s
      )
    );
  }, []);

  const handleRemoveSubtask = useCallback((index) => {
    setSubtasks((prev) => prev.filter((_, i) => i !== index));
  }, []);

  const handleSubmit = useCallback(async () => {
    const trimmed = title.trim();
    if (!trimmed) {
      Alert.alert('提示', '请输入任务标题');
      titleRef.current?.focus();
      return;
    }
    if (submitting) return;
    setSubmitting(true);
    try {
      await onSubmit({ title: trimmed, category, date, subtasks });
    } finally {
      setSubmitting(false);
    }
  }, [title, category, date, subtasks, onSubmit, submitting]);

  return (
    <View style={styles.root}>
      <StatusBar style="dark" />

      {/* 顶部导航栏：取消 / 标题 / 保存 */}
      <View style={styles.navBar}>
        <Pressable
          style={({ pressed }) => [styles.navBtn, pressed && styles.navBtnPressed]}
          onPress={onCancel}
          accessibilityLabel="取消"
        >
          <Text style={styles.navBtnText}>取消</Text>
        </Pressable>
        <Text style={styles.navTitle}>新建任务</Text>
        <Pressable
          style={({ pressed }) => [
            styles.navBtn,
            styles.navSaveBtn,
            pressed && styles.navBtnPressed,
            submitting && styles.navSaveDisabled,
          ]}
          onPress={handleSubmit}
          disabled={submitting}
          accessibilityLabel="保存"
        >
          <Text style={styles.navSaveText}>{submitting ? '保存中…' : '保存'}</Text>
        </Pressable>
      </View>

      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
        style={styles.avoidWrap}
      >
        <ScrollView
          style={styles.scroll}
          contentContainerStyle={styles.scrollContent}
          showsVerticalScrollIndicator={false}
          keyboardShouldPersistTaps="handled"
        >
          {/* 大标题区 */}
          <View style={styles.hero}>
            <View style={styles.heroBadge}>
              <LinearGradient
                colors={[theme.primary, theme.primaryDark]}
                start={{ x: 0, y: 0 }}
                end={{ x: 1, y: 1 }}
                style={styles.heroBadgeGradient}
              >
                <Ionicons name="create-outline" size={20} color="#ffffff" />
              </LinearGradient>
            </View>
            <Text style={styles.heroTitle}>添加新任务</Text>
            <Text style={styles.heroSubtitle}>记录下你想完成的事</Text>
          </View>

          {/* 任务标题 */}
          <View style={styles.sectionWrap}>
            <Text style={styles.label}>任务标题</Text>
            <View style={styles.card}>
              <TextInput
                ref={titleRef}
                style={styles.titleInput}
                placeholder="例如：完成项目周报"
                placeholderTextColor={theme.placeholder}
                value={title}
                onChangeText={setTitle}
                maxLength={100}
                returnKeyType="next"
                multiline={false}
              />
              <Text style={styles.counter}>{title.length}/100</Text>
            </View>
          </View>

          {/* 分类选择 */}
          <View style={styles.sectionWrap}>
            <Text style={styles.label}>分类</Text>
            <View style={styles.catRow}>
              {CATEGORIES.map((c) => {
                const active = c === category;
                return (
                  <Pressable
                    key={c}
                    style={({ pressed }) => [
                      styles.catChip,
                      active && styles.catChipActive,
                      pressed && styles.catChipPressed,
                    ]}
                    onPress={() => setCategory(c)}
                  >
                    {active ? (
                      <LinearGradient
                        colors={[theme.primary, theme.primaryDark]}
                        start={{ x: 0, y: 0 }}
                        end={{ x: 1, y: 1 }}
                        style={styles.catChipGradient}
                      >
                        <Text style={styles.catChipTextActive}>{c}</Text>
                      </LinearGradient>
                    ) : (
                      <Text style={styles.catChipText}>{c}</Text>
                    )}
                  </Pressable>
                );
              })}
            </View>
          </View>

          {/* 日期选择 */}
          <View style={styles.sectionWrap}>
            <Text style={styles.label}>日期</Text>
            <View style={styles.dateQuickRow}>
              <Pressable
                style={({ pressed }) => [
                  styles.dateChip,
                  date === todayStr(0) && styles.dateChipActive,
                  pressed && styles.dateChipPressed,
                ]}
                onPress={() => setDate(todayStr(0))}
              >
                <Text
                  style={[
                    styles.dateChipText,
                    date === todayStr(0) && styles.dateChipTextActive,
                  ]}
                >
                  今天
                </Text>
              </Pressable>
              <Pressable
                style={({ pressed }) => [
                  styles.dateChip,
                  date === todayStr(1) && styles.dateChipActive,
                  pressed && styles.dateChipPressed,
                ]}
                onPress={() => setDate(todayStr(1))}
              >
                <Text
                  style={[
                    styles.dateChipText,
                    date === todayStr(1) && styles.dateChipTextActive,
                  ]}
                >
                  明天
                </Text>
              </Pressable>
              <Pressable
                style={({ pressed }) => [
                  styles.dateChip,
                  date === todayStr(2) && styles.dateChipActive,
                  pressed && styles.dateChipPressed,
                ]}
                onPress={() => setDate(todayStr(2))}
              >
                <Text
                  style={[
                    styles.dateChipText,
                    date === todayStr(2) && styles.dateChipTextActive,
                  ]}
                >
                  后天
                </Text>
              </Pressable>
            </View>
            <View style={styles.datePreviewRow}>
              <Ionicons name="calendar" size={16} color={theme.textSoft} />
              <Text style={styles.datePreview}>{formatFullDate(date)}</Text>
            </View>
            <Calendar value={date} onChange={setDate} />
          </View>

          {/* 子任务 */}
          <View style={styles.sectionWrap}>
            <Pressable
              style={styles.subtaskHeader}
              onPress={() => setShowSubtasks(!showSubtasks)}
            >
              <Text style={styles.label}>子任务</Text>
              <View style={styles.subtaskHeaderRight}>
                {subtasks.length > 0 && (
                  <Text style={styles.subtaskCountBadge}>
                    {subtasks.filter(s => s.completed).length}/{subtasks.length}
                  </Text>
                )}
                <Ionicons
                  name={showSubtasks ? 'chevron-up' : 'chevron-down'}
                  size={18}
                  color={theme.textSoft}
                />
              </View>
            </Pressable>

            {showSubtasks && (
              <View style={styles.card}>
                <View style={styles.addSubtaskRow}>
                  <TextInput
                    ref={subtaskRef}
                    style={styles.subtaskInput}
                    value={newSubtask}
                    onChangeText={setNewSubtask}
                    placeholder="添加子任务"
                    placeholderTextColor={theme.placeholder}
                    onSubmitEditing={handleAddSubtask}
                    returnKeyType="done"
                  />
                  <Pressable
                    style={({ pressed }) => [
                      styles.addSubtaskBtn,
                      pressed && styles.addSubtaskBtnPressed,
                    ]}
                    onPress={handleAddSubtask}
                  >
                    <Ionicons name="add" size={18} color="#ffffff" />
                  </Pressable>
                </View>

                {subtasks.length > 0 && (
                  <View style={styles.subtaskList}>
                    {subtasks.map((subtask, index) => (
                      <View key={subtask.id} style={styles.subtaskRow}>
                        <Pressable
                          style={[
                            styles.subtaskCheckbox,
                            subtask.completed && styles.subtaskCheckboxDone,
                          ]}
                          onPress={() => handleToggleSubtask(index)}
                        >
                          {subtask.completed ? (
                            <Ionicons name="checkmark" size={14} color="#ffffff" />
                          ) : null}
                        </Pressable>
                        <Text
                          style={[
                            styles.subtaskTitle,
                            subtask.completed && styles.subtaskTitleDone,
                          ]}
                          numberOfLines={1}
                        >
                          {subtask.title}
                        </Text>
                        <Pressable
                          style={({ pressed }) => [
                            styles.removeSubtaskBtn,
                            pressed && styles.removeSubtaskBtnPressed,
                          ]}
                          onPress={() => handleRemoveSubtask(index)}
                        >
                          <Ionicons name="close-outline" size={16} color={theme.textFaint} />
                        </Pressable>
                      </View>
                    ))}
                  </View>
                )}
              </View>
            )}
          </View>

          {/* 底部主按钮（备用，导航栏也有保存） */}
          <Pressable
            style={({ pressed }) => [
              styles.submitBtn,
              pressed && styles.submitBtnPressed,
              submitting && styles.submitDisabled,
            ]}
            onPress={handleSubmit}
            disabled={submitting}
          >
            <LinearGradient
              colors={[theme.primary, theme.primaryDark]}
              start={{ x: 0, y: 0 }}
              end={{ x: 1, y: 1 }}
              style={styles.submitGradient}
            >
              <Ionicons name="add-circle" size={20} color="#ffffff" />
              <Text style={styles.submitText}>
                {submitting ? '保存中…' : '添加任务'}
              </Text>
            </LinearGradient>
          </Pressable>

          <View style={{ height: 40 }} />
        </ScrollView>
      </KeyboardAvoidingView>
    </View>
  );
}

const styles = StyleSheet.create({
  root: {
    flex: 1,
    backgroundColor: theme.bg,
  },
  // 顶部导航栏
  navBar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 16,
    paddingTop: Platform.OS === 'ios' ? 56 : 40,
    paddingBottom: 12,
    backgroundColor: 'rgba(255,255,255,0.7)',
    borderBottomWidth: 1,
    borderBottomColor: theme.divider,
  },
  navBtn: {
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderRadius: 10,
    minWidth: 64,
    alignItems: 'center',
  },
  navBtnPressed: {
    backgroundColor: 'rgba(15,23,42,0.04)',
    transform: [{ scale: 0.97 }],
  },
  navBtnText: {
    color: theme.textSoft,
    fontSize: 15,
    fontWeight: '500',
  },
  navTitle: {
    color: theme.text,
    fontSize: 17,
    fontWeight: '700',
  },
  navSaveBtn: {
    backgroundColor: theme.primary,
    ...theme.shadow.glow,
  },
  navSaveText: {
    color: '#ffffff',
    fontSize: 15,
    fontWeight: '700',
  },
  navSaveDisabled: {
    opacity: 0.5,
  },
  avoidWrap: {
    flex: 1,
  },
  scroll: {
    flex: 1,
  },
  scrollContent: {
    paddingHorizontal: 18,
    paddingTop: 18,
  },
  // 大标题区
  hero: {
    alignItems: 'center',
    marginBottom: 24,
    marginTop: 8,
  },
  heroBadge: {
    width: 56,
    height: 56,
    borderRadius: 18,
    overflow: 'hidden',
    marginBottom: 12,
    ...theme.shadow.glow,
  },
  heroBadgeGradient: {
    width: '100%',
    height: '100%',
    alignItems: 'center',
    justifyContent: 'center',
  },
  heroTitle: {
    color: theme.text,
    fontSize: 26,
    fontWeight: '700',
    letterSpacing: -0.3,
  },
  heroSubtitle: {
    color: theme.textSoft,
    fontSize: 13,
    marginTop: 4,
  },
  sectionWrap: {
    marginBottom: 22,
  },
  label: {
    color: theme.textSoft,
    fontSize: 13,
    fontWeight: '600',
    marginBottom: 10,
    marginLeft: 4,
    letterSpacing: 0.2,
  },
  card: {
    borderRadius: 16,
    borderWidth: 1,
    borderColor: theme.glassBorder,
    paddingHorizontal: 14,
    paddingVertical: 12,
    backgroundColor: theme.glassCard,
    ...theme.shadow.glass,
  },
  titleInput: {
    color: theme.text,
    fontSize: 16,
    fontWeight: '500',
    minHeight: 24,
    padding: 0,
  },
  counter: {
    color: theme.textFaint,
    fontSize: 11,
    marginTop: 6,
    textAlign: 'right',
  },
  catRow: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 10,
  },
  catChip: {
    borderRadius: 14,
    overflow: 'hidden',
    borderWidth: 1,
    borderColor: theme.border,
    backgroundColor: 'rgba(255,255,255,0.65)',
    ...theme.shadow.glass,
  },
  catChipActive: {
    borderColor: 'transparent',
  },
  catChipPressed: {
    transform: [{ scale: 0.96 }],
  },
  catChipGradient: {
    paddingHorizontal: 16,
    paddingVertical: 9,
  },
  catChipText: {
    color: theme.text,
    fontSize: 13,
    fontWeight: '500',
    paddingHorizontal: 16,
    paddingVertical: 9,
  },
  catChipTextActive: {
    color: '#ffffff',
    fontSize: 13,
    fontWeight: '700',
  },
  dateQuickRow: {
    flexDirection: 'row',
    gap: 10,
    marginBottom: 10,
  },
  dateChip: {
    flex: 1,
    paddingVertical: 10,
    borderRadius: 14,
    alignItems: 'center',
    borderWidth: 1,
    borderColor: theme.border,
    backgroundColor: 'rgba(255,255,255,0.65)',
    ...theme.shadow.glass,
  },
  dateChipActive: {
    borderColor: theme.primary,
    backgroundColor: theme.primarySoft,
  },
  dateChipPressed: {
    transform: [{ scale: 0.97 }],
  },
  dateChipText: {
    color: theme.text,
    fontSize: 13,
    fontWeight: '500',
  },
  dateChipTextActive: {
    color: theme.primaryDark,
    fontWeight: '700',
  },
  datePreviewRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    marginBottom: 12,
    marginTop: 4,
    paddingHorizontal: 4,
  },
  datePreview: {
    color: theme.textSoft,
    fontSize: 13,
    fontWeight: '500',
  },
  submitBtn: {
    marginTop: 16,
    borderRadius: 16,
    overflow: 'hidden',
    ...theme.shadow.glow,
  },
  submitBtnPressed: {
    transform: [{ scale: 0.98 }],
    opacity: 0.95,
  },
  submitDisabled: {
    opacity: 0.5,
  },
  submitGradient: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    paddingVertical: 16,
  },
  submitText: {
    color: '#ffffff',
    fontSize: 16,
    fontWeight: '700',
  },
  subtaskHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 10,
  },
  subtaskHeaderRight: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  subtaskCountBadge: {
    fontSize: 12,
    fontWeight: '600',
    color: theme.primary,
    backgroundColor: theme.primarySoft,
    paddingHorizontal: 8,
    paddingVertical: 2,
    borderRadius: 999,
    overflow: 'hidden',
  },
  addSubtaskRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    marginBottom: 12,
  },
  subtaskInput: {
    flex: 1,
    backgroundColor: theme.glassInputBg,
    borderRadius: theme.radius.md,
    paddingHorizontal: 12,
    paddingVertical: 10,
    fontSize: 14,
    color: theme.text,
    borderWidth: 1,
    borderColor: theme.border,
  },
  addSubtaskBtn: {
    width: 36,
    height: 36,
    borderRadius: theme.radius.md,
    backgroundColor: theme.primary,
    alignItems: 'center',
    justifyContent: 'center',
  },
  addSubtaskBtnPressed: {
    backgroundColor: theme.primaryDark,
    transform: [{ scale: 0.95 }],
  },
  subtaskList: {
    gap: 8,
  },
  subtaskRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    paddingVertical: 6,
  },
  subtaskCheckbox: {
    width: 20,
    height: 20,
    borderRadius: 6,
    borderWidth: 2,
    borderColor: theme.borderStrong,
    alignItems: 'center',
    justifyContent: 'center',
    flexShrink: 0,
  },
  subtaskCheckboxDone: {
    backgroundColor: theme.success,
    borderColor: theme.success,
  },
  subtaskTitle: {
    flex: 1,
    fontSize: 14,
    color: theme.text,
  },
  subtaskTitleDone: {
    color: theme.textFaint,
    textDecorationLine: 'line-through',
  },
  removeSubtaskBtn: {
    padding: 4,
  },
  removeSubtaskBtnPressed: {
    opacity: 0.6,
  },
});

export default CreateTodoScreen;
