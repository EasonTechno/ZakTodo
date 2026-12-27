import { Router } from 'express';
import jwt from 'jsonwebtoken';
import { db, hashPassword, verifyPassword, getTodayDate, safeJson } from './database.js';

const router = Router();

const JWT_SECRET = process.env.JWT_SECRET || 'zaktodo-secret-key-2025';
const JWT_EXPIRES_IN = '30d';

function signToken(userId, username) {
  return jwt.sign({ userId, username }, JWT_SECRET, { expiresIn: JWT_EXPIRES_IN });
}

function authMiddleware(req, res, next) {
  const authHeader = req.headers.authorization;
  if (!authHeader || !authHeader.startsWith('Bearer ')) {
    return res.status(401).json({ error: '未提供认证令牌' });
  }
  const token = authHeader.slice(7);
  try {
    req.user = jwt.verify(token, JWT_SECRET);
    next();
  } catch {
    return res.status(401).json({ error: '认证令牌无效或已过期' });
  }
}

// ───────────────────────── 行 <-> DTO ─────────────────────────

function taskFromRow(row) {
  return {
    id: row.id,
    projectId: row.project_id ?? null,
    title: row.title,
    notes: row.notes ?? '',
    completed: Boolean(row.completed),
    completedAt: row.completed_at ?? null,
    priority: row.priority || 'NONE',
    dueAt: row.due_at ?? null,
    dueHasTime: Boolean(row.due_has_time),
    remindAt: row.remind_at ?? null,
    recurrence: row.recurrence || 'NONE',
    recurrenceInterval: row.recurrence_interval ?? 1,
    recurrenceUnit: row.recurrence_unit || 'DAY',
    recurrenceWeekdays: safeJson(row.recurrence_weekdays, []),
    tags: safeJson(row.tags, []),
    subtasks: safeJson(row.subtasks, []),
    sortOrder: row.sort_order ?? 0,
    archived: Boolean(row.archived),
    deletedAt: row.deleted_at ?? null,
    createdAt: row.created_at,
    updatedAt: row.updated_at,
  };
}

function projectFromRow(row) {
  return {
    id: row.id,
    name: row.name,
    colorArgb: row.color_argb,
    icon: row.icon,
    sortOrder: row.sort_order ?? 0,
    archived: Boolean(row.archived),
    deletedAt: row.deleted_at ?? null,
    createdAt: row.created_at,
    updatedAt: row.updated_at,
  };
}

function tagFromRow(row) {
  return {
    id: row.id,
    name: row.name,
    colorArgb: row.color_argb,
    createdAt: row.created_at,
    updatedAt: row.updated_at,
    deletedAt: row.deleted_at ?? null,
  };
}

const str = (v, fallback = '') => (v === undefined || v === null ? fallback : String(v));
const numOrNull = (v) => (v === undefined || v === null || Number.isNaN(Number(v)) ? null : Number(v));
const boolInt = (v) => (v ? 1 : 0);
const arrJson = (v) => JSON.stringify(Array.isArray(v) ? v : []);
const validPriority = new Set(['NONE', 'LOW', 'MEDIUM', 'HIGH']);
const validRecurrence = new Set(['NONE', 'DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY', 'CUSTOM']);
const validUnit = new Set(['DAY', 'WEEK', 'MONTH', 'YEAR']);

function normalizeTask(raw, now) {
  return {
    id: str(raw.id),
    projectId: raw.projectId ? str(raw.projectId) : null,
    title: str(raw.title),
    notes: str(raw.notes),
    completed: Boolean(raw.completed),
    completedAt: numOrNull(raw.completedAt),
    priority: validPriority.has(raw.priority) ? raw.priority : 'NONE',
    dueAt: numOrNull(raw.dueAt),
    dueHasTime: Boolean(raw.dueHasTime),
    remindAt: numOrNull(raw.remindAt),
    recurrence: validRecurrence.has(raw.recurrence) ? raw.recurrence : 'NONE',
    recurrenceInterval: Math.max(1, Math.min(999, Number(raw.recurrenceInterval) || 1)),
    recurrenceUnit: validUnit.has(raw.recurrenceUnit) ? raw.recurrenceUnit : 'DAY',
    recurrenceWeekdays: Array.isArray(raw.recurrenceWeekdays) ? raw.recurrenceWeekdays.map(Number).filter((n) => n >= 1 && n <= 7) : [],
    tags: Array.isArray(raw.tags) ? raw.tags.map(String) : [],
    subtasks: Array.isArray(raw.subtasks)
      ? raw.subtasks.map((s, i) => ({ id: str(s?.id, `sub-${i}`), title: str(s?.title), done: Boolean(s?.done) }))
      : [],
    sortOrder: Number(raw.sortOrder) || 0,
    archived: Boolean(raw.archived),
    deletedAt: numOrNull(raw.deletedAt),
    createdAt: numOrNull(raw.createdAt) ?? now,
    updatedAt: numOrNull(raw.updatedAt) ?? now,
  };
}

