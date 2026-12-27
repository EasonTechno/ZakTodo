// ZakTodo 服务器入口：Express + SQLite。复用原 zaktodo-server 并补充 v2 同步接口。
import express from 'express';
import cors from 'cors';
import { initDatabase } from './database.js';
import router from './routes.js';

initDatabase();

const app = express();
const PORT = Number(process.env.PORT || 3002);

app.use(cors());
app.use(express.json({ limit: '10mb' }));
app.use(express.urlencoded({ extended: true }));

app.get('/api/health', (req, res) => {
  res.json({ status: 'ok', service: 'zaktodo-server', version: '2.0.0', time: Date.now() });
});

app.use('/api', router);

app.use((err, req, res, next) => {
  console.error('服务器错误：', err);
  res.status(500).json({ error: '服务器内部错误', message: err.message });
});

app.listen(PORT, '0.0.0.0', () => {
  console.log('✅ ZakTodo 服务器已启动');
  console.log(`🌐 本地访问地址: http://localhost:${PORT}`);
  console.log(`🩺 健康检查: http://localhost:${PORT}/api/health`);
});

export default app;
