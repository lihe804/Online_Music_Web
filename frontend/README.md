# Sound Emotion Frontend

Sound Emotion（中文项目名“声绪”）的 Vue 前端工程。界面只使用英文小写字标 `sound emotion`，中文名不额外占据视觉位置。

## 当前状态

前端第一版与视觉精修已完成，登录与评论已接入 Java 后端真实接口：

- 歌曲列表、详情、封面与音频地址均来自后端 `GET /api/v1/tracks` 和 `GET /api/v1/tracks/{slug}`（`src/api/tracks.ts` + `stores/catalog.ts`），不再在前端源码写死歌曲列表。
- 歌词由后端统一接口 `GET /api/v1/tracks/{slug}/lyric` 提供（`src/api/lyrics.ts` + `stores/lyrics.ts`）：人声歌曲在沉浸模式右侧面板按播放进度滚动高亮、点击跳转并展示中文翻译（若有）；纯音乐（`instrumental=true`）无需请求歌词接口，歌词区直接显示提示“纯音乐 · 请欣赏”。
- 音频默认通过接口返回的 `/media/audio/...` 经 Vite 代理从后端加载（底层媒体文件仍来自 `frontend/music/`），支持拖动进度播放。
- 登录、注册、退出、会话恢复通过 `/api/v1/auth/**` 调用后端（Session + HttpOnly Cookie + CSRF）。
- 评论查询、分页加载、发表与本人删除通过 `/api/v1/tracks/{trackId}/comments` 和 `/api/v1/comments/{id}` 调用后端。
- Vite 开发服务器将 `/api` 与 `/media` 代理到 `http://127.0.0.1:8080`（可用 `VITE_BACKEND_TARGET` 环境变量覆盖）；浏览歌曲和播放需要先启动后端，后端暂不可用时页面会显示加载/异常提示并提供重新加载按钮。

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
│  ├─ api/                 # 带 CSRF 的 fetch 客户端与统一错误文案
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

不要修改原始 MP3 或音频标签。新增歌曲时在后端 `backend/src/main/resources/seed/tracks.json` 登记元数据与 `instrumental` 标记，把人声歌曲 LRC 放到 `backend/src/main/resources/seed/lyrics/{slug}.lrc`，并将音频与封面放入 `frontend/music/`（后端启动时会按配置同步到本地媒体目录或 OSS）后重启后端即可；前端曲库、封面、音频和歌词全部从后端接口拉取。