function normalizeProject(raw, now) {
  return {
    id: str(raw.id),
    name: str(raw.name, '未命名项目'),
    colorArgb: Number(raw.colorArgb) || 0xff4f46e5,
    icon: str(raw.icon, 'folder'),
    sortOrder: Number(raw.sortOrder) || 0,
    archived: Boolean(raw.archived),
    deletedAt: numOrNull(raw.deletedAt),
    createdAt: numOrNull(raw.createdAt) ?? now,
    updatedAt: numOrNull(raw.updatedAt) ?? now,
  };
}

function normalizeTag(raw, now) {
  return {
    id: str(raw.id),
    name: str(raw.name, '标签'),
    colorArgb: Number(raw.colorArgb) || 0xff0ea5e9,
    deletedAt: numOrNull(raw.deletedAt),
    createdAt: numOrNull(raw.createdAt) ?? now,
    updatedAt: numOrNull(raw.updatedAt) ?? now,
  };
}

// 服务端 LWW 合并：仅在不存在或旧记录更旧（或相等）时写入
const stmtTaskById = db.prepare('SELECT * FROM tasks WHERE id = ?');
const stmtInsertTask = db.prepare(
  `INSERT INTO tasks
   (id, user_id, project_id, title, notes, completed, completed_at, priority, due_at, due_has_time,
    remind_at, recurrence, recurrence_interval, recurrence_unit, recurrence_weekdays, tags, subtasks,
    sort_order, archived, deleted_at, created_at, updated_at)
   VALUES (@id, @user_id, @project_id, @title, @notes, @completed, @completed_at, @priority, @due_at, @due_has_time,
    @remind_at, @recurrence, @recurrence_interval, @recurrence_unit, @recurrence_weekdays, @tags, @subtasks,
    @sort_order, @archived, @deleted_at, @created_at, @updated_at)
   ON CONFLICT(id) DO UPDATE SET
     project_id = excluded.project_id, title = excluded.title, notes = excluded.notes,
     completed = excluded.completed, completed_at = excluded.completed_at, priority = excluded.priority,
     due_at = excluded.due_at, due_has_time = excluded.due_has_time, remind_at = excluded.remind_at,
     recurrence = excluded.recurrence, recurrence_interval = excluded.recurrence_interval,
     recurrence_unit = excluded.recurrence_unit, recurrence_weekdays = excluded.recurrence_weekdays,
     tags = excluded.tags, subtasks = excluded.subtasks, sort_order = excluded.sort_order,
     archived = excluded.archived, deleted_at = excluded.deleted_at, updated_at = excluded.updated_at
   WHERE excluded.updated_at >= tasks.updated_at AND tasks.user_id = excluded.user_id`
);
const stmtProjectById = db.prepare('SELECT * FROM projects WHERE id = ?');
const stmtInsertProject = db.prepare(
  `INSERT INTO projects
   (id, user_id, name, color_argb, icon, sort_order, archived, deleted_at, created_at, updated_at)
   VALUES (@id, @user_id, @name, @color_argb, @icon, @sort_order, @archived, @deleted_at, @created_at, @updated_at)
   ON CONFLICT(id) DO UPDATE SET
     name = excluded.name, color_argb = excluded.color_argb, icon = excluded.icon,
     sort_order = excluded.sort_order, archived = excluded.archived, deleted_at = excluded.deleted_at,
     updated_at = excluded.updated_at
   WHERE excluded.updated_at >= projects.updated_at AND projects.user_id = excluded.user_id`
);
const stmtTagById = db.prepare('SELECT * FROM tags WHERE id = ?');
const stmtInsertTag = db.prepare(
  `INSERT INTO tags (id, user_id, name, color_argb, deleted_at, created_at, updated_at)
   VALUES (@id, @user_id, @name, @color_argb, @deleted_at, @created_at, @updated_at)
   ON CONFLICT(id) DO UPDATE SET
     name = excluded.name, color_argb = excluded.color_argb, deleted_at = excluded.deleted_at,
     updated_at = excluded.updated_at
   WHERE excluded.updated_at >= tags.updated_at AND tags.user_id = excluded.user_id`
);

