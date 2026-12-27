// ZakTodo 服务端数据库（SQLite + better-sqlite3）
// 复用原 zaktodo-server：users 账号表、旧 todos 数据（启动时迁移到 tasks）、/api/auth 与 /api/todos 接口。
import Database from 'better-sqlite3';
import { fileURLToPath } from 'url';
import { dirname, join } from 'path';
import bcrypt from 'bcryptjs';

const __filename = fileURLToPath(import.meta.url);
const __dirname = dirname(__filename);

const DB_PATH = process.env.ZAKTODO_DB || join(__dirname, '..', 'data.db');

const db = new Database(DB_PATH);

db.pragma('journal_mode = WAL');
db.pragma('foreign_keys = ON');

function initDatabase() {
  db.exec(`
    CREATE TABLE IF NOT EXISTS users (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      username TEXT UNIQUE NOT NULL,
      password TEXT NOT NULL,
      created_at TEXT DEFAULT CURRENT_TIMESTAMP
    );
  `);

  // 旧版客户端使用的 todos 表（仅保留用于迁移；新数据都写入 tasks）
  db.exec(`
    CREATE TABLE IF NOT EXISTS todos (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      user_id INTEGER NOT NULL,
      title TEXT NOT NULL,
      category TEXT NOT NULL,
      date TEXT NOT NULL,
      completed INTEGER DEFAULT 0,
      subtasks TEXT DEFAULT '[]',
      created_at TEXT DEFAULT CURRENT_TIMESTAMP,
      updated_at TEXT DEFAULT CURRENT_TIMESTAMP,
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );
  `);

  db.exec(`
    CREATE TABLE IF NOT EXISTS projects (
      id TEXT PRIMARY KEY,
      user_id INTEGER NOT NULL,
      name TEXT NOT NULL,
      color_argb INTEGER NOT NULL DEFAULT 4283430629,
      icon TEXT NOT NULL DEFAULT 'folder',
      sort_order REAL NOT NULL DEFAULT 0,
      archived INTEGER NOT NULL DEFAULT 0,
      deleted_at INTEGER,
      created_at INTEGER NOT NULL,
      updated_at INTEGER NOT NULL,
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );
  `);

  db.exec(`
    CREATE TABLE IF NOT EXISTS tags (
      id TEXT PRIMARY KEY,
      user_id INTEGER NOT NULL,
      name TEXT NOT NULL,
      color_argb INTEGER NOT NULL DEFAULT 4280330249,
      deleted_at INTEGER,
      created_at INTEGER NOT NULL,
      updated_at INTEGER NOT NULL,
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );
  `);

  db.exec(`
    CREATE TABLE IF NOT EXISTS tasks (
      id TEXT PRIMARY KEY,
      user_id INTEGER NOT NULL,
      project_id TEXT,
      title TEXT NOT NULL DEFAULT '',
      notes TEXT NOT NULL DEFAULT '',
      completed INTEGER NOT NULL DEFAULT 0,
      completed_at INTEGER,
      priority TEXT NOT NULL DEFAULT 'NONE',
      due_at INTEGER,
      due_has_time INTEGER NOT NULL DEFAULT 0,
      remind_at INTEGER,
      recurrence TEXT NOT NULL DEFAULT 'NONE',
      recurrence_interval INTEGER NOT NULL DEFAULT 1,
      recurrence_unit TEXT NOT NULL DEFAULT 'DAY',
      recurrence_weekdays TEXT NOT NULL DEFAULT '[]',
      tags TEXT NOT NULL DEFAULT '[]',
      subtasks TEXT NOT NULL DEFAULT '[]',
      sort_order REAL NOT NULL DEFAULT 0,
      archived INTEGER NOT NULL DEFAULT 0,
      deleted_at INTEGER,
      created_at INTEGER NOT NULL,
      updated_at INTEGER NOT NULL,
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );
  `);

  db.exec(`
    CREATE INDEX IF NOT EXISTS idx_tasks_user ON tasks(user_id);
    CREATE INDEX IF NOT EXISTS idx_tasks_updated ON tasks(updated_at);
    CREATE INDEX IF NOT EXISTS idx_projects_user ON projects(user_id);
    CREATE INDEX IF NOT EXISTS idx_tags_user ON tags(user_id);
  `);

  migrateLegacyTodos();
}

