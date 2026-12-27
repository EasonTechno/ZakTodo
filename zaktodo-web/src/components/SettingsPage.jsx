import React, { useState } from 'react';
import { getApiBase, setApiBase, pingApi, LOCAL_STORAGE_KEY } from '../api.js';

const CLOUD_URL = 'https://todoserver.imnzak.cn/api';

// 设置页面：存储模式配置 + 主题切换（预留）
function SettingsPage({ onApiBaseChange }) {
  const [storageMode, setStorageMode] = useState(getApiBase() === LOCAL_STORAGE_KEY ? 'local' : 'cloud');
  const [testStatus, setTestStatus] = useState(null);
  const [testing, setTesting] = useState(false);
  const [saved, setSaved] = useState(false);

  const handleModeChange = (mode) => {
    const url = mode === 'cloud' ? CLOUD_URL : LOCAL_STORAGE_KEY;
    setApiBase(url);
    setStorageMode(mode);
    onApiBaseChange?.(getApiBase());
    setSaved(true);
    setTimeout(() => setSaved(false), 1500);
  };

  const handleTest = async () => {
    setTesting(true);
    setTestStatus(null);
    const result = await pingApi(CLOUD_URL);
    setTestStatus(result);
    setTesting(false);
  };

  return (
    <div className="space-y-6 max-w-3xl">
      {/* 标题 */}
      <div className="animate-fade-in-up">
        <h2 className="font-display text-2xl font-semibold tracking-tight text-ink leading-tight">
          设置
        </h2>
        <p className="text-xs text-ink-soft mt-1.5">配置存储模式与界面偏好</p>
      </div>

      {/* 存储模式配置 */}
      <div className="glass-panel p-6 animate-fade-in-up" style={{ animationDelay: '60ms' }}>
        <div className="flex items-center gap-3 mb-5">
          <div
            className="w-11 h-11 rounded-xl flex items-center justify-center text-white shrink-0"
            style={{
              background: '#4f46e5',
              boxShadow: '0 4px 14px rgba(79, 70, 229, 0.22), inset 0 1px 0 rgba(255, 255, 255, 0.18)',
            }}
          >
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z" />
            </svg>
          </div>
          <div>
            <h3 className="font-display text-base font-semibold text-ink">存储模式</h3>
            <p className="text-xs text-ink-soft mt-0.5">选择数据存储位置</p>
          </div>
        </div>

        {/* 模式切换按钮 */}
        <div className="flex gap-3 mb-4">
          <button
            onClick={() => handleModeChange('cloud')}
            className={`flex-1 flex items-center justify-center gap-2 px-4 py-3 rounded-xl text-sm font-semibold transition-all duration-200 ${
              storageMode === 'cloud'
                ? 'text-white'
                : 'text-ink-soft'
            }`}
            style={{
              background: storageMode === 'cloud'
                ? '#4f46e5'
                : 'rgba(255, 255, 255, 0.55)',
              border: storageMode === 'cloud'
                ? '1px solid rgba(79, 70, 229, 0.4)'
                : '1px solid rgba(255, 255, 255, 0.8)',
              boxShadow: storageMode === 'cloud'
                ? '0 4px 14px rgba(79, 70, 229, 0.22)'
                : 'none',
            }}
          >
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z" />
            </svg>
            云端
          </button>
          <button
            onClick={() => handleModeChange('local')}
            className={`flex-1 flex items-center justify-center gap-2 px-4 py-3 rounded-xl text-sm font-semibold transition-all duration-200 ${
              storageMode === 'local'
                ? 'text-white'
                : 'text-ink-soft'
            }`}
            style={{
              background: storageMode === 'local'
                ? '#4f46e5'
                : 'rgba(255, 255, 255, 0.55)',
              border: storageMode === 'local'
                ? '1px solid rgba(79, 70, 229, 0.4)'
                : '1px solid rgba(255, 255, 255, 0.8)',
              boxShadow: storageMode === 'local'
                ? '0 4px 14px rgba(79, 70, 229, 0.22)'
                : 'none',
            }}
          >
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <rect x="6" y="2" xWidth="12" yWidth="20" rx="2" ry="2" />
              <path d="M16 2V6a2 2 0 0 1-2 2H6v12" />
            </svg>
            本地
          </button>
        </div>

        {/* 模式描述 */}
        <p className="text-xs text-ink-soft mb-4">
          {storageMode === 'cloud'
            ? '数据存储在云端，多设备同步'
            : '数据存储在本地，离线可用'}
        </p>

        {/* 测试连接（仅云端模式） */}
        {storageMode === 'cloud' && (
          <div className="flex gap-2">
            <button
              onClick={handleTest}
              disabled={testing}
              className="btn-ghost flex-1 px-4 py-2.5 text-sm font-medium disabled:opacity-50"
            >
              {testing ? '测试中…' : '测试云端连接'}
            </button>
            {saved && (
              <span className="text-xs text-success px-3 py-2">已保存 ✓</span>
            )}
          </div>
        )}

        {/* 测试结果 */}
        {testStatus && (
          <div
            className="flex items-center gap-2 px-3 py-2 rounded-lg text-xs animate-fade-in-up mt-3"
            style={{
              background: testStatus.ok ? 'rgba(16, 185, 129, 0.10)' : 'rgba(239, 68, 68, 0.10)',
              border: `1px solid ${testStatus.ok ? 'rgba(16, 185, 129, 0.32)' : 'rgba(239, 68, 68, 0.32)'}`,
              color: testStatus.ok ? '#047857' : '#dc2626',
            }}
          >
            <span className="font-bold">{testStatus.ok ? '✓' : '✕'}</span>
            <span>{testStatus.message}</span>
          </div>
        )}
      </div>

      {/* 主题切换（预留） */}
      <div
        className="glass-panel p-6 opacity-70 animate-fade-in-up"
        style={{ animationDelay: '120ms' }}
      >
        <div className="flex items-center gap-3 mb-5">
          <div
            className="w-11 h-11 rounded-xl flex items-center justify-center text-white shrink-0"
            style={{
              background: 'linear-gradient(135deg, #f59e0b 0%, #f97316 100%)',
              boxShadow: '0 4px 14px rgba(245, 158, 11, 0.32), inset 0 1px 0 rgba(255, 255, 255, 0.3)',
            }}
          >
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <circle cx="12" cy="12" r="5" />
              <line x1="12" y1="1" x2="12" y2="3" />
              <line x1="12" y1="21" x2="12" y2="23" />
              <line x1="4.22" y1="4.22" x2="5.64" y2="5.64" />
              <line x1="18.36" y1="18.36" x2="19.78" y2="19.78" />
              <line x1="1" y1="12" x2="3" y2="12" />
              <line x1="21" y1="12" x2="23" y2="12" />
            </svg>
          </div>
          <div>
            <h3 className="font-display text-base font-semibold text-ink">主题外观</h3>
            <p className="text-xs text-ink-soft mt-0.5">即将推出更多主题</p>
          </div>
        </div>
        <div className="flex gap-2">
          <button
            disabled
            className="px-4 py-2 rounded-xl text-sm font-semibold cursor-not-allowed text-white"
            style={{
              background: '#4f46e5',
              border: '1px solid rgba(79, 70, 229, 0.4)',
              boxShadow: '0 4px 14px rgba(79, 70, 229, 0.18)',
            }}
          >
            浅色玻璃（当前）
          </button>
          <button
            disabled
            className="px-4 py-2 rounded-xl text-sm font-medium cursor-not-allowed"
            style={{
              background: 'rgba(255, 255, 255, 0.55)',
              border: '1px solid rgba(255, 255, 255, 0.8)',
              color: '#94a3b8',
            }}
          >
            深色（敬请期待）
          </button>
        </div>
      </div>

      {/* 关于 */}
      <div className="glass-panel p-6 animate-fade-in-up" style={{ animationDelay: '180ms' }}>
        <h3 className="font-display text-base font-semibold text-ink mb-3">关于 ZakTodo</h3>
        <div className="space-y-1.5 text-sm text-ink-soft">
          <p>一款多端互通的待办事项管理软件</p>
          <p>支持 Web 端、安卓端，数据云端同步</p>
          <p className="text-ink-faint text-xs pt-2 flex items-center gap-2">
            <span
              className="inline-block w-1.5 h-1.5 rounded-full"
              style={{ background: '#4f46e5' }}
            />
            浅色玻璃拟态 · React + Vite + Tailwind CSS · Fraunces & Plus Jakarta Sans
          </p>
        </div>
      </div>
    </div>
  );
}

export default SettingsPage;