function upsertTask(userId, t) {
  const row = stmtTaskById.get(t.id);
  if (row && row.user_id !== userId) return;
  if (row && t.updatedAt < row.updated_at) return;
  stmtInsertTask.run({
    id: t.id,
    user_id: userId,
    project_id: t.projectId,
    title: t.title,
    notes: t.notes,
    completed: boolInt(t.completed),
    completed_at: t.completedAt,
    priority: t.priority,
    due_at: t.dueAt,
    due_has_time: boolInt(t.dueHasTime),
    remind_at: t.remindAt,
    recurrence: t.recurrence,
    recurrence_interval: t.recurrenceInterval,
    recurrence_unit: t.recurrenceUnit,
    recurrence_weekdays: arrJson(t.recurrenceWeekdays),
    tags: arrJson(t.tags),
    subtasks: arrJson(t.subtasks),
    sort_order: t.sortOrder,
    archived: boolInt(t.archived),
    deleted_at: t.deletedAt,
    created_at: t.createdAt,
    updated_at: t.updatedAt,
  });
}

function upsertProject(userId, p) {
  const row = stmtProjectById.get(p.id);
  if (row && row.user_id !== userId) return;
  if (row && p.updatedAt < row.updated_at) return;
  stmtInsertProject.run({
    id: p.id,
    user_id: userId,
    name: p.name,
    color_argb: p.colorArgb,
    icon: p.icon,
    sort_order: p.sortOrder,
    archived: boolInt(p.archived),
    deleted_at: p.deletedAt,
    created_at: p.createdAt,
    updated_at: p.updatedAt,
  });
}

function upsertTag(userId, t) {
  const row = stmtTagById.get(t.id);
  if (row && row.user_id !== userId) return;
  if (row && t.updatedAt < row.updated_at) return;
  stmtInsertTag.run({
    id: t.id,
    user_id: userId,
    name: t.name,
    color_argb: t.colorArgb,
    deleted_at: t.deletedAt,
    created_at: t.createdAt,
    updated_at: t.updatedAt,
  });
}

function fullDataset(userId) {
  return {
    tasks: db.prepare('SELECT * FROM tasks WHERE user_id = ? ORDER BY sort_order ASC, created_at ASC').all(userId).map(taskFromRow),
    projects: db.prepare('SELECT * FROM projects WHERE user_id = ? ORDER BY sort_order ASC, created_at ASC').all(userId).map(projectFromRow),
    tags: db.prepare('SELECT * FROM tags WHERE user_id = ? ORDER BY name COLLATE NOCASE ASC').all(userId).map(tagFromRow),
    serverTime: Date.now(),
  };
}

// ───────────────────────── 账号 ─────────────────────────

router.post('/auth/register', (req, res) => {
  try {
    const { username, password } = req.body || {};
    if (!username || !password) return res.status(400).json({ error: '用户名和密码不能为空' });
    if (String(username).length < 3) return res.status(400).json({ error: '用户名至少3个字符' });
    if (String(password).length < 6) return res.status(400).json({ error: '密码至少6个字符' });
    const existing = db.prepare('SELECT id FROM users WHERE username = ?').get(username);
    if (existing) return res.status(409).json({ error: '用户名已存在' });
    const hashed = hashPassword(password);
    const result = db.prepare('INSERT INTO users (username, password) VALUES (?, ?)').run(username, hashed);
    const token = signToken(result.lastInsertRowid, username);
    res.status(201).json({ user: { id: result.lastInsertRowid, username }, token });
  } catch (err) {
    res.status(500).json({ error: '注册失败', message: err.message });
  }
});