function safeJson(text, fallback) {
  if (Array.isArray(text)) return text;
  try {
    const v = JSON.parse(text);
    return v ?? fallback;
  } catch {
    return fallback;
  }
}

function parseLegacySubtasks(subtasks) {
  const list = safeJson(subtasks, []);
  if (!Array.isArray(list)) return [];
  return list.map((s, i) => ({
    id: String(s?.id ?? `sub-${i}-${Math.random().toString(36).slice(2, 10)}`),
    title: String(s?.title ?? s?.text ?? s ?? ''),
    done: Boolean(s?.done ?? s?.completed ?? false),
  }));
}

function projectIdForCategory(userId, category) {
  const name = String(category || '默认');
  const existing = db.prepare('SELECT id FROM projects WHERE user_id = ? AND name = ? AND deleted_at IS NULL').get(userId, name);
  if (existing) return existing.id;
  const safe = Buffer.from(name).toString('hex').slice(0, 24);
  const id = `legacy-project-${userId}-${safe}`;
  const now = Date.now();
  db.prepare(
    `INSERT OR IGNORE INTO projects (id, user_id, name, color_argb, icon, sort_order, archived, created_at, updated_at)
     VALUES (?, ?, ?, ?, ?, ?, 0, ?, ?)`
  ).run(id, userId, name, 0xff4f46e5, 'folder', now, now, now);
  return id;
}

/** 把旧 todos 表里的数据迁移到 tasks（只迁移一次：id 以 legacy- 开头）。 */
function migrateLegacyTodos() {
  try {
    const hasOld = db.prepare("SELECT name FROM sqlite_master WHERE type='table' AND name='todos'").get();
    if (!hasOld) return;
    const rows = db.prepare('SELECT * FROM todos').all();
    if (!rows.length) return;
    const insert = db.prepare(
      `INSERT OR IGNORE INTO tasks
       (id, user_id, project_id, title, notes, completed, completed_at, priority, due_at, due_has_time,
        remind_at, recurrence, recurrence_interval, recurrence_unit, recurrence_weekdays, tags, subtasks,
        sort_order, archived, deleted_at, created_at, updated_at)
       VALUES (?, ?, ?, ?, '', ?, ?, 'NONE', ?, 0, NULL, 'NONE', 1, 'DAY', '[]', '[]', ?, ?, 0, NULL, ?, ?)`
    );
    const createdMs = (s) => {
      const t = Date.parse(s);
      return Number.isFinite(t) ? t : Date.now();
    };
    for (const row of rows) {
      const projectId = projectIdForCategory(row.user_id, row.category);
      const dueAt = Date.parse(`${row.date}T00:00:00`);
      const created = createdMs(row.created_at);
      const updated = createdMs(row.updated_at);
      insert.run(
        `legacy-${row.id}`,
        row.user_id,
        projectId,
        row.title,
        row.completed ? 1 : 0,
        row.completed ? updated : null,
        Number.isFinite(dueAt) ? dueAt : null,
        JSON.stringify(parseLegacySubtasks(row.subtasks)),
        row.id,
        created,
        updated
      );
    }
    if (rows.length) console.log(`📦 已迁移 ${rows.length} 条旧版 todos 到 tasks`);
  } catch (err) {
    console.warn('迁移旧版 todos 失败：', err.message);
  }
}

function hashPassword(password) {
  return bcrypt.hashSync(password, 10);
}

function verifyPassword(password, hash) {
  return bcrypt.compareSync(password, hash);
}

function getTodayDate(offsetDays = 0) {
  const d = new Date();
  d.setDate(d.getDate() + offsetDays);
  const year = d.getFullYear();
  const month = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

// 模块加载时即建表（routes.js 在模块顶层 prepare 语句，需先于其执行）
initDatabase();

export { db, initDatabase, hashPassword, verifyPassword, getTodayDate, safeJson };
