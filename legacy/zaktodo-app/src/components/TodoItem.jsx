// TodoItem.jsx - 单个任务项组件（浅色版）
// 浅色玻璃拟态风格的任务卡片
import React, { memo } from 'react';
import { View, Text, StyleSheet, Pressable, Alert } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { friendlyDate, categoryColor } from '../utils';
import { theme } from '../theme';

function TodoItemImpl({ todo, onToggle, onDelete, onPress }) {
  const cat = categoryColor(todo.category);
  const completed = !!todo.completed;

  const handleDelete = () => {
    Alert.alert(
      '删除任务',
      `确定要删除「${todo.title}」吗？`,
      [
        { text: '取消', style: 'cancel' },
        { text: '删除', style: 'destructive', onPress: () => onDelete(todo) },
      ],
      { cancelable: true }
    );
  };

  return (
    <View style={styles.wrapper}>
      <Pressable
        style={styles.card}
        onPress={() => onPress?.(todo)}
      >
        <View style={styles.cardInner}>
          <View style={styles.content}>
            <Pressable
              style={[styles.checkbox, completed && styles.checkboxDone]}
              onPress={(e) => { e.stopPropagation(); onToggle(todo); }}
              accessibilityLabel={completed ? '标记为未完成' : '标记为已完成'}
            >
              {completed ? (
                <Ionicons name="checkmark" size={18} color="#ffffff" />
              ) : null}
            </Pressable>

            <View style={styles.textWrap}>
              <Text
                style={[styles.title, completed && styles.titleDone]}
                numberOfLines={2}
              >
                {todo.title}
              </Text>
              <View style={styles.metaRow}>
                <View style={[styles.catTag, { backgroundColor: cat.bg, borderColor: cat.border }]}>
                  <Text style={[styles.catText, { color: cat.color }]}>{todo.category}</Text>
                </View>
                {todo.date ? (
                  <View style={styles.dateRow}>
                    <Ionicons name="calendar-outline" size={12} color={theme.textFaint} />
                    <Text style={styles.dateText}>{friendlyDate(todo.date)}</Text>
                  </View>
                ) : null}
              </View>
            </View>

            <Pressable
              style={({ pressed }) => [
                styles.delBtn,
                pressed && styles.delBtnPressed,
              ]}
              onPress={(e) => { e.stopPropagation(); handleDelete(); }}
              accessibilityLabel="删除任务"
            >
              <Ionicons name="trash-outline" size={18} color={theme.danger} />
            </Pressable>
          </View>
        </View>
      </Pressable>
    </View>
  );
}

const styles = StyleSheet.create({
  wrapper: {
    marginBottom: 12,
    borderRadius: 18,
    overflow: 'hidden',
    ...theme.shadow.glass,
  },
  card: {
    borderRadius: 18,
    overflow: 'hidden',
  },
  cardInner: {
    borderRadius: 18,
    borderWidth: 1,
    borderColor: theme.glassBorderSoft,
    overflow: 'hidden',
    backgroundColor: theme.glassCard,
  },
  content: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: 14,
    paddingVertical: 14,
  },
  checkbox: {
    width: 26,
    height: 26,
    borderRadius: 13,
    borderWidth: 2,
    borderColor: 'rgba(15,23,42,0.20)',
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 12,
    backgroundColor: 'rgba(255,255,255,0.5)',
  },
  checkboxDone: {
    backgroundColor: theme.success,
    borderColor: theme.success,
  },
  textWrap: {
    flex: 1,
    marginRight: 8,
  },
  title: {
    color: theme.text,
    fontSize: 15,
    fontWeight: '600',
    lineHeight: 20,
  },
  titleDone: {
    textDecorationLine: 'line-through',
    color: theme.textFaint,
  },
  metaRow: {
    flexDirection: 'row',
    alignItems: 'center',
    marginTop: 6,
    flexWrap: 'wrap',
  },
  catTag: {
    paddingHorizontal: 8,
    paddingVertical: 2,
    borderRadius: 8,
    borderWidth: 1,
    marginRight: 8,
  },
  catText: {
    fontSize: 11,
    fontWeight: '600',
  },
  dateRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
  },
  dateText: {
    color: theme.textFaint,
    fontSize: 11,
    marginLeft: 3,
  },
  delBtn: {
    padding: 8,
    borderRadius: 10,
  },
  delBtnPressed: {
    backgroundColor: 'rgba(239,68,68,0.12)',
  },
});

// memoize 避免不必要的重渲染
export const TodoItem = memo(TodoItemImpl);
export default TodoItem;
