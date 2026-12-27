# zaktodo-server

ZakTodo 服务端（Node.js + Express + better-sqlite3）。复用原 `zaktodo-server` 的账号体系与 `/api/todos`、`/api/sync`、`/api/stats` 接口，并新增 mochi 客户端所需的 v2 同步能力。

## 启动

```bash
cd server
npm install            # 或复用已有 node_modules
PORT=3002 node src/index.js
# 自定义数据库：ZAKTODO_DB=/path/to/data.db node src/index.js
```

- 默认数据库：`server/data.db`（SQLite，WAL）；启动时自动建表，并把旧版 `todos` 表数据迁移到 `tasks`。
- 健康检查：`GET /api/health`

## 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/auth/register` | `{ username, password }` → `{ user, token }` |
| POST | `/api/auth/login` | `{ username, password }` → `{ user, token }` |
| GET | `/api/auth/me` | 当前用户（Bearer token） |
| POST | `/api/v2/sync` | **双向同步**：`{ since, changes: { tasks, projects, tags }, purgedTaskIds, purgedProjectIds, purgedTagIds }` → `{ tasks, projects, tags, serverTime }`；服务端按 `updatedAt` 做 LWW 合并并返回该账号完整数据集 |
| GET | `/api/v2/tasks` `/api/v2/projects` `/api/v2/tags` | 直接读取 |
| GET/POST/PUT/DELETE | `/api/todos` `/api/todos/:id` | 旧版兼容（映射到 `tasks`，`category` ↔ 项目名） |
| POST | `/api/sync` | 旧版同步（兼容） |
| GET | `/api/stats` | 旧版统计（兼容） |

## 数据表

- `users(id, username, password, created_at)`
- `projects(id, user_id, name, color_argb, icon, sort_order, archived, deleted_at, created_at, updated_at)`
- `tags(id, user_id, name, color_argb, deleted_at, created_at, updated_at)`
- `tasks(id, user_id, project_id, title, notes, completed, completed_at, priority, due_at, due_has_time, remind_at, recurrence, recurrence_interval, recurrence_unit, recurrence_weekdays, tags, subtasks, sort_order, archived, deleted_at, created_at, updated_at)`
- `todos(...)` 旧表（仅迁移用）

时间字段均为 epoch millis；JSON 数组列（`recurrence_weekdays` / `tags` / `subtasks`）以 TEXT 存储。
