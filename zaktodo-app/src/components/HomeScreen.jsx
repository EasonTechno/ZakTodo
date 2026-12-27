// HomeScreen.jsx - 主页面（待办列表）浅色版
// 参考 Apple HIG：浅色玻璃卡片 + 主色实色 + 大标题层级
import React, { useCallback } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  Pressable,
  RefreshControl,
  ActivityIndicator,
  Platform,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import TodoItem from './TodoItem';
import { formatFullDate, todayStr } from '../utils';
import { theme } from '../theme';

function HomeScreen({
  todos,
  loading,
  refreshing,
  onRefresh,
  onToggle,
  onDelete,
  onAddPress,
  onTodoPress,
}) {
  const pending = todos.filter((t) => !t.completed);
  const completed = todos.filter((t) => t.completed);

  const renderItem = useCallback(
    (todo) => (
      <TodoItem key={String(todo.id)} todo={todo} onToggle={onToggle} onDelete={onDelete} onPress={onTodoPress} />
    ),
    [onToggle, onDelete, onTodoPress]
  );

  return (
    <View style={styles.safe}>
      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
        showsVerticalScrollIndicator={false}
        refreshControl={
          <RefreshControl
            refreshing={refreshing}
            onRefresh={onRefresh}
            tintColor={theme.primary}
            colors={[theme.primary]}
          />
        }
      >
        {/* 顶部标题区 */}
        <View style={styles.header}>
          <View style={styles.logoWrap}>
            <View style={styles.logo}>
              <Ionicons name="checkmark-done" size={22} color="#ffffff" />
            </View>
            <View>
              <Text style={styles.brandTitle}>ZakTodo</Text>
              <Text style={styles.dateText}>{formatFullDate(todayStr(0))}</Text>
            </View>
          </View>
        </View>

        {/* 统计卡片 */}
        <View style={styles.statsRow}>
          <View style={styles.statCard}>
            <View style={styles.statInner}>
              <View style={[styles.statDot, styles.statDotPending]} />
              <Text style={styles.statNum}>{pending.length}</Text>
              <Text style={styles.statLabel}>待完成</Text>
            </View>
          </View>
          <View style={styles.statCard}>
            <View style={styles.statInner}>
              <View style={[styles.statDot, styles.statDotDone]} />
              <Text style={styles.statNumSuccess}>{completed.length}</Text>
              <Text style={styles.statLabel}>已完成</Text>
            </View>
          </View>
        </View>

        {/* 任务列表 */}
        {loading && todos.length === 0 ? (
          <View style={styles.emptyWrap}>
            <ActivityIndicator size="large" color={theme.primary} />
            <Text style={styles.emptyText}>加载中…</Text>
          </View>
        ) : todos.length === 0 ? (
          <View style={styles.emptyWrap}>
            <Ionicons name="clipboard-outline" size={56} color="rgba(99,102,241,0.30)" />
            <Text style={styles.emptyText}>还没有任务，点击下方按钮添加</Text>
          </View>
        ) : (
          <View style={styles.listWrap}>
            {pending.length > 0 ? (
              <Text style={styles.sectionTitle}>待完成 · {pending.length}</Text>
            ) : null}
            {pending.map(renderItem)}

            {completed.length > 0 ? (
              <Text style={[styles.sectionTitle, styles.sectionTitleDone]}>
                已完成 · {completed.length}
              </Text>
            ) : null}
            {completed.map(renderItem)}
          </View>
        )}

        <View style={{ height: 110 }} />
      </ScrollView>

      {/* 添加按钮 - 悬浮 */}
      <Pressable
        style={({ pressed }) => [styles.fab, pressed && styles.fabPressed]}
        onPress={onAddPress}
        accessibilityLabel="添加任务"
      >
        <Ionicons name="add" size={28} color="#ffffff" />
      </Pressable>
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
    paddingTop: Platform.OS === 'ios' ? 64 : 56,
  },
  header: {
    marginBottom: 18,
  },
  logoWrap: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  logo: {
    width: 46,
    height: 46,
    borderRadius: 14,
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 12,
    backgroundColor: theme.primary,
    ...theme.shadow.glow,
  },
  brandTitle: {
    color: theme.text,
    fontSize: 22,
    fontWeight: '700',
    letterSpacing: 0.5,
  },
  dateText: {
    color: theme.textSoft,
    fontSize: 12,
    marginTop: 2,
  },
  statsRow: {
    flexDirection: 'row',
    gap: 12,
    marginBottom: 18,
  },
  statCard: {
    flex: 1,
    borderRadius: 18,
    overflow: 'hidden',
    borderWidth: 1,
    borderColor: theme.glassBorder,
    backgroundColor: theme.glassCard,
    ...theme.shadow.glass,
  },
  statInner: {
    paddingVertical: 18,
    paddingHorizontal: 16,
    alignItems: 'center',
  },
  statDot: {
    width: 8,
    height: 8,
    borderRadius: 4,
    marginBottom: 10,
  },
  statDotPending: {
    backgroundColor: theme.primary,
  },
  statDotDone: {
    backgroundColor: theme.success,
  },
  statNum: {
    color: theme.primaryDark,
    fontSize: 28,
    fontWeight: '700',
  },
  statNumSuccess: {
    color: theme.success,
    fontSize: 28,
    fontWeight: '700',
  },
  statLabel: {
    color: theme.textSoft,
    fontSize: 12,
    marginTop: 4,
  },
  sectionTitle: {
    color: theme.text,
    fontSize: 14,
    fontWeight: '600',
    marginTop: 8,
    marginBottom: 12,
    marginLeft: 4,
  },
  sectionTitleDone: {
    color: theme.textFaint,
    marginTop: 18,
  },
  listWrap: {
    paddingBottom: 8,
  },
  emptyWrap: {
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: 60,
    gap: 12,
  },
  emptyText: {
    color: theme.textSoft,
    fontSize: 13,
  },
  fab: {
    position: 'absolute',
    right: 20,
    bottom: 110,
    width: 56,
    height: 56,
    borderRadius: 28,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: theme.primary,
    ...theme.shadow.fab,
  },
  fabPressed: {
    transform: [{ scale: 0.94 }],
    backgroundColor: theme.primaryDark,
  },
});

export default HomeScreen;
