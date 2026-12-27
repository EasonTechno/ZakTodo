// localdb.js - 本地 SQLite 数据库层
// 实现离线存储 + 与远程服务器同步
// 原生平台使用 expo-sqlite，Web 平台使用内存回退
import { Platform } from 'react-native';

const DB_NAME = 'zaktodo.db';

// Web 平台内存存储
let memoryTodos = [];
let memoryIdCounter = 1;

const isWeb = Platform.OS === 'web';

function parseSubtasks(subtasks) {
  if (!subtasks) return [];
  try {
    return Array.isArray(subtasks) ? subtasks : JSON.parse(subtasks);
  } catch {
    return [];
  }
}

function stringifySubtasks(subtasks) {
  if (!subtasks || !Array.isArray(subtasks)) return '[]';
  return JSON.stringify(subtasks);
}

// ============ 原生平台 SQLite 实现 ============
let db = null;

async function migrateDb(database) {
  // 获取当前 todos 表的列信息
  const columns = await database.getAllAsync("PRAGMA table_info(todos)");
  const columnNames = columns.map((c) => c.name);

  // 新增 subtasks 列（兼容旧版本数据库）
  if (!columnNames.includes('subtasks')) {
    await database.execAsync('ALTER TABLE todos ADD COLUMN subtasks TEXT DEFAULT \'[]\'');
  }
}

async function getDb() {
  if (db) return db;
  const SQLite = await import('expo-sqlite');
  db = await SQLite.openDatabaseAsync(DB_NAME);
  await db.execAsync(`
    CREATE TABLE IF NOT EXISTS todos (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      remote_id INTEGER UNIQUE,
      title TEXT NOT NULL,
      category TEXT DEFAULT '工作',
      date TEXT,
      completed INTEGER DEFAULT 0,
      subtasks TEXT DEFAULT '[]',
      created_at TEXT DEFAULT CURRENT_TIMESTAMP,
      updated_at TEXT DEFAULT CURRENT_TIMESTAMP,
      sync_status TEXT DEFAULT 'pending'
    );
  `);
  await migrateDb(db);
  return db;
}

// ============ 统一接口 ============

export async function getLocalTodos() {
  if (isWeb) {
    return [...memoryTodos].sort((a, b) => {
      if (a.completed !== b.completed) return a.completed ? 1 : -1;
      return (b.updated_at || '').localeCompare(a.updated_at || '');
    });
  }
  const database = await getDb();
  const result = await database.getAllAsync(
    'SELECT * FROM todos ORDER BY completed ASC, updated_at DESC'
  );
  return result.map((t) => ({
    ...t,
    completed: !!t.completed,
    subtasks: parseSubtasks(t.subtasks),
  }));
}

export async function getLocalTodoById(id) {
  if (isWeb) {
    return memoryTodos.find((t) => t.id === id) || null;
  }
  const database = await getDb();
  const result = await database.getFirstAsync('SELECT * FROM todos WHERE id = ?', [id]);
  if (!result) return null;
  return { ...result, completed: !!result.completed, subtasks: parseSubtasks(result.subtasks) };
}

export async function getLocalTodoByRemoteId(remoteId) {
  if (isWeb) {
    return memoryTodos.find((t) => t.remote_id === remoteId) || null;
  }
  const database = await getDb();
  const result = await database.getFirstAsync('SELECT * FROM todos WHERE remote_id = ?', [
    remoteId,
  ]);
  if (!result) return null;
  return { ...result, completed: !!result.completed, subtasks: parseSubtasks(result.subtasks) };
}

export async function insertLocalTodo(todo) {
  const now = new Date().toISOString();
  if (isWeb) {
    const newTodo = {
      id: memoryIdCounter++,
      remote_id: null,
      title: todo.title,
      category: todo.category || '工作',
      date: todo.date || '',
      completed: !!todo.completed,
      subtasks: todo.subtasks || [],
      created_at: now,
      updated_at: now,
      sync_status: 'pending',
    };
    memoryTodos.push(newTodo);
    return { ...newTodo };
  }
  const database = await getDb();
  const result = await database.runAsync(
    'INSERT INTO todos (title, category, date, completed, subtasks, created_at, updated_at, sync_status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)',
    [todo.title, todo.category || '工作', todo.date || '', todo.completed ? 1 : 0, stringifySubtasks(todo.subtasks), now, now, 'pending']
  );
  return { id: result.lastInsertRowId, ...todo, completed: !!todo.completed, subtasks: todo.subtasks || [] };
}

