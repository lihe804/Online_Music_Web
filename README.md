# Sound Emotion · 声绪

Sound Emotion 是一个以十首本地音乐为内容的在线音乐展示网站，包含完整播放、3D 封面轮播、歌曲详情、音乐与情绪视觉散文及科普，以及登录评论演示。中文项目名为“声绪”，界面字标保持英文小写 `sound emotion`，不额外突出中文。

美术方向为 **内在风景 · Inner Landscape**：以音乐与情绪为核心，融合石墨色空间、画廊级留白、抽象绘画、自然材质、精确网格与克制的动态效果。

## 仓库结构

```text
Online_Music_Web/
├─ frontend/                 # 独立 Vue 前端工程
│  ├─ music/                 # 10 首 MP3 与 10 张封面
│  ├─ src/                   # Vue、TypeScript、样式与播放逻辑
│  ├─ README.md              # 前端启动和工程说明
│  ├─ package.json
│  └─ vite.config.ts
├─ backend/                  # 独立 Java 后端目录
│  ├─ API_REFERENCE.md       # 可见的完整接口文档
│  └─ README.md              # JDK 17、认证约定与实施顺序
├─ docs/                     # 共享产品、美术、素材与验收资料
├─ .gitignore
└─ README.md
```

**当前状态：前端可运行，后端只有文档，尚未初始化 Java 源码。**

## 启动前端

环境要求：Node.js 22.12 或更高版本，npm 10 或兼容版本。

在仓库根目录执行：

```powershell
Set-Location frontend
npm install
npm run dev
```

预览地址：`http://127.0.0.1:5173`。

在 `frontend` 目录执行类型检查与生产构建：

```powershell
npm run typecheck
npm run build
```

生产文件生成在 `frontend/dist/`。更完整的说明见 [frontend/README.md](frontend/README.md)。

## 已实现体验

- 点击、方向键和手机滑动控制 3D 封面轮播。
- 真实 MP3 播放、进度、音量、静音、切歌与自动连播。
- 跨路由连续播放和 Media Session 系统媒体信息。
- Web Audio Analyser 驱动的真实频谱和音频强度。
- 封面光晕、播放器氛围光与播放指示随真实声音变化，暂停后回落。
- 全屏沉浸播放、歌曲情绪标签和 Canvas 频谱。
- 歌曲搜索、风格筛选、详情与相关推荐。
- 音乐期待、自传体记忆、音乐战栗等科普内容。
- 本地演示登录、评论发布与本人评论删除。
- 桌面与手机布局，以及 `prefers-reduced-motion` 降级。

登录和评论目前不发送网络请求，只保存在当前浏览器中，不是真实账户系统。

## 后端

后端计划使用 **JDK 17 + Spring Boot 3.x + Maven**，认证采用服务端 Session、HttpOnly Cookie 与 CSRF 防护。

- [后端 README](backend/README.md)：当前状态、技术约束、实施顺序与安全底线。
- [接口文档 v1](backend/API_REFERENCE.md)：首页、歌曲、认证、评论、错误码与静态媒体约定。

当前不能在 `backend/` 中运行 Maven 或 Spring Boot，因为应用工程尚未创建。

## 共享文档

- [项目实施计划](docs/PROJECT_PLAN.md)
- [美术风格定调](docs/ART_DIRECTION.md)
- [功能规划](docs/FEATURE_PLAN.md)
- [音乐封面清单与来源](docs/COVER_SOURCES.md)
- [第一张空间轮播参考](docs/images/reference-home.png)
- [第二张 Apple Music 参考](docs/images/reference-apple-music.png)

## 验收状态

- [x] 前后端目录独立，音乐素材未丢失。
- [x] Vue 前端第一版与视觉精修完成。
- [x] 真实播放、跨页面续播与沉浸频谱已验证。
- [x] 搜索筛选、本地登录与评论演示已验证。
- [x] 桌面与 390px 手机布局已检查。
- [x] 后端目录包含 README 与完整接口文档。
- [ ] Java 后端源码与数据库持久化。
- [ ] 前后端真实 API 联调与安全测试。

未创建 Git 提交，也未推送远端。