router.post('/auth/login', (req, res) => {
  try {
    const { username, password } = req.body || {};
    if (!username || !password) return res.status(400).json({ error: '用户名和密码不能为空' });
    const user = db.prepare('SELECT * FROM users WHERE username = ?').get(username);
    if (!user || !verifyPassword(password, user.password)) return res.status(401).json({ error: '用户名或密码错误' });
    const token = signToken(user.id, user.username);
    res.json({ user: { id: user.id, username: user.username }, token });
  } catch (err) {
    res.status(500).json({ error: '登录失败', message: err.message });
  }
});

router.get('/auth/me', authMiddleware, (req, res) => {
  try {
    const user = db.prepare('SELECT id, username, created_at FROM users WHERE id = ?').get(req.user.userId);
    if (!user) return res.status(404).json({ error: '用户不存在' });
    res.json({ id: user.id, username: user.username, createdAt: user.created_at });
  } catch (err) {
    res.status(500).json({ error: '获取用户信息失败', message: err.message });
  }
});

// ───────────────────────── v2 同步（mochi 客户端） ─────────────────────────

router.post('/v2/sync', authMiddleware, (req, res) => {
  try {
    const userId = req.user.userId;
    const body = req.body || {};
    const now = Date.now();
    const changes = body.changes || {};

    const purgeTasks = Array.isArray(body.purgedTaskIds) ? body.purgedTaskIds : [];
    const purgeProjects = Array.isArray(body.purgedProjectIds) ? body.purgedProjectIds : [];
    const purgeTags = Array.isArray(body.purgedTagIds) ? body.purgedTagIds : [];

    const delTask = db.prepare('DELETE FROM tasks WHERE id = ? AND user_id = ?');
    const delProject = db.prepare('DELETE FROM projects WHERE id = ? AND user_id = ?');
    const delTag = db.prepare('DELETE FROM tags WHERE id = ? AND user_id = ?');

    const tx = db.transaction(() => {
      for (const id of purgeTasks) delTask.run(String(id), userId);
      for (const id of purgeProjects) delProject.run(String(id), userId);
      for (const id of purgeTags) delTag.run(String(id), userId);

      const tags = Array.isArray(changes.tags) ? changes.tags : [];
      for (const raw of tags) {
        const t = normalizeTag(raw, now);
        if (!t.id) continue;
        upsertTag(userId, t);
      }
      const projects = Array.isArray(changes.projects) ? changes.projects : [];
      for (const raw of projects) {
        const p = normalizeProject(raw, now);
        if (!p.id) continue;
        upsertProject(userId, p);
      }
      const tasks = Array.isArray(changes.tasks) ? changes.tasks : [];
      for (const raw of tasks) {
        const t = normalizeTask(raw, now);
        if (!t.id) continue;
        upsertTask(userId, t);
      }
    });
    tx();

    res.json(fullDataset(userId));
  } catch (err) {
    res.status(500).json({ error: '同步失败', message: err.message });
  }
});

router.get('/v2/tasks', authMiddleware, (req, res) => {
  const rows = db.prepare('SELECT * FROM tasks WHERE user_id = ? ORDER BY sort_order ASC').all(req.user.userId);
  res.json(rows.map(taskFromRow));
});

router.get('/v2/projects', authMiddleware, (req, res) => {
  const rows = db.prepare('SELECT * FROM projects WHERE user_id = ? ORDER BY sort_order ASC').all(req.user.userId);
  res.json(rows.map(projectFromRow));
});

router.get('/v2/tags', authMiddleware, (req, res) => {
  const rows = db.prepare('SELECT * FROM tags WHERE user_id = ? ORDER BY name COLLATE NOCASE ASC').all(req.user.userId);
  res.json(rows.map(tagFromRow));
});

// ───────────────────────── 旧版 /api/todos（兼容现有 web/app，映射到 tasks） ─────────────────────────

function ymd(ms) {
  if (!ms) return getTodayDate(0);
  const d = new Date(ms);
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const dd = String(d.getDate()).padStart(2, '0');
  return `${d.getFullYear()}-${m}-${dd}`;
}

