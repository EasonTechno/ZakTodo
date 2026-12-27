import { Router } from 'express';
import jwt from 'jsonwebtoken';
import { db, hashPassword, verifyPassword, getTodayDate } from './database.js';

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
    const decoded = jwt.verify(token, JWT_SECRET);
    req.user = decoded;
    next();
  } catch (err) {
    return res.status(401).json({ error: '认证令牌无效或已过期' });
  }
}

function parseSubtasks(subtasks) {
  if (!subtasks) return [];
  try {
    return Array.isArray(subtasks) ? subtasks : JSON.parse(subtasks);
  } catch {
    return [];
  }
}

function formatTodo(row) {
  return {
    id: row.id,
    user_id: row.user_id,
    title: row.title,
    category: row.category,
    date: row.date,
    completed: row.completed,
    subtasks: parseSubtasks(row.subtasks),
    createdAt: row.created_at,
    updatedAt: row.updated_at,
  };
}

router.post('/auth/register', (req, res) => {
  try {
    const { username, password } = req.body;
    if (!username || !password) {
      return res.status(400).json({ error: '用户名和密码不能为空' });
    }
    if (username.length < 3) {
      return res.status(400).json({ error: '用户名至少3个字符' });
    }
    if (password.length < 6) {
      return res.status(400).json({ error: '密码至少6个字符' });
    }
    const existing = db.prepare('SELECT id FROM users WHERE username = ?').get(username);
    if (existing) {
      return res.status(409).json({ error: '用户名已存在' });
    }
    const hashed = hashPassword(password);
    const result = db.prepare(
      'INSERT INTO users (username, password) VALUES (?, ?)'
    ).run(username, hashed);
    const token = signToken(result.lastInsertRowid, username);
    res.status(201).json({
      user: { id: result.lastInsertRowid, username },
      token,
    });
  } catch (err) {
    res.status(500).json({ error: '注册失败', message: err.message });
  }
});

router.post('/auth/login', (req, res) => {
  try {
    const { username, password } = req.body;
    if (!username || !password) {
      return res.status(400).json({ error: '用户名和密码不能为空' });
    }
    const user = db.prepare('SELECT * FROM users WHERE username = ?').get(username);
    if (!user || !verifyPassword(password, user.password)) {
      return res.status(401).json({ error: '用户名或密码错误' });
    }
    const token = signToken(user.id, user.username);
    res.json({
      user: { id: user.id, username: user.username },
      token,
    });
  } catch (err) {
    res.status(500).json({ error: '登录失败', message: err.message });
  }
});

router.get('/auth/me', authMiddleware, (req, res) => {
  try {
    const user = db.prepare('SELECT id, username, created_at FROM users WHERE id = ?').get(req.user.userId);
    if (!user) {
      return res.status(404).json({ error: '用户不存在' });
    }
    res.json({ id: user.id, username: user.username, createdAt: user.created_at });
  } catch (err) {
    res.status(500).json({ error: '获取用户信息失败', message: err.message });
  }
});

function getWeekStart() {
  const d = new Date();
  const day = d.getDay();
  const diff = day === 0 ? -6 : 1 - day;
  d.setDate(d.getDate() + diff);
  d.setHours(0, 0, 0, 0);
  const year = d.getFullYear();
  const month = String(d.getMonth() + 1).padStart(2, '0');
  const dayOfMonth = String(d.getDate()).padStart(2, '0');
  return `${year}-${month}-${dayOfMonth}`;
}

router.get('/todos', authMiddleware, (req, res) => {
  try {
    const { completed } = req.query;
    const userId = req.user.userId;
    let rows;
    if (completed === 'true') {
      rows = db.prepare('SELECT * FROM todos WHERE user_id = ? AND completed = 1 ORDER BY date ASC, id DESC').all(userId);
    } else if (completed === 'false') {
      rows = db.prepare('SELECT * FROM todos WHERE user_id = ? AND completed = 0 ORDER BY date ASC, id DESC').all(userId);
    } else {
      rows = db.prepare('SELECT * FROM todos WHERE user_id = ? ORDER BY date ASC, id DESC').all(userId);
    }
    res.json(rows.map(formatTodo));
  } catch (err) {
    res.status(500).json({ error: '获取任务列表失败', message: err.message });
  }
});

