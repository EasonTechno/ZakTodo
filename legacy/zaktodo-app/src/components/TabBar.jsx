// TabBar.jsx - 底部导航栏（浅色版）
// 浅色玻璃拟态风格的三个标签：待办、统计、设置
import React from 'react';
import { View, Text, StyleSheet, Pressable } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { theme } from '../theme';

const TABS = [
  { key: 'home', label: '待办', icon: 'checkbox-outline', iconActive: 'checkbox' },
  { key: 'stats', label: '统计', icon: 'bar-chart-outline', iconActive: 'bar-chart' },
  { key: 'settings', label: '设置', icon: 'settings-outline', iconActive: 'settings' },
];

function TabBar({ activeTab, onChange }) {
  return (
    <View style={styles.wrap}>
      <View style={styles.bar}>
        {TABS.map((tab) => {
          const active = activeTab === tab.key;
          return (
            <Pressable
              key={tab.key}
              style={styles.tab}
              onPress={() => onChange(tab.key)}
              accessibilityRole="tab"
              accessibilityLabel={tab.label}
              accessibilityState={{ selected: active }}
            >
              <View style={active ? styles.tabInnerActive : styles.tabInner}>
                <Ionicons
                  name={active ? tab.iconActive : tab.icon}
                  size={20}
                  color={active ? '#ffffff' : theme.textFaint}
                />
                <Text style={[styles.label, active && styles.labelActive]}>
                  {tab.label}
                </Text>
              </View>
            </Pressable>
          );
        })}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: {
    position: 'absolute',
    left: 0,
    right: 0,
    bottom: 0,
    paddingHorizontal: 24,
    paddingBottom: 20,
  },
  bar: {
    flexDirection: 'row',
    borderRadius: 999,
    borderWidth: 1,
    borderColor: theme.glassBorder,
    padding: 8,
    backgroundColor: 'rgba(255,255,255,0.78)',
    ...theme.shadow.glassLg,
  },
  tab: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
  },
  tabInner: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: 14,
    paddingHorizontal: 16,
    borderRadius: 999,
    overflow: 'hidden',
  },
  tabInnerActive: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: 14,
    paddingHorizontal: 24,
    borderRadius: 999,
    backgroundColor: theme.primary,
    overflow: 'hidden',
    ...theme.shadow.glow,
  },
  label: {
    color: theme.textFaint,
    fontSize: 12,
    fontWeight: '500',
    marginLeft: 6,
  },
  labelActive: {
    color: '#ffffff',
    fontWeight: '600',
  },
});

export default TabBar;