function formatLegacyTodo(row, projectNameById) {
  return {
    id: row.id,
    user_id: row.user_id,
    title: row.title,
    category: row.project_id ? projectNameById.get(row.project_id) || '默认' : '默认',
    date: ymd(row.due_at ?? row.created_at),
    completed: row.completed ? 1 : 0,
    subtasks: safeJson(row.subtasks, []),
    createdAt: new Date(row.created_at).toISOString(),
    updatedAt: new Date(row.updated_at).toISOString(),
  };
}

function projectMapFor(userId) {
  const map = new Map();
  db.prepare('SELECT id, name FROM projects WHERE user_id = ?').all(userId).forEach((p) => map.set(p.id, p.name));
  return map;
}

function findOrCreateProject(userId, category, now) {
  const name = String(category || '默认');
  const existing = db.prepare('SELECT id FROM projects WHERE user_id = ? AND name = ? AND deleted_at IS NULL').get(userId, name);
  if (existing) return existing.id;
  const safe = Buffer.from(name).toString('hex').slice(0, 24);
  const id = `legacy-project-${userId}-${safe}`;
  db.prepare(
    `INSERT OR IGNORE INTO projects (id, user_id, name, color_argb, icon, sort_order, archived, created_at, updated_at)
     VALUES (?, ?, ?, ?, 'folder', ?, 0, ?, ?)`
  ).run(id, userId, name, 0xff4f46e5, now, now, now);
  return id;
}

router.get('/todos', authMiddleware, (req, res) => {
  try {
    const { completed } = req.query;
    const userId = req.user.userId;
    let rows;
    if (completed === 'true') {
      rows = db.prepare('SELECT * FROM tasks WHERE user_id = ? AND completed = 1 AND deleted_at IS NULL ORDER BY due_at ASC, id DESC').all(userId);
    } else if (completed === 'false') {
      rows = db.prepare('SELECT * FROM tasks WHERE user_id = ? AND completed = 0 AND deleted_at IS NULL ORDER BY due_at ASC, id DESC').all(userId);
    } else {
      rows = db.prepare('SELECT * FROM tasks WHERE user_id = ? AND deleted_at IS NULL ORDER BY due_at ASC, id DESC').all(userId);
    }
    const names = projectMapFor(userId);
    res.json(rows.map((r) => formatLegacyTodo(r, names)));
  } catch (err) {
    res.status(500).json({ error: '获取任务列表失败', message: err.message });
  }
});

router.get('/todos/:id', authMiddleware, (req, res) => {
  try {
    const row = db.prepare('SELECT * FROM tasks WHERE id = ? AND user_id = ? AND deleted_at IS NULL').get(req.params.id, req.user.userId);
    if (!row) return res.status(404).json({ error: '任务不存在' });
    res.json(formatLegacyTodo(row, projectMapFor(req.user.userId)));
  } catch (err) {
    res.status(500).json({ error: '获取任务失败', message: err.message });
  }
});

router.post('/todos', authMiddleware, (req, res) => {
  try {
    const { title, category, date, subtasks } = req.body || {};
    if (!title || !category || !date) return res.status(400).json({ error: '缺少必要参数：title, category, date' });
    const userId = req.user.userId;
    const now = Date.now();
    const projectId = findOrCreateProject(userId, category, now);
    const dueAt = Date.parse(`${date}T00:00:00`);
    const id = `legacy-${userId}-${now}-${Math.random().toString(36).slice(2, 8)}`;
    db.prepare(
      `INSERT INTO tasks (id, user_id, project_id, title, notes, completed, priority, due_at, due_has_time, recurrence, recurrence_weekdays, tags, subtasks, sort_order, archived, created_at, updated_at)
       VALUES (?, ?, ?, ?, '', 0, 'NONE', ?, 0, 'NONE', '[]', '[]', ?, ?, 0, ?, ?)`
    ).run(id, userId, projectId, title, Number.isFinite(dueAt) ? dueAt : now, JSON.stringify(parseLegacySubtasks(subtasks)), now, now, now);
    const row = db.prepare('SELECT * FROM tasks WHERE id = ?').get(id);
    res.status(201).json(formatLegacyTodo(row, projectMapFor(userId)));
  } catch (err) {
    res.status(500).json({ error: '添加任务失败', message: err.message });
  }
});