router.get('/todos/:id', authMiddleware, (req, res) => {
  try {
    const { id } = req.params;
    const row = db.prepare('SELECT * FROM todos WHERE id = ? AND user_id = ?').get(id, req.user.userId);
    if (!row) {
      return res.status(404).json({ error: '任务不存在' });
    }
    res.json(formatTodo(row));
  } catch (err) {
    res.status(500).json({ error: '获取任务失败', message: err.message });
  }
});

router.post('/todos', authMiddleware, (req, res) => {
  try {
    const { title, category, date, subtasks } = req.body;
    if (!title || !category || !date) {
      return res.status(400).json({ error: '缺少必要参数：title, category, date' });
    }
    const subtasksJson = JSON.stringify(subtasks || []);
    const result = db.prepare(
      'INSERT INTO todos (user_id, title, category, date, subtasks) VALUES (?, ?, ?, ?, ?)'
    ).run(req.user.userId, title, category, date, subtasksJson);
    const newTodo = db.prepare('SELECT * FROM todos WHERE id = ?').get(result.lastInsertRowid);
    res.status(201).json(formatTodo(newTodo));
  } catch (err) {
    res.status(500).json({ error: '添加任务失败', message: err.message });
  }
});

router.put('/todos/:id', authMiddleware, (req, res) => {
  try {
    const { id } = req.params;
    const existing = db.prepare('SELECT * FROM todos WHERE id = ? AND user_id = ?').get(id, req.user.userId);
    if (!existing) {
      return res.status(404).json({ error: '任务不存在' });
    }
    const { title, category, date, completed, subtasks } = req.body;
    const updatedTitle = title !== undefined ? title : existing.title;
    const updatedCategory = category !== undefined ? category : existing.category;
    const updatedDate = date !== undefined ? date : existing.date;
    const updatedCompleted = completed !== undefined ? (completed ? 1 : 0) : existing.completed;
    const updatedSubtasks = subtasks !== undefined
      ? (Array.isArray(subtasks) ? JSON.stringify(subtasks) : subtasks)
      : existing.subtasks;

    db.prepare(
      `UPDATE todos
       SET title = ?, category = ?, date = ?, completed = ?, subtasks = ?, updated_at = CURRENT_TIMESTAMP
       WHERE id = ? AND user_id = ?`
    ).run(updatedTitle, updatedCategory, updatedDate, updatedCompleted, updatedSubtasks, id, req.user.userId);

    const updated = db.prepare('SELECT * FROM todos WHERE id = ?').get(id);
    res.json(formatTodo(updated));
  } catch (err) {
    res.status(500).json({ error: '更新任务失败', message: err.message });
  }
});

router.delete('/todos/:id', authMiddleware, (req, res) => {
  try {
    const { id } = req.params;
    const existing = db.prepare('SELECT * FROM todos WHERE id = ? AND user_id = ?').get(id, req.user.userId);
    if (!existing) {
      return res.status(404).json({ error: '任务不存在' });
    }
    db.prepare('DELETE FROM todos WHERE id = ? AND user_id = ?').run(id, req.user.userId);
    res.json({ success: true, message: '删除成功' });
  } catch (err) {
    res.status(500).json({ error: '删除任务失败', message: err.message });
  }
});

