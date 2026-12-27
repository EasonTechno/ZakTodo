import React, { useState, useEffect, useCallback, useRef } from 'react';
import { StyleSheet, View, Alert } from 'react-native';
import { StatusBar } from 'expo-status-bar';
import { LinearGradient } from 'expo-linear-gradient';

import {
  fetchTodos as fetchRemoteTodos,
  fetchStats as fetchRemoteStats,
  createTodo as createRemoteTodo,
  updateTodo as updateRemoteTodo,
  deleteTodo as deleteRemoteTodo,
  syncWithServer,
  isLocalMode,
  isLoggedIn,
  clearAuth,
  getTokenSync,
} from './src/api';
import {
  getLocalTodos,
  insertLocalTodo,
  updateLocalTodo,
  deleteLocalTodo,
  getLocalStats,
} from './src/localdb';

import HomeScreen from './src/components/HomeScreen';
import StatsScreen from './src/components/StatsScreen';
import SettingsScreen from './src/components/SettingsScreen';
import CreateTodoScreen from './src/components/CreateTodoScreen';
import TodoDetailScreen from './src/components/TodoDetailScreen';
import LoginScreen from './src/components/LoginScreen';
import TabBar from './src/components/TabBar';
import { theme } from './src/theme';

function GradientBackground() {
  return (
    <View style={styles.bgContainer}>
      <LinearGradient
        colors={['#eef2ff', '#f8fafc', '#faf5ff', '#f0f9ff']}
        style={styles.bgGradient}
        start={{ x: 0, y: 0 }}
        end={{ x: 1, y: 1 }}
      />
      <LinearGradient
        colors={['rgba(99, 102, 241, 0.08)', 'rgba(99, 102, 241, 0)', 'rgba(99, 102, 241, 0)']}
        style={styles.bgGlow1}
        start={{ x: 0, y: 0 }}
        end={{ x: 1, y: 1 }}
      />
      <LinearGradient
        colors={['rgba(99, 102, 241, 0)', 'rgba(168, 85, 247, 0.06)', 'rgba(168, 85, 247, 0)']}
        style={styles.bgGlow2}
        start={{ x: 1, y: 0 }}
        end={{ x: 0, y: 1 }}
      />
      <LinearGradient
        colors={['rgba(99, 102, 241, 0)', 'rgba(99, 102, 241, 0)', 'rgba(59, 130, 246, 0.08)']}
        style={styles.bgGlow3}
        start={{ x: 0.5, y: 0 }}
        end={{ x: 0.5, y: 1 }}
      />
    </View>
  );
}

