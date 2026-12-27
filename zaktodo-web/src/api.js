// API 服务层：封装所有与后端的交互
// 默认使用 http://localhost:3002/api，支持 localStorage 自定义

const STORAGE_KEY = 'zaktodo_api_base';
const DEFAULT_API_BASE = 'http://localhost:3002/api';
export const LOCAL_STORAGE_KEY = '__local_only__';

/**
 * 获取当前 API 基础地址
 * 优先级：localStorage > 环境变量 > 默认值
 */
export function getApiBase() {
  if (typeof window !== 'undefined') {
    const stored = window.localStorage.getItem(STORAGE_KEY);
    if (stored) return stored.replace(/\/$/, '');
  }
  const envBase = import.meta.env.VITE_API_BASE;
  if (envBase) return envBase.replace(/\/$/, '');
  return DEFAULT_API_BASE;
}

/**
 * 设置 API 基础地址（持久化到 localStorage）
 */
export function setApiBase(url) {
  if (typeof window === 'undefined') return;
  if (!url) {
    window.localStorage.removeItem(STORAGE_KEY);
  } else {
    window.localStorage.setItem(STORAGE_KEY, url.replace(/\/$/, ''));
  }
}

export function isLocalMode() {
  return getApiBase() === LOCAL_STORAGE_KEY;
}

/**
 * 统一请求封装：处理 JSON 解析与错误
 */
async function request(path, options = {}) {
  const base = getApiBase();
  if (base === LOCAL_STORAGE_KEY) {
    throw new Error('当前为本地模式，无法访问云端');
  }
  const url = `${base}${path}`;
  let response;
  try {
    response = await fetch(url, {
      headers: {
        'Content-Type': 'application/json',
        ...(options.headers || {}),
      },
      ...options,
    });
  } catch (err) {
    // 网络错误（如后端未启动、跨域被拦截等）
    throw new Error(`网络请求失败：${err.message || err}`);
  }

  let data = null;
  const text = await response.text();
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = text;
    }
  }

  if (!response.ok) {
    const message =
      (data && (data.error || data.message)) ||
      `请求失败 (${response.status})`;
    throw new Error(message);
  }
  return data;
}

/**
 * 获取所有任务
 * @param {Object} opts - 可选筛选 { completed: boolean }
 */
export function fetchTodos(opts = {}) {
  const params = new URLSearchParams();
  if (opts.completed === true) params.set('completed', 'true');
  else if (opts.completed === false) params.set('completed', 'false');
  const qs = params.toString();
  return request(`/todos${qs ? `?${qs}` : ''}`);
}

/**
 * 获取单个任务
 */
export function fetchTodoById(id) {
  return request(`/todos/${id}`);
}

/**
 * 新增任务
 * @param {Object} todo - { title, category, date }
 */
export function createTodo(todo) {
  return request(`/todos`, {
    method: 'POST',
    body: JSON.stringify(todo),
  });
}

/**
 * 更新任务
 * @param {number|string} id
 * @param {Object} patch - { title?, category?, date?, completed? }
 */
export function updateTodo(id, patch) {
  return request(`/todos/${id}`, {
    method: 'PUT',
    body: JSON.stringify(patch),
  });
}

/**
 * 删除任务
 */
export function deleteTodo(id) {
  return request(`/todos/${id}`, {
    method: 'DELETE',
  });
}

/**
 * 获取统计数据
 */
export function fetchStats() {
  return request(`/stats`);
}

/**
 * 健康检查：测试 API 地址是否可达
 */
export async function pingApi(url) {
  try {
    const res = await fetch(`${url.replace(/\/$/, '')}/stats`, {
      headers: { 'Content-Type': 'application/json' },
    });
    if (!res.ok) return { ok: false, message: `HTTP ${res.status}` };
    await res.json();
    return { ok: true, message: '连接成功' };
  } catch (err) {
    return { ok: false, message: err.message || '连接失败' };
  }
}

export default {
  getApiBase,
  setApiBase,
  fetchTodos,
  fetchTodoById,
  createTodo,
  updateTodo,
  deleteTodo,
  fetchStats,
  pingApi,
};