function parseLegacySubtasks(subtasks) {
  const list = Array.isArray(subtasks) ? subtasks : safeJson(subtasks, []);
  if (!Array.isArray(list)) return [];
  return list.map((s, i) => ({
    id: String(s?.id ?? `sub-${i}-${Math.random().toString(36).slice(2, 10)}`),
    title: String(s?.title ?? s?.text ?? s ?? ''),
    done: Boolean(s?.done ?? s?.completed ?? false),
  }));
}

router.put('/todos/:id', authMiddleware, (req, res) => {
  try {
    const userId = req.user.userId;
    const existing = db.prepare('SELECT * FROM tasks WHERE id = ? AND user_id = ? AND deleted_at IS NULL').get(req.params.id, userId);
    if (!existing) return res.status(404).json({ error: '任务不存在' });
    const { title, category, date, completed, subtasks } = req.body || {};
    const now = Date.now();
    const projectId = category !== undefined ? findOrCreateProject(userId, category, now) : existing.project_id;
    const dueAt = date !== undefined ? Date.parse(`${date}T00:00:00`) : existing.due_at;
    const completedVal = completed !== undefined ? (completed ? 1 : 0) : existing.completed;
    db.prepare(
      `UPDATE tasks SET title = ?, project_id = ?, due_at = ?, completed = ?, completed_at = ?, subtasks = ?, updated_at = ?
       WHERE id = ? AND user_id = ?`
    ).run(
      title !== undefined ? title : existing.title,
      projectId,
      Number.isFinite(dueAt) ? dueAt : existing.due_at,
      completedVal,
      completedVal ? (existing.completed ? existing.completed_at : now) : null,
      subtasks !== undefined ? JSON.stringify(parseLegacySubtasks(subtasks)) : existing.subtasks,
      now,
      req.params.id,
      userId
    );
    const row = db.prepare('SELECT * FROM tasks WHERE id = ?').get(req.params.id);
    res.json(formatLegacyTodo(row, projectMapFor(userId)));
  } catch (err) {
    res.status(500).json({ error: '更新任务失败', message: err.message });
  }
});

router.delete('/todos/:id', authMiddleware, (req, res) => {
  try {
    const userId = req.user.userId;
    const existing = db.prepare('SELECT * FROM tasks WHERE id = ? AND user_id = ? AND deleted_at IS NULL').get(req.params.id, userId);
    if (!existing) return res.status(404).json({ error: '任务不存在' });
    db.prepare('UPDATE tasks SET deleted_at = ?, updated_at = ? WHERE id = ? AND user_id = ?').run(Date.now(), Date.now(), req.params.id, userId);
    res.json({ success: true, message: '删除成功' });
  } catch (err) {
    res.status(500).json({ error: '删除任务失败', message: err.message });
  }
});

router.post('/sync', authMiddleware, (req, res) => {
  try {
    const userId = req.user.userId;
    const { localTodos } = req.body || {};
    const now = Date.now();
    if (Array.isArray(localTodos)) {
      for (const todo of localTodos) {
        if (!todo || !todo.title) continue;
        const projectId = findOrCreateProject(userId, todo.category || '默认', now);
        const dueAt = todo.date ? Date.parse(`${todo.date}T00:00:00`) : now;
        const completed = todo.completed ? 1 : 0;
        if (!todo.id || String(todo.id).startsWith('local_')) {
          const id = `legacy-${userId}-${now}-${Math.random().toString(36).slice(2, 8)}`;
          db.prepare(
            `INSERT INTO tasks (id, user_id, project_id, title, notes, completed, completed_at, priority, due_at, due_has_time, recurrence, recurrence_weekdays, tags, subtasks, sort_order, archived, created_at, updated_at)
             VALUES (?, ?, ?, ?, '', ?, ?, 'NONE', ?, 0, 'NONE', '[]', '[]', ?, ?, 0, ?, ?)`
          ).run(id, userId, projectId, todo.title, completed, completed ? now : null, Number.isFinite(dueAt) ? dueAt : now, JSON.stringify(parseLegacySubtasks(todo.subtasks)), now, now, now);
        } else {
          const existing = db.prepare('SELECT * FROM tasks WHERE id = ? AND user_id = ?').get(todo.id, userId);
          if (existing) {
            db.prepare(
              `UPDATE tasks SET title = ?, project_id = ?, due_at = ?, completed = ?, completed_at = ?, subtasks = ?, updated_at = ? WHERE id = ? AND user_id = ?`
            ).run(todo.title, projectId, Number.isFinite(dueAt) ? dueAt : existing.due_at, completed, completed ? (existing.completed_at ?? now) : null, JSON.stringify(parseLegacySubtasks(todo.subtasks)), now, todo.id, userId);
          }
        }
      }
    }
    const rows = db.prepare('SELECT * FROM tasks WHERE user_id = ? AND deleted_at IS NULL ORDER BY due_at ASC, id DESC').all(userId);
    const names = projectMapFor(userId);
    res.json({ todos: rows.map((r) => formatLegacyTodo(r, names)), syncedAt: new Date().toISOString() });
  } catch (err) {
    res.status(500).json({ error: '同步失败', message: err.message });
  }
});