router.post('/sync', authMiddleware, (req, res) => {
  try {
    const { localTodos, lastSyncAt } = req.body;
    const userId = req.user.userId;
    const remoteTodos = db.prepare('SELECT * FROM todos WHERE user_id = ?').all(userId).map(formatTodo);

    const remoteIds = new Set(remoteTodos.map(t => t.id));
    const localRemoteIds = new Set(
      (localTodos || []).filter(t => t.id && String(t.id).startsWith('local_')).map(t => t.id)
    );

    if (Array.isArray(localTodos) && localTodos.length > 0) {
      const insertStmt = db.prepare(
        'INSERT INTO todos (user_id, title, category, date, completed, subtasks) VALUES (?, ?, ?, ?, ?, ?)'
      );
      const updateStmt = db.prepare(
        'UPDATE todos SET title = ?, category = ?, date = ?, completed = ?, subtasks = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ? AND user_id = ?'
      );

      for (const todo of localTodos) {
        if (String(todo.id).startsWith('local_')) {
          const result = insertStmt.run(
            userId,
            todo.title,
            todo.category,
            todo.date,
            todo.completed ? 1 : 0,
            JSON.stringify(todo.subtasks || [])
          );
        } else if (remoteIds.has(todo.id)) {
          updateStmt.run(
            todo.title,
            todo.category,
            todo.date,
            todo.completed ? 1 : 0,
            JSON.stringify(todo.subtasks || []),
            todo.id,
            userId
          );
        }
      }
    }

    const finalTodos = db.prepare('SELECT * FROM todos WHERE user_id = ? ORDER BY date ASC, id DESC').all(userId).map(formatTodo);

    res.json({
      todos: finalTodos,
      syncedAt: new Date().toISOString(),
    });
  } catch (err) {
    res.status(500).json({ error: '同步失败', message: err.message });
  }
});

router.get('/stats', authMiddleware, (req, res) => {
  try {
    const userId = req.user.userId;
    const weekStart = getWeekStart();
    const today = getTodayDate(0);

    const weekCompleted = db.prepare(
      'SELECT COUNT(*) as count FROM todos WHERE user_id = ? AND completed = 1 AND date >= ?'
    ).get(userId, weekStart);

    const todayTotal = db.prepare(
      'SELECT COUNT(*) as count FROM todos WHERE user_id = ? AND date = ?'
    ).get(userId, today);

    const todayCompleted = db.prepare(
      'SELECT COUNT(*) as count FROM todos WHERE user_id = ? AND date = ? AND completed = 1'
    ).get(userId, today);

    const totals = db.prepare(
      'SELECT COUNT(*) as total, SUM(CASE WHEN completed = 1 THEN 1 ELSE 0 END) as completed FROM todos WHERE user_id = ?'
    ).get(userId);

    const completionRate = totals.total > 0
      ? Number(((totals.completed / totals.total) * 100).toFixed(2))
      : 0;

    const dailyAvg = db.prepare(
      `SELECT AVG(cnt) as avg_count FROM (
        SELECT date, COUNT(*) as cnt FROM todos WHERE user_id = ? GROUP BY date
      )`
    ).get(userId);
    const dailyAverage = dailyAvg.avg_count ? Number(Number(dailyAvg.avg_count).toFixed(2)) : 0;

    let streakDays = 0;
    const todayStr = getTodayDate(0);
    const completedDates = db.prepare(
      'SELECT DISTINCT date FROM todos WHERE user_id = ? AND completed = 1 AND date <= ? ORDER BY date DESC'
    ).all(userId, todayStr).map(r => r.date);

    if (completedDates.length > 0) {
      const checkDate = new Date();
      if (!completedDates.includes(todayStr)) {
        checkDate.setDate(checkDate.getDate() - 1);
      }
      for (const d of completedDates) {
        const y = checkDate.getFullYear();
        const m = String(checkDate.getMonth() + 1).padStart(2, '0');
        const dd = String(checkDate.getDate()).padStart(2, '0');
        const cur = `${y}-${m}-${dd}`;
        if (d === cur) {
          streakDays++;
          checkDate.setDate(checkDate.getDate() - 1);
        } else {
          break;
        }
      }
    }

    const categoryStats = db.prepare(
      `SELECT category,
        COUNT(*) as total,
        SUM(CASE WHEN completed = 1 THEN 1 ELSE 0 END) as completed
       FROM todos WHERE user_id = ? GROUP BY category`
    ).all(userId).map(row => ({
      category: row.category,
      total: row.total,
      completed: row.completed,
    }));

    res.json({
      weekCompleted: weekCompleted.count,
      todayTotal: todayTotal.count,
      todayCompleted: todayCompleted.count,
      totalTasks: totals.total,
      totalCompleted: totals.completed,
      completionRate,
      dailyAverage,
      streakDays,
      categoryStats,
    });
  } catch (err) {
    res.status(500).json({ error: '获取统计数据失败', message: err.message });
  }
});

export default router;
