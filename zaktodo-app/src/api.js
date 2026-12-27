import AsyncStorage from '@react-native-async-storage/async-storage';
import { Platform } from 'react-native';

const STORAGE_KEY = 'zaktodo_api_base';
const TOKEN_KEY = 'zaktodo_token';
const USER_KEY = 'zaktodo_user';
export const LOCAL_STORAGE_KEY = '__local_only__';
const PROD_API_BASE = 'https://todoserver.imnzak.cn/api';
const DEFAULT_API_BASE = Platform.OS === 'web' ? 'http://localhost:3002/api' : PROD_API_BASE;
export const LOCAL_EMULATOR_BASE = 'http://10.0.2.2:3002/api';
export const LOCAL_DEVICE_BASE = 'http://localhost:3002/api';

let cachedBase = null;
let cachedToken = null;
let cachedUser = null;
let initialized = false;
let isLocal = false;

async function ensureInitialized() {
  if (initialized) return;
  try {
    const stored = await AsyncStorage.getItem(STORAGE_KEY);
    if (stored) {
      cachedBase = stored.replace(/\/$/, '');
      isLocal = cachedBase === LOCAL_STORAGE_KEY;
    }
    const token = await AsyncStorage.getItem(TOKEN_KEY);
    if (token) {
      cachedToken = token;
    }
    const userStr = await AsyncStorage.getItem(USER_KEY);
    if (userStr) {
      try {
        cachedUser = JSON.parse(userStr);
      } catch {}
    }
  } catch (err) {
    console.warn('初始化失败：', err);
  }
  initialized = true;
}

export async function getApiBase() {
  await ensureInitialized();
  return cachedBase || DEFAULT_API_BASE;
}

export function getApiBaseSync() {
  return cachedBase || DEFAULT_API_BASE;
}

export async function setApiBase(url) {
  if (!url) {
    await AsyncStorage.removeItem(STORAGE_KEY);
    cachedBase = null;
    isLocal = false;
  } else {
    const normalized = url.replace(/\/$/, '');
    await AsyncStorage.setItem(STORAGE_KEY, normalized);
    cachedBase = normalized;
    isLocal = normalized === LOCAL_STORAGE_KEY;
  }
  initialized = true;
}

export async function resetToProd() {
  await setApiBase(PROD_API_BASE);
}

export function isLocalMode() {
  if (initialized) return isLocal;
  const base = getApiBaseSync();
  return base === LOCAL_STORAGE_KEY;
}

export async function getToken() {
  await ensureInitialized();
  return cachedToken;
}

export function getTokenSync() {
  return cachedToken;
}

export async function getUser() {
  await ensureInitialized();
  return cachedUser;
}

export function getUserSync() {
  return cachedUser;
}

export async function setAuth(token, user) {
  cachedToken = token;
  cachedUser = user;
  await AsyncStorage.setItem(TOKEN_KEY, token);
  if (user) {
    await AsyncStorage.setItem(USER_KEY, JSON.stringify(user));
  }
  initialized = true;
}

export async function clearAuth() {
  cachedToken = null;
  cachedUser = null;
  await AsyncStorage.removeItem(TOKEN_KEY);
  await AsyncStorage.removeItem(USER_KEY);
}

export async function isLoggedIn() {
  const token = await getToken();
  return !!token;
}

async function request(path, options = {}) {
  const base = getApiBaseSync();
  if (base === LOCAL_STORAGE_KEY) {
    throw new Error('当前为本地模式，无法访问云端');
  }
  const url = `${base}${path}`;
  const token = getTokenSync();

  const headers = {
    'Content-Type': 'application/json',
    Accept: 'application/json',
    ...(options.headers || {}),
  };
  if (token && !options.skipAuth) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  let response;
  try {
    response = await fetch(url, {
      ...options,
      headers,
    });
  } catch (err) {
    const msg = (err && err.message) || String(err);
    if (/Network request failed|Failed to fetch|fetch|network/i.test(msg)) {
      throw new Error('无法连接到服务器，请检查网络或 API 地址是否可达');
    }
    throw new Error(`网络请求失败：${msg}`);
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

export async function register(username, password) {
  const data = await request('/auth/register', {
    method: 'POST',
    body: JSON.stringify({ username, password }),
    skipAuth: true,
  });
  await setAuth(data.token, data.user);
  return data;
}

export async function login(username, password) {
  const data = await request('/auth/login', {
    method: 'POST',
    body: JSON.stringify({ username, password }),
    skipAuth: true,
  });
  await setAuth(data.token, data.user);
  return data;
}

export async function getCurrentUser() {
  return request('/auth/me');
}

export async function syncWithServer(localTodos, lastSyncAt) {
  return request('/sync', {
    method: 'POST',
    body: JSON.stringify({ localTodos, lastSyncAt }),
  });
}

export function fetchTodos(opts = {}) {
  const params = [];
  if (opts.completed === true) params.push('completed=true');
  else if (opts.completed === false) params.push('completed=false');
  const qs = params.length ? `?${params.join('&')}` : '';
  return request(`/todos${qs}`);
}

export function fetchTodoById(id) {
  return request(`/todos/${id}`);
}

export function createTodo(todo) {
  return request(`/todos`, {
    method: 'POST',
    body: JSON.stringify(todo),
  });
}

export function updateTodo(id, patch) {
  return request(`/todos/${id}`, {
    method: 'PUT',
    body: JSON.stringify(patch),
  });
}

export function deleteTodo(id) {
  return request(`/todos/${id}`, {
    method: 'DELETE',
  });
}

export function fetchStats() {
  return request(`/stats`);
}

export async function pingApi(url) {
  try {
    const res = await fetch(`${url.replace(/\/$/, '')}/health`, {
      headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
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
  getApiBaseSync,
  setApiBase,
  resetToProd,
  isLocalMode,
  getToken,
  getTokenSync,
  getUser,
  getUserSync,
  setAuth,
  clearAuth,
  isLoggedIn,
  register,
  login,
  getCurrentUser,
  syncWithServer,
  fetchTodos,
  fetchTodoById,
  createTodo,
  updateTodo,
  deleteTodo,
  fetchStats,
  pingApi,
};
