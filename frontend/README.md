# Sound Emotion Frontend

Sound Emotion（中文项目名“声绪”）的 Vue 前端工程。界面只使用英文小写字标 `sound emotion`，中文名不额外占据视觉位置。

## 当前状态

前端第一版与视觉精修已完成，可以独立启动。当前不依赖后端服务：

- 音乐与封面来自 `frontend/music/`。
- 播放使用真实本地 MP3。
- 登录和评论是浏览器 localStorage 演示，不是真实账户系统。
- 后续通过 `backend/API_REFERENCE.md` 接入 Java 服务。

## 环境

- Node.js 22.12 或更高版本
- npm 10 或兼容版本
- Vue 3 + TypeScript + Vite
- Pinia + Vue Router
- Lucide 图标

## 启动

在仓库根目录执行：

```powershell
Set-Location frontend
npm install
npm run dev
```

也可以在本目录执行：

```powershell
npm install
npm run dev
```

预览地址：`http://127.0.0.1:5173`。

## 检查与构建

```powershell
npm run typecheck
npm run build
npm run preview
```

生产文件输出到 `frontend/dist/`。Vite 将 `music/` 作为静态素材目录，构建时复制到站点根路径。

## 播放与动态效果

- HTMLAudioElement 负责真实播放与连续切歌。
- Media Session 提供系统媒体信息。
- Web Audio Analyser 提供频谱和音频强度。
- 首页封面光晕、播放器氛围光和播放指示由真实音频强度驱动，不使用随机假频谱。
- 沉浸模式使用 Canvas 绘制频谱，并让封面与背景随声音轻微变化。
- 暂停后停止音频强度计算，动态效果回落。
- `prefers-reduced-motion` 下关闭非必要的音频驱动位移和光晕。

## 目录

```text
frontend/
├─ music/                  # 10 首 MP3 与 10 张封面
├─ src/
│  ├─ assets/              # 全局设计 Token 与基础样式
│  ├─ components/
│  │  ├─ carousel/         # 3D 封面轮播与音频联动
│  │  ├─ layout/           # 侧栏与移动端导航
│  │  ├─ music/            # 歌曲卡片与评论
│  │  ├─ player/           # 底部播放器与沉浸模式
│  │  └─ ui/               # 搜索与登录弹层
│  ├─ data/                # 歌曲资料与媒体路径
│  ├─ router/              # 路由与页面标题
│  ├─ stores/              # 播放、界面、用户与评论状态
│  ├─ types/               # TypeScript 类型
│  └─ views/               # 首页、音乐、详情与音乐情绪科普
├─ index.html
├─ package.json
├─ tsconfig.json
└─ vite.config.ts
```

不要修改原始 MP3 或音频标签。新增歌曲时同时更新 `src/data/tracks.ts` 与素材来源文档。
