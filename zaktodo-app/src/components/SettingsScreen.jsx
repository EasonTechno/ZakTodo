import React, { useState, useEffect, useCallback } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  Pressable,
  Alert,
  ActivityIndicator,
  Platform,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { getApiBase, setApiBase, pingApi, getUser, clearAuth } from '../api';
import { theme } from '../theme';

const CLOUD_URL = 'https://todoserver.imnzak.cn/api';
const LOCAL_STORAGE_KEY = '__local_only__';

function SettingsScreen({ onApiBaseChange, onSync, syncStatus, onLogout, storageMode, onModeChange }) {
  const [testing, setTesting] = useState(false);
  const [testResult, setTestResult] = useState(null);
  const [user, setUser] = useState(null);

  useEffect(() => {
    getUser().then(u => setUser(u));
  }, [storageMode]);

  const handleModeChange = useCallback(async (mode) => {
    try {
      const url = mode === 'cloud' ? CLOUD_URL : LOCAL_STORAGE_KEY;
      await setApiBase(url);
      setTestResult(null);
      if (mode === 'local') {
        await clearAuth();
        setUser(null);
      }
      onModeChange?.(mode);
      onApiBaseChange?.();
    } catch (err) {
      Alert.alert('失败', `切换失败：${err.message}`);
    }
  }, [onModeChange, onApiBaseChange]);

  const handleTestCloud = useCallback(async () => {
    setTesting(true);
    setTestResult(null);
    try {
      const result = await pingApi(CLOUD_URL);
      setTestResult(result);
    } finally {
      setTesting(false);
    }
  }, []);

  return (
    <View style={styles.safe}>
      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
        showsVerticalScrollIndicator={false}
      >
        <Text style={styles.pageTitle}>设置</Text>
        <Text style={styles.pageSubtitle}>配置与关于</Text>

        {storageMode === 'cloud' && user && (
          <View style={styles.sectionWrap}>
            <Text style={styles.sectionTitle}>账户</Text>
            <View style={styles.card}>
              <View style={styles.userRow}>
                <View style={styles.userAvatar}>
                  <Ionicons name="person" size={24} color="#ffffff" />
                </View>
                <View style={styles.userInfo}>
                  <Text style={styles.username}>{user.username}</Text>
                  <Text style={styles.userSubtitle}>云端账户</Text>
                </View>
              </View>
              <View style={styles.divider} />
              <Pressable
                style={({ pressed }) => [styles.logoutBtn, pressed && styles.btnPressed]}
                onPress={onLogout}
              >
                <Ionicons name="log-out-outline" size={18} color={theme.danger} />
                <Text style={styles.logoutText}>退出登录</Text>
              </Pressable>
            </View>
          </View>
        )}

        <View style={styles.sectionWrap}>
          <Text style={styles.sectionTitle}>存储模式</Text>
          <View style={styles.card}>
            <View style={styles.modeRow}>
              <Pressable
                style={[styles.modeBtn, storageMode === 'cloud' && styles.modeBtnActive]}
                onPress={() => handleModeChange('cloud')}
              >
                <Ionicons name="cloud" size={20} color={storageMode === 'cloud' ? '#ffffff' : theme.textSoft} />
                <Text style={[styles.modeBtnText, storageMode === 'cloud' && styles.modeBtnTextActive]}>云端</Text>
              </Pressable>
              <Pressable
                style={[styles.modeBtn, storageMode === 'local' && styles.modeBtnActive]}
                onPress={() => handleModeChange('local')}
              >
                <Ionicons name="hardware-chip" size={20} color={storageMode === 'local' ? '#ffffff' : theme.textSoft} />
                <Text style={[styles.modeBtnText, storageMode === 'local' && styles.modeBtnTextActive]}>本地</Text>
              </Pressable>
            </View>
            <Text style={styles.modeDesc}>
              {storageMode === 'cloud'
                ? '数据存储在云端，多设备同步'
                : '数据存储在本地，离线可用'}
            </Text>
            {storageMode === 'cloud' && (
              <Pressable
                style={({ pressed }) => [styles.testBtn, pressed && styles.btnPressed]}
                onPress={handleTestCloud}
                disabled={testing}
              >
                {testing ? (
                  <ActivityIndicator size="small" color={theme.primary} />
                ) : (
                  <Text style={styles.testBtnText}>测试云端连接</Text>
                )}
              </Pressable>
            )}
            {testResult ? (
              <View
                style={[
                  styles.resultBox,
                  testResult.ok ? styles.resultOk : styles.resultFail,
                ]}
              >
                <Ionicons
                  name={testResult.ok ? 'checkmark-circle' : 'alert-circle'}
                  size={16}
                  color={testResult.ok ? theme.success : theme.danger}
                />
                <Text
                  style={[
                    styles.resultText,
                    { color: testResult.ok ? theme.success : theme.danger },
                  ]}
                >
                  {testResult.ok ? '连接成功' : testResult.message}
                </Text>
              </View>
            ) : null}
          </View>
        </View>

        <View style={styles.sectionWrap}>
          <Text style={styles.sectionTitle}>同步</Text>
          <View style={styles.card}>
            <View style={styles.syncRow}>
              <View style={styles.syncIcon}>
                <Ionicons name="refresh-cw" size={20} color={theme.primary} />
              </View>
              <View style={styles.syncText}>
                <Text style={styles.syncTitle}>同步数据</Text>
                <Text style={styles.syncDesc}>将本地任务与服务器同步</Text>
              </View>
              <Pressable
                style={({ pressed }) => [styles.syncBtn, pressed && styles.btnPressed]}
                onPress={onSync}
                disabled={syncStatus === 'syncing' || storageMode === 'local'}
              >
                {syncStatus === 'syncing' ? (
                  <ActivityIndicator size="small" color="#ffffff" />
                ) : (
                  <Text style={styles.syncBtnText}>同步</Text>
                )}
              </Pressable>
            </View>
            <View style={styles.divider} />
            <View style={styles.infoRow}>
              <Text style={styles.infoLabel}>存储方式</Text>
              <Text style={styles.infoValue}>
                {storageMode === 'cloud' ? '云端 + 本地缓存' : 'SQLite 本地数据库'}
              </Text>
            </View>
            <View style={styles.infoRow}>
              <Text style={styles.infoLabel}>同步模式</Text>
              <Text style={styles.infoValue}>
                {storageMode === 'cloud' ? '云端优先' : '仅本地'}
              </Text>
            </View>
          </View>
        </View>

        <View style={styles.sectionWrap}>
          <Text style={styles.sectionTitle}>关于</Text>
          <View style={styles.card}>
            <View style={styles.aboutRow}>
              <View style={styles.aboutLogo}>
                <Ionicons name="checkmark-done" size={26} color="#ffffff" />
              </View>
              <View style={styles.aboutText}>
                <Text style={styles.appName}>ZakTodo</Text>
                <Text style={styles.appDesc}>多端互通的待办事项管理软件</Text>
              </View>
            </View>

            <View style={styles.divider} />

            <View style={styles.infoRow}>
              <Text style={styles.infoLabel}>版本</Text>
              <Text style={styles.infoValue}>1.0.0</Text>
            </View>
            <View style={styles.infoRow}>
              <Text style={styles.infoLabel}>技术栈</Text>
              <Text style={styles.infoValue}>Expo SDK 51 · React Native</Text>
            </View>
            <View style={styles.infoRow}>
              <Text style={styles.infoLabel}>设计风格</Text>
              <Text style={styles.infoValue}>Light Glassmorphism</Text>
            </View>
          </View>
        </View>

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
  sectionWrap: {
    marginBottom: 22,
  },
  sectionTitle: {
    color: theme.text,
    fontSize: 15,
    fontWeight: '600',
    marginBottom: 12,
    marginLeft: 4,
  },
  card: {
    borderRadius: 18,
    borderWidth: 1,
    borderColor: theme.glassBorder,
    padding: 16,
    backgroundColor: theme.glassCard,
    ...theme.shadow.glass,
  },
  userRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 14,
  },
  userAvatar: {
    width: 48,
    height: 48,
    borderRadius: 14,
    backgroundColor: theme.primary,
    alignItems: 'center',
    justifyContent: 'center',
    ...theme.shadow.glow,
  },
  userInfo: {
    flex: 1,
  },
  username: {
    fontSize: 17,
    fontWeight: '700',
    color: theme.text,
  },
  userSubtitle: {
    fontSize: 12,
    color: theme.textSoft,
    marginTop: 2,
  },
  logoutBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    paddingVertical: 12,
    borderRadius: 12,
    backgroundColor: 'rgba(239, 68, 68, 0.08)',
    borderWidth: 1,
    borderColor: 'rgba(239, 68, 68, 0.15)',
  },
  logoutText: {
    fontSize: 14,
    fontWeight: '600',
    color: theme.danger,
  },
  modeRow: {
    flexDirection: 'row',
    gap: 10,
  },
  modeBtn: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    paddingVertical: 14,
    borderRadius: 12,
    borderWidth: 1,
    borderColor: theme.border,
    backgroundColor: 'rgba(15,23,42,0.02)',
  },
  modeBtnActive: {
    borderColor: theme.primary,
    backgroundColor: theme.primary,
    ...theme.shadow.glow,
  },
  modeBtnText: {
    color: theme.textSoft,
    fontSize: 14,
    fontWeight: '600',
  },
  modeBtnTextActive: {
    color: '#ffffff',
  },
  modeDesc: {
    color: theme.textSoft,
    fontSize: 12,
    marginTop: 12,
    textAlign: 'center',
  },
  resultBox: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    marginTop: 14,
    paddingHorizontal: 12,
    paddingVertical: 10,
    borderRadius: 10,
  },
  resultOk: {
    backgroundColor: 'rgba(16,185,129,0.10)',
  },
  resultFail: {
    backgroundColor: 'rgba(239,68,68,0.10)',
  },
  resultText: {
    fontSize: 13,
    fontWeight: '500',
  },
  btnRow: {
    flexDirection: 'row',
    gap: 10,
    marginTop: 16,
  },
  testBtn: {
    flex: 1,
    paddingVertical: 12,
    borderRadius: 12,
    alignItems: 'center',
    backgroundColor: 'rgba(15,23,42,0.04)',
    borderWidth: 1,
    borderColor: theme.border,
    marginTop: 12,
  },
  testBtnText: {
    color: theme.primary,
    fontSize: 14,
    fontWeight: '600',
  },
  saveBtn: {
    flex: 1,
    paddingVertical: 12,
    borderRadius: 12,
    alignItems: 'center',
    backgroundColor: theme.primary,
    ...theme.shadow.glow,
  },
  saveBtnText: {
    color: '#ffffff',
    fontSize: 14,
    fontWeight: '700',
  },
  btnPressed: {
    transform: [{ scale: 0.97 }],
    opacity: 0.9,
  },
  syncRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  syncIcon: {
    width: 40,
    height: 40,
    borderRadius: 12,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: theme.primarySoft,
  },
  syncText: {
    flex: 1,
  },
  syncTitle: {
    color: theme.text,
    fontSize: 15,
    fontWeight: '600',
  },
  syncDesc: {
    color: theme.textSoft,
    fontSize: 12,
    marginTop: 2,
  },
  syncBtn: {
    paddingHorizontal: 18,
    paddingVertical: 10,
    borderRadius: 12,
    backgroundColor: theme.primary,
    ...theme.shadow.glow,
  },
  syncBtnText: {
    color: '#ffffff',
    fontSize: 13,
    fontWeight: '700',
  },
  aboutRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  aboutLogo: {
    width: 48,
    height: 48,
    borderRadius: 14,
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 14,
    backgroundColor: theme.primary,
    ...theme.shadow.glow,
  },
  aboutText: {
    flex: 1,
  },
  appName: {
    color: theme.text,
    fontSize: 18,
    fontWeight: '700',
  },
  appDesc: {
    color: theme.textSoft,
    fontSize: 12,
    marginTop: 2,
  },
  divider: {
    height: 1,
    backgroundColor: theme.divider,
    marginVertical: 14,
  },
  infoRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingVertical: 6,
  },
  infoLabel: {
    color: theme.textSoft,
    fontSize: 13,
  },
  infoValue: {
    color: theme.text,
    fontSize: 13,
    fontWeight: '500',
  },
});

export default SettingsScreen;
