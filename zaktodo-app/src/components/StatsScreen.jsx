// StatsScreen.jsx - 统计页面（浅色版）
import React, { useMemo } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  RefreshControl,
  ActivityIndicator,
  Platform,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { getWeekDates, weekdayLabels, categoryColor } from '../utils';
import { theme } from '../theme';

function StatCard({ icon, value, label, accentColor }) {
  return (
    <View style={styles.card}>
      <View style={styles.cardInner}>
        <View style={[styles.cardIcon, { backgroundColor: `${accentColor}1f` }]}>
          <Ionicons name={icon} size={18} color={accentColor} />
        </View>
        <Text style={styles.cardNum}>{value}</Text>
        <Text style={styles.cardLabel}>{label}</Text>
      </View>
    </View>
  );
}

function StatsScreen({ stats, todos, loading, refreshing, onRefresh }) {
  // 本周任务趋势：基于 todos 计算每天完成数
  const weekData = useMemo(() => {
    const dates = getWeekDates();
    return dates.map((d, i) => {
      const count = todos.filter((t) => t.completed && t.date === d).length;
      return { date: d, label: weekdayLabels()[i], count };
    });
  }, [todos]);

  const maxCount = Math.max(1, ...weekData.map((w) => w.count));

  // 分类统计
  const categoryStats = useMemo(() => {
    const map = new Map();
    todos.forEach((t) => {
      if (!map.has(t.category)) {
        map.set(t.category, { total: 0, completed: 0 });
      }
      const s = map.get(t.category);
      s.total += 1;
      if (t.completed) s.completed += 1;
    });
    return Array.from(map.entries())
      .map(([category, s]) => ({ category, ...s }))
      .sort((a, b) => b.total - a.total);
  }, [todos]);

  const isLoading = loading && !stats;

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
        <Text style={styles.pageTitle}>统计概览</Text>
        <Text style={styles.pageSubtitle}>追踪你的完成进度</Text>

        {isLoading ? (
          <View style={styles.loadingWrap}>
            <ActivityIndicator size="large" color={theme.primary} />
          </View>
        ) : (
          <>
            {/* 四个统计卡片 */}
            <View style={styles.cardsGrid}>
              <StatCard
                icon="checkmark-circle"
                value={stats?.weekCompleted ?? 0}
                label="本周完成"
                accentColor={theme.primary}
              />
              <StatCard
                icon="trending-up"
                value={stats?.dailyAverage ?? 0}
                label="日均任务"
                accentColor="#3b82f6"
              />
              <StatCard
                icon="stats-chart"
                value={`${stats?.completionRate ?? 0}%`}
                label="完成率"
                accentColor={theme.success}
              />
              <StatCard
                icon="flame"
                value={stats?.streakDays ?? 0}
                label="连续打卡"
                accentColor={theme.warning}
              />
            </View>

            {/* 本周任务趋势柱状图 */}
            <View style={styles.sectionWrap}>
              <Text style={styles.sectionTitle}>本周任务趋势</Text>
              <View style={styles.chartCard}>
                <View style={styles.chartRow}>
                  {weekData.map((w, idx) => {
                    const heightRatio = w.count / maxCount;
                    return (
                      <View key={String(idx)} style={styles.barCol}>
                        <View style={styles.barTrack}>
                          <View
                            style={[
                              styles.bar,
                              {
                                height: `${Math.max(heightRatio * 100, w.count > 0 ? 8 : 0)}%`,
                              },
                            ]}
                          >
                            {w.count > 0 ? (
                              <Text style={styles.barNum}>{w.count}</Text>
                            ) : null}
                          </View>
                        </View>
                        <Text style={styles.barLabel}>{w.label}</Text>
                      </View>
                    );
                  })}
                </View>
              </View>
            </View>

            {/* 分类统计进度条 */}
            <View style={styles.sectionWrap}>
              <Text style={styles.sectionTitle}>分类统计</Text>
              <View style={styles.catCard}>
                {categoryStats.length === 0 ? (
                  <Text style={styles.emptyText}>暂无数据</Text>
                ) : (
                  categoryStats.map((c) => {
                    const cat = categoryColor(c.category);
                    const rate =
                      c.total > 0 ? Math.round((c.completed / c.total) * 100) : 0;
                    return (
                      <View key={c.category} style={styles.catItem}>
                        <View style={styles.catHeader}>
                          <View style={styles.catNameWrap}>
                            <View style={[styles.catDot, { backgroundColor: cat.color }]} />
                            <Text style={styles.catName}>{c.category}</Text>
                          </View>
                          <Text style={styles.catCount}>
                            {c.completed}/{c.total} · {rate}%
                          </Text>
                        </View>
                        <View style={styles.progressTrack}>
                          <View
                            style={[
                              styles.progressFill,
                              {
                                width: `${rate}%`,
                                backgroundColor: cat.color,
                              },
                            ]}
                          />
                        </View>
                      </View>
                    );
                  })
                )}
              </View>
            </View>
          </>
        )}

        <View style={{ height: 110 }} />
      </ScrollView>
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
  pageTitle: {
    color: theme.text,
    fontSize: 24,
    fontWeight: '700',
  },
  pageSubtitle: {
    color: theme.textSoft,
    fontSize: 13,
    marginTop: 4,
    marginBottom: 18,
  },
  loadingWrap: {
    paddingVertical: 60,
    alignItems: 'center',
  },
  cardsGrid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 12,
    marginBottom: 8,
  },
  card: {
    width: '47%',
    flexGrow: 1,
    borderRadius: 18,
    overflow: 'hidden',
    borderWidth: 1,
    borderColor: theme.glassBorder,
    backgroundColor: theme.glassCard,
    ...theme.shadow.glass,
  },
  cardInner: {
    paddingVertical: 16,
    paddingHorizontal: 14,
    backgroundColor: theme.glassCard,
  },
  cardIcon: {
    width: 30,
    height: 30,
    borderRadius: 9,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 10,
  },
  cardNum: {
    color: theme.text,
    fontSize: 24,
    fontWeight: '700',
  },
  cardLabel: {
    color: theme.textSoft,
    fontSize: 12,
    marginTop: 4,
  },
  sectionWrap: {
    marginTop: 22,
  },
  sectionTitle: {
    color: theme.text,
    fontSize: 15,
    fontWeight: '600',
    marginBottom: 12,
    marginLeft: 4,
  },
  chartCard: {
    borderRadius: 18,
    borderWidth: 1,
    borderColor: theme.glassBorder,
    padding: 16,
    paddingBottom: 8,
    overflow: 'hidden',
    backgroundColor: theme.glassCard,
  },
  chartRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-end',
    height: 160,
  },
  barCol: {
    flex: 1,
    alignItems: 'center',
    height: '100%',
    justifyContent: 'flex-end',
  },
  barTrack: {
    width: 18,
    height: '85%',
    justifyContent: 'flex-end',
    alignItems: 'center',
  },
  bar: {
    width: '100%',
    backgroundColor: theme.primary,
    borderRadius: 6,
    alignItems: 'center',
    justifyContent: 'center',
    minHeight: 0,
  },
  barNum: {
    color: '#ffffff',
    fontSize: 10,
    fontWeight: '700',
    marginTop: -2,
  },
  barLabel: {
    color: theme.textSoft,
    fontSize: 11,
    marginTop: 8,
  },
  catCard: {
    borderRadius: 18,
    borderWidth: 1,
    borderColor: theme.glassBorder,
    padding: 16,
    backgroundColor: theme.glassCard,
  },
  catItem: {
    marginBottom: 16,
  },
  catHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 8,
  },
  catNameWrap: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  catDot: {
    width: 8,
    height: 8,
    borderRadius: 4,
    marginRight: 8,
  },
  catName: {
    color: theme.text,
    fontSize: 13,
    fontWeight: '600',
  },
  catCount: {
    color: theme.textSoft,
    fontSize: 12,
  },
  progressTrack: {
    width: '100%',
    height: 6,
    backgroundColor: 'rgba(15,23,42,0.06)',
    borderRadius: 3,
    overflow: 'hidden',
  },
  progressFill: {
    height: '100%',
    borderRadius: 3,
  },
  emptyText: {
    color: theme.textSoft,
    textAlign: 'center',
    paddingVertical: 20,
  },
});

export default StatsScreen;