// ───────────────────────── 旧版 /api/stats（基于 tasks 重新计算） ─────────────────────────

function startOfWeek(now) {
  const d = new Date(now);
  const day = d.getDay();
  const diff = day === 0 ? -6 : 1 - day;
  d.setDate(d.getDate() + diff);
  d.setHours(0, 0, 0, 0);
  return d.getTime();
}

router.get('/stats', authMiddleware, (req, res) => {
  try {
    const userId = req.user.userId;
    const now = Date.now();
    const today = getTodayDate(0);
    const rows = db.prepare('SELECT * FROM tasks WHERE user_id = ? AND deleted_at IS NULL').all(userId);
    const weekStart = startOfWeek(now);
    const todayStart = new Date(`${today}T00:00:00`).getTime();
    const todayEnd = todayStart + 24 * 3600 * 1000 - 1;

    const weekCompleted = rows.filter((r) => r.completed && (r.completed_at ?? 0) >= weekStart).length;
    const todayTotal = rows.filter((r) => r.due_at && r.due_at >= todayStart && r.due_at <= todayEnd).length;
    const todayCompleted = rows.filter((r) => r.completed_at && r.completed_at >= todayStart && r.completed_at <= todayEnd).length;
    const totalTasks = rows.length;
    const totalCompleted = rows.filter((r) => r.completed).length;
    const completionRate = totalTasks > 0 ? Number(((totalCompleted / totalTasks) * 100).toFixed(2)) : 0;

    const byDay = new Map();
    rows.forEach((r) => {
      if (!r.due_at) return;
      const key = ymd(r.due_at);
      byDay.set(key, (byDay.get(key) || 0) + 1);
    });
    const dailyAverage = byDay.size > 0 ? Number((totalTasks / byDay.size).toFixed(2)) : 0;

    // 连续打卡（按 completed_at 的本地日期）
    const completedDays = new Set(rows.filter((r) => r.completed_at).map((r) => ymd(r.completed_at)));
    let streakDays = 0;
    let cursor = new Date(`${today}T00:00:00`);
    if (!completedDays.has(today)) cursor.setDate(cursor.getDate() - 1);
    while (completedDays.has(ymd(cursor.getTime()))) {
      streakDays++;
      cursor.setDate(cursor.getDate() - 1);
    }

    const names = projectMapFor(userId);
    const catMap = new Map();
    rows.forEach((r) => {
      const name = r.project_id ? names.get(r.project_id) || '默认' : '默认';
      const cur = catMap.get(name) || { category: name, total: 0, completed: 0 };
      cur.total += 1;
      if (r.completed) cur.completed += 1;
      catMap.set(name, cur);
    });

    res.json({
      weekCompleted,
      todayTotal,
      todayCompleted,
      totalTasks,
      totalCompleted,
      completionRate,
      dailyAverage,
      streakDays,
      categoryStats: Array.from(catMap.values()),
    });
  } catch (err) {
    res.status(500).json({ error: '获取统计数据失败', message: err.message });
  }
});

export default router;