export async function updateLocalTodo(id, patch) {
  const now = new Date().toISOString();
  if (isWeb) {
    const idx = memoryTodos.findIndex((t) => t.id === id);
    if (idx >= 0) {
      memoryTodos[idx] = { ...memoryTodos[idx], ...patch, updated_at: now };
    }
    return;
  }
  const database = await getDb();
  const setParts = [];
  const params = [];

  if (patch.title !== undefined) {
    setParts.push('title = ?');
    params.push(patch.title);
  }
  if (patch.category !== undefined) {
    setParts.push('category = ?');
    params.push(patch.category);
  }
  if (patch.date !== undefined) {
    setParts.push('date = ?');
    params.push(patch.date);
  }
  if (patch.completed !== undefined) {
    setParts.push('completed = ?');
    params.push(patch.completed ? 1 : 0);
  }
  if (patch.subtasks !== undefined) {
    setParts.push('subtasks = ?');
    params.push(stringifySubtasks(patch.subtasks));
  }
  if (patch.remote_id !== undefined) {
    setParts.push('remote_id = ?');
    params.push(patch.remote_id);
  }
  if (patch.sync_status !== undefined) {
    setParts.push('sync_status = ?');
    params.push(patch.sync_status);
  }

  setParts.push('updated_at = ?');
  params.push(now);
  params.push(id);

  await database.runAsync(`UPDATE todos SET ${setParts.join(', ')} WHERE id = ?`, params);
}

export async function deleteLocalTodo(id) {
  if (isWeb) {
    memoryTodos = memoryTodos.filter((t) => t.id !== id);
    return;
  }
  const database = await getDb();
  await database.runAsync('DELETE FROM todos WHERE id = ?', [id]);
}

export async function markAsSynced(id, remoteId) {
  if (isWeb) {
    const idx = memoryTodos.findIndex((t) => t.id === id);
    if (idx >= 0) {
      memoryTodos[idx].remote_id = remoteId;
      memoryTodos[idx].sync_status = 'synced';
    }
    return;
  }
  const database = await getDb();
  const now = new Date().toISOString();
  await database.runAsync(
    'UPDATE todos SET remote_id = ?, sync_status = ?, updated_at = ? WHERE id = ?',
    [remoteId, 'synced', now, id]
  );
}

export async function getPendingTodos() {
  if (isWeb) {
    return memoryTodos.filter((t) => t.sync_status === 'pending');
  }
  const database = await getDb();
  const result = await database.getAllAsync("SELECT * FROM todos WHERE sync_status = 'pending'");
  return result.map((t) => ({ ...t, completed: !!t.completed }));
}

export async function clearAllLocal() {
  if (isWeb) {
    memoryTodos = [];
    return;
  }
  const database = await getDb();
  await database.runAsync('DELETE FROM todos');
}

export async function getLocalStats() {
  if (isWeb) {
    const total = memoryTodos.length;
    const completed = memoryTodos.filter((t) => t.completed).length;
    const pending = total - completed;
    return {
      total,
      pending,
      completed,
      completionRate: total > 0 ? Math.round((completed / total) * 100) : 0,
    };
  }
  const database = await getDb();
  const total = await database.getFirstAsync('SELECT COUNT(*) as count FROM todos');
  const completed = await database.getFirstAsync('SELECT COUNT(*) as count FROM todos WHERE completed = 1');
  const pending = total.count - completed.count;
  return {
    total: total.count,
    pending,
    completed: completed.count,
    completionRate: total.count > 0 ? Math.round((completed.count / total.count) * 100) : 0,
  };
}

export async function syncFromRemote(remoteTodos) {
  let changes = 0;

  for (const remote of remoteTodos) {
    const local = await getLocalTodoByRemoteId(remote.id);
    if (local) {
      if (
        local.title !== remote.title ||
        local.category !== remote.category ||
        local.date !== remote.date ||
        local.completed !== remote.completed
      ) {
        await updateLocalTodo(local.id, {
          title: remote.title,
          category: remote.category,
          date: remote.date,
          completed: remote.completed,
          sync_status: 'synced',
        });
        changes++;
      }
    } else {
      const inserted = await insertLocalTodo({
        title: remote.title,
        category: remote.category,
        date: remote.date,
        completed: remote.completed,
      });
      await markAsSynced(inserted.id, remote.id);
      changes++;
    }
  }

  return changes;
}

export async function syncToRemote(createFn, updateFn, deleteFn) {
  const pending = await getPendingTodos();
  let synced = 0;
  let failed = 0;

  for (const todo of pending) {
    try {
      if (!todo.remote_id) {
        const remote = await createFn({
          title: todo.title,
          category: todo.category,
          date: todo.date,
          completed: todo.completed,
        });
        await markAsSynced(todo.id, remote.id);
      } else {
        await updateFn(todo.remote_id, {
          title: todo.title,
          category: todo.category,
          date: todo.date,
          completed: todo.completed,
        });
        await updateLocalTodo(todo.id, { sync_status: 'synced' });
      }
      synced++;
    } catch (err) {
      console.warn('同步失败:', err.message);
      failed++;
    }
  }

  return { synced, failed };
}

export default {
  getLocalTodos,
  getLocalTodoById,
  getLocalTodoByRemoteId,
  insertLocalTodo,
  updateLocalTodo,
  deleteLocalTodo,
  markAsSynced,
  getPendingTodos,
  clearAllLocal,
  getLocalStats,
  syncFromRemote,
  syncToRemote,
};