export default function App() {
  const [activeTab, setActiveTab] = useState('home');
  const [todos, setTodos] = useState([]);
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [syncStatus, setSyncStatus] = useState('idle');
  const [apiVersion, setApiVersion] = useState(0);
  const [selectedTodo, setSelectedTodo] = useState(null);
  const [showLogin, setShowLogin] = useState(false);
  const [storageMode, setStorageMode] = useState('local');
  const isMountedRef = useRef(true);

  useEffect(() => {
    isMountedRef.current = true;
    return () => { isMountedRef.current = false; };
  }, []);

  useEffect(() => {
    const initMode = async () => {
      const local = isLocalMode();
      const logged = await isLoggedIn();
      if (!local && logged) {
        setStorageMode('cloud');
      } else {
        setStorageMode('local');
      }
      setShowLogin(!local && !logged);
    };
    initMode();
  }, [apiVersion]);

  const loadLocalTodos = useCallback(async () => {
    try {
      const data = await getLocalTodos();
      if (isMountedRef.current) {
        setTodos(data);
      }
      return data;
    } catch (err) {
      console.warn('加载本地任务失败：', err.message);
      return [];
    }
  }, []);

  const loadLocalStats = useCallback(async () => {
    try {
      const data = await getLocalStats();
      if (isMountedRef.current) {
        setStats(data);
      }
      return data;
    } catch (err) {
      console.warn('加载本地统计失败：', err.message);
      return null;
    }
  }, []);

  const loadRemote = useCallback(async () => {
    if (isLocalMode() || !getTokenSync()) {
      return null;
    }
    try {
      const [remoteTodos, remoteStats] = await Promise.all([
        fetchRemoteTodos(),
        fetchRemoteStats(),
      ]);
      if (isMountedRef.current) {
        if (Array.isArray(remoteTodos)) {
          setTodos(remoteTodos);
        }
        if (remoteStats) {
          setStats(remoteStats);
        }
      }
      return { todos: remoteTodos, stats: remoteStats };
    } catch (err) {
      console.warn('加载远程数据失败：', err.message);
      throw err;
    }
  }, []);

  const loadTodos = useCallback(async () => {
    if (isLocalMode()) {
      await loadLocalTodos();
      await loadLocalStats();
      return;
    }
    try {
      await loadRemote();
    } catch (err) {
      console.warn('远程加载失败，回退本地：', err.message);
      await loadLocalTodos();
      await loadLocalStats();
    }
  }, [loadRemote, loadLocalTodos, loadLocalStats]);

  const refreshAll = useCallback(async (showLoading = false) => {
    if (showLoading) setLoading(true);
    setRefreshing(true);
    await loadTodos();
    if (isMountedRef.current) {
      setRefreshing(false);
      setLoading(false);
    }
  }, [loadTodos]);

  useEffect(() => {
    if (!showLogin) {
      refreshAll(true);
    }
  }, [apiVersion, showLogin]);

  const handleToggle = useCallback(async (todo) => {
    const nextCompleted = !todo.completed;
    setTodos((prev) => prev.map((t) => (t.id === todo.id ? { ...t, completed: nextCompleted } : t)));

    if (isLocalMode()) {
      await updateLocalTodo(todo.id, { completed: nextCompleted });
      await loadLocalStats();
      return;
    }

    try {
      if (!String(todo.id).startsWith('local_')) {
        await updateRemoteTodo(todo.id, { completed: nextCompleted });
      } else {
        const local = await insertLocalTodo({
          id: todo.id,
          title: todo.title,
          category: todo.category,
          date: todo.date,
          completed: nextCompleted,
          subtasks: todo.subtasks || [],
          sync_status: 'pending',
        });
      }
      try {
        const stats = await fetchRemoteStats();
        if (stats && isMountedRef.current) setStats(stats);
      } catch {}
    } catch (err) {
      console.warn('更新远程失败：', err.message);
      setTodos((prev) => prev.map((t) => (t.id === todo.id ? { ...t, completed: todo.completed } : t)));
    }
  }, []);

  const handleDelete = useCallback(async (todo) => {
    setTodos((prev) => prev.filter((t) => t.id !== todo.id));

    if (isLocalMode()) {
      await deleteLocalTodo(todo.id);
      await loadLocalStats();
      return;
    }

    try {
      if (!String(todo.id).startsWith('local_')) {
        await deleteRemoteTodo(todo.id);
      }
      try {
        const stats = await fetchRemoteStats();
        if (stats && isMountedRef.current) setStats(stats);
      } catch {}
    } catch (err) {
      console.warn('删除远程失败：', err.message);
      setTodos((prev) => [todo, ...prev]);
    }
  }, []);

  const handleAdd = useCallback(async (todoData) => {
    try {
      if (isLocalMode()) {
        const local = await insertLocalTodo({
          title: todoData.title,
          category: todoData.category,
          date: todoData.date,
          completed: false,
          subtasks: todoData.subtasks || [],
        });
        setTodos((prev) => [local, ...prev]);
        await loadLocalStats();
        setActiveTab('home');
        return true;
      }

      const remote = await createRemoteTodo({
        title: todoData.title,
        category: todoData.category,
        date: todoData.date,
        subtasks: todoData.subtasks || [],
      });
      setTodos((prev) => [remote, ...prev]);
      try {
        const stats = await fetchRemoteStats();
        if (stats) setStats(stats);
      } catch {}
      setActiveTab('home');
      return true;
    } catch (err) {
      Alert.alert('添加失败', err.message);
      throw err;
    }
  }, []);

  const handleSync = useCallback(async () => {
    if (isLocalMode()) {
      Alert.alert('提示', '本地模式下无需同步');
      return;
    }
    if (!getTokenSync()) {
      setShowLogin(true);
      return;
    }
    setSyncStatus('syncing');
    try {
      const localTodos = await getLocalTodos();
      const result = await syncWithServer(localTodos);
      if (result && result.todos) {
        setTodos(result.todos);
      }
      try {
        const stats = await fetchRemoteStats();
        if (stats) setStats(stats);
      } catch {}
      Alert.alert('同步完成', `成功同步 ${result?.todos?.length || 0} 条任务`);
    } catch (err) {
      Alert.alert('同步失败', err.message);
    } finally {
      setSyncStatus('idle');
    }
  }, []);

  const handleTodoUpdate = useCallback(async (updatedTodo) => {
    setTodos((prev) => prev.map((t) => (t.id === updatedTodo.id ? updatedTodo : t)));

    if (isLocalMode()) {
      await updateLocalTodo(updatedTodo.id, {
        title: updatedTodo.title,
        category: updatedTodo.category,
        date: updatedTodo.date,
        completed: updatedTodo.completed,
        subtasks: updatedTodo.subtasks,
      });
      await loadLocalStats();
      return;
    }

    try {
      if (!String(updatedTodo.id).startsWith('local_')) {
        await updateRemoteTodo(updatedTodo.id, {
          title: updatedTodo.title,
          category: updatedTodo.category,
          date: updatedTodo.date,
          completed: updatedTodo.completed,
          subtasks: updatedTodo.subtasks,
        });
      }
      try {
        const stats = await fetchRemoteStats();
        if (stats) setStats(stats);
      } catch {}
    } catch (err) {
      console.warn('更新远程失败：', err.message);
    }
  }, [loadLocalStats]);

  const handleApiBaseChange = useCallback(() => {
    setApiVersion((v) => v + 1);
  }, []);

  const handleTodoPress = useCallback((todo) => {
    setSelectedTodo(todo);
  }, []);

  const handleLoginSuccess = useCallback(() => {
    setShowLogin(false);
    setStorageMode('cloud');
    setApiVersion((v) => v + 1);
  }, []);

  const handleSwitchToLocal = useCallback(() => {
    setShowLogin(false);
    setStorageMode('local');
  }, []);

  const handleLogout = useCallback(async () => {
    Alert.alert('退出登录', '确定要退出登录吗？', [
      { text: '取消', style: 'cancel' },
      {
        text: '退出',
        style: 'destructive',
        onPress: async () => {
          await clearAuth();
          setShowLogin(true);
          setStorageMode('local');
        },
      },
    ]);
  }, []);

  const renderScreen = () => {
    if (showLogin && storageMode === 'cloud') {
      return (
        <LoginScreen
          onLoginSuccess={handleLoginSuccess}
          onSwitchToLocal={handleSwitchToLocal}
        />
      );
    }

    if (selectedTodo) {
      return (
        <TodoDetailScreen
          todo={selectedTodo}
          onBack={() => setSelectedTodo(null)}
          onUpdate={handleTodoUpdate}
          onDelete={handleDelete}
        />
      );
    }
    if (activeTab === 'create') {
      return <CreateTodoScreen onSubmit={handleAdd} onCancel={() => setActiveTab('home')} />;
    }
    if (activeTab === 'home') {
      return (
        <HomeScreen
          todos={todos}
          loading={loading}
          refreshing={refreshing}
          onRefresh={() => refreshAll(false)}
          onToggle={handleToggle}
          onDelete={handleDelete}
          onAddPress={() => setActiveTab('create')}
          onTodoPress={handleTodoPress}
        />
      );
    }
    if (activeTab === 'stats') {
      return (
        <StatsScreen
          stats={stats}
          todos={todos}
          loading={loading}
          refreshing={refreshing}
          onRefresh={() => refreshAll(false)}
        />
      );
    }
    return (
      <SettingsScreen
        onApiBaseChange={handleApiBaseChange}
        onSync={handleSync}
        syncStatus={syncStatus}
        onLogout={handleLogout}
        storageMode={storageMode}
        onModeChange={(mode) => {
          if (mode === 'cloud' && !getTokenSync()) {
            setShowLogin(true);
          }
          setStorageMode(mode);
        }}
      />
    );
  };

  const isCreateScreen = activeTab === 'create';
  const isDetailScreen = !!selectedTodo;
  const isLoginScreen = showLogin && storageMode === 'cloud';

  return (
    <View style={styles.container}>
      <StatusBar style="dark" translucent />
      <GradientBackground />
      <View style={styles.content}>
        {renderScreen()}
        {!isCreateScreen && !isDetailScreen && !isLoginScreen && (
          <TabBar activeTab={activeTab} onChange={setActiveTab} />
        )}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  bgContainer: {
    position: 'absolute',
    left: 0, right: 0, top: 0, bottom: 0,
  },
  bgGradient: {
    position: 'absolute',
    left: 0, right: 0, top: 0, bottom: 0,
  },
  bgGlow1: {
    position: 'absolute',
    left: 0, right: 0, top: 0, bottom: 0,
  },
  bgGlow2: {
    position: 'absolute',
    left: 0, right: 0, top: 0, bottom: 0,
  },
  bgGlow3: {
    position: 'absolute',
    left: 0, right: 0, top: 0, bottom: 0,
  },
  content: { flex: 1 },
});
