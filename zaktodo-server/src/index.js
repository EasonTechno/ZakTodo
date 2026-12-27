// 服务器入口：创建 Express 应用并启动服务
import express from 'express';
import cors from 'cors';
import { initDatabase } from './database.js';
import router from './routes.js';

// 初始化数据库（建表 + 测试数据）
initDatabase();

const app = express();
const PORT = process.env.PORT || 3002;

// 配置 CORS：允许所有来源（后续部署时再限制）
app.use(cors());

// 解析 JSON 请求体
app.use(express.json());

// 解析 URL-encoded 请求体
app.use(express.urlencoded({ extended: true }));

// 健康检查接口
app.get('/api/health', (req, res) => {
  res.json({ status: 'ok' });
});

// 挂载 API 路由
app.use('/api', router);

// 全局错误处理中间件
app.use((err, req, res, next) => {
  console.error('服务器错误：', err);
  res.status(500).json({ error: '服务器内部错误', message: err.message });
});

// 启动服务器
app.listen(PORT, () => {
  console.log(`✅ ZakTodo 服务器已启动`);
  console.log(`🌐 本地访问地址: http://localhost:${PORT}`);
  console.log(`🩺 健康检查: http://localhost:${PORT}/api/health`);
});

export default app;
