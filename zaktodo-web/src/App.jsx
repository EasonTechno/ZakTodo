import { useCallback, useEffect, useState } from 'react';
import Sidebar from './components/Sidebar.jsx';
import TodosPage from './components/TodosPage.jsx';
import StatsPage from './components/StatsPage.jsx';
import SettingsPage from './components/SettingsPage.jsx';
import {
  getApiBase,
  fetchTodos,
  fetchStats,
  createTodo,
  updateTodo,
  deleteTodo,
  isLocalMode,
} from './api.js';

const LOCAL_TODOS_KEY = 'zaktodo_local_todos';

function loadLocalTodos() {
  try {
    const stored = localStorage.getItem(LOCAL_TODOS_KEY);
    return stored ? JSON.parse(stored) : [];
  } catch {
    return [];
  }
}

function saveLocalTodos(todos) {
  localStorage.setItem(LOCAL_TODOS_KEY, JSON.stringify(todos));
}

export default function App() {
  const [activePage, setActivePage] = useState('todos');
  const [todos, setTodos] = useState(() => loadLocalTodos());
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [syncState, setSyncState] = useState('idle');
  const [apiBase, setApiBaseUrl] = useState(getApiBase());

  useEffect(() => {
    saveLocalTodos(todos);
  }, [todos]);

  const computeStats = useCallback(() => {
    const total = todos.length;
    const completed = todos.filter((t) => t.completed).length;
    const pending = total - completed;
    return {
      total,
      pending,
      completed,
      completionRate: total > 0 ? Math.round((completed / total) * 100) : 0,
    };
  }, [todos]);

  const loadTodos = useCallback(async () => {
    setLoading(true);
    setError(null);
    setSyncState('syncing');
    try {
      if (isLocalMode()) {
        const local = loadLocalTodos();
        setTodos(local);
        setSyncState('synced');
        setStats(computeStats());
      } else {
        const data = await fetchTodos();
        const remoteTodos = Array.isArray(data) ? data : [];
        setTodos(remoteTodos);
        setSyncState('synced');
      }
    } catch (err) {
      setError(err.message || '加载失败');
      setSyncState('error');
    } finally {
      setLoading(false);
    }
  }, [computeStats]);

  const loadStats = useCallback(async () => {
    try {
      if (isLocalMode()) {
        setStats(computeStats());
      } else {
        const data = await fetchStats();
        setStats(data);
      }
    } catch {
      if (isLocalMode()) {
        setStats(computeStats());
      }
    }
  }, [computeStats]);

  const refreshAll = useCallback(async () => {
    await Promise.all([loadTodos(), loadStats()]);
  }, [loadTodos, loadStats]);

  useEffect(() => {
    refreshAll();
  }, [refreshAll, apiBase]);

  const handleAdd = async (todo) => {
    setSyncState('syncing');
    try {
      if (isLocalMode()) {
        const newTodo = {
          ...todo,
          id: Date.now(),
          completed: false,
          subtasks: [],
          createdAt: new Date().toISOString(),
          updatedAt: new Date().toISOString(),
        };
        setTodos((prev) => [newTodo, ...prev]);
        setSyncState('synced');
        setStats(computeStats());
      } else {
        const created = await createTodo(todo);
        setTodos((prev) => [created, ...prev]);
        setSyncState('synced');
        loadStats();
      }
    } catch (err) {
      setError(err.message || '添加失败');
      setSyncState('error');
    }
  };

  const handleToggle = async (todo) => {
    const next = !todo.completed;
    setTodos((prev) =>
      prev.map((t) => (t.id === todo.id ? { ...t, completed: next ? 1 : 0 } : t))
    );
    try {
      if (!isLocalMode()) {
        await updateTodo(todo.id, { completed: next });
      }
      if (isLocalMode()) {
        setStats(computeStats());
      } else {
        loadStats();
      }
    } catch (err) {
      setTodos((prev) =>
        prev.map((t) => (t.id === todo.id ? { ...t, completed: todo.completed } : t))
      );
      setError(err.message || '更新失败');
    }
  };

  const handleDelete = async (todo) => {
    const prevTodos = todos;
    setTodos((prev) => prev.filter((t) => t.id !== todo.id));
    try {
      if (!isLocalMode()) {
        await deleteTodo(todo.id);
      }
      if (isLocalMode()) {
        setStats(computeStats());
      } else {
        loadStats();
      }
    } catch (err) {
      setTodos(prevTodos);
      setError(err.message || '删除失败');
    }
  };

  const handleApiBaseChange = (newBase) => {
    setApiBaseUrl(newBase);
    setActivePage('todos');
  };

  // 渲染主内容
  const renderMain = () => {
    switch (activePage) {
      case 'stats':
        return (
          <StatsPage stats={stats} todos={todos} loading={loading} />
        );
      case 'settings':
        return <SettingsPage onApiBaseChange={handleApiBaseChange} />;
      case 'todos':
      default:
        return (
          <TodosPage
            todos={todos}
            loading={loading}
            error={error}
            onAdd={handleAdd}
            onToggle={handleToggle}
            onDelete={handleDelete}
            onRetry={refreshAll}
          />
        );
    }
  };

  return (
    <div className="min-h-screen flex">
      {/* 浅色模糊粒子云背景层 */}
      <div className="particle-cloud" aria-hidden="true">
        <div className="particle particle-1"></div>
        <div className="particle particle-2"></div>
        <div className="particle particle-3"></div>
        <div className="particle particle-4"></div>
      </div>

      {/* 左侧固定侧边栏（sticky 自带定位，天然在粒子云之上） */}
      <Sidebar
        activePage={activePage}
        onChangePage={setActivePage}
        stats={stats}
        syncState={syncState}
        apiBase={apiBase}
      />

      {/* 右侧主内容区：relative + z-10 确保在粒子云之上 */}
      <main className="relative z-10 flex-1 min-w-0 p-6 lg:p-8 overflow-auto">
        <div key={activePage} className="max-w-6xl mx-auto animate-fade-in">
          {renderMain()}
        </div>
      </main>
    </div>
  );
}
