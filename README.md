# Sound Emotion · 声绪

Sound Emotion 是一个以十首本地音乐为内容的在线音乐展示网站，包含完整播放、3D 封面轮播、歌曲详情、音乐与情绪视觉散文及科普，以及真实邮箱登录评论。中文项目名为“声绪”，界面字标保持英文小写 `sound emotion`，不额外突出中文。

美术方向为 **内在风景 · Inner Landscape**：以音乐与情绪为核心，融合石墨色空间、画廊级留白、抽象绘画、自然材质、精确网格与克制的动态效果。

## 仓库结构

```text
Online_Music_Web/
├─ frontend/                 # 独立 Vue 3 + TypeScript 前端工程
│  ├─ music/                 # 10 首 MP3 与 10 张封面
│  ├─ src/                   # Vue、Pinia、API 客户端与播放逻辑
│  ├─ README.md              # 前端启动和工程说明
│  └─ package.json
├─ backend/                  # 独立 Spring Boot 3 后端工程
│  ├─ pom.xml                # Maven 配置（JDK 17）
│  ├─ src/                   # Java 源码、配置、种子数据与集成测试
│  ├─ API_REFERENCE.md       # 完整接口契约（v1）
│  └─ README.md              # 后端启动、MySQL 切换与安全说明
├─ docs/                     # 共享产品、美术、素材与验收资料
├─ .gitignore
└─ README.md
```

**当前状态：前端、Java 后端均已完成实现，登录、评论、曲库与歌词均已接入真实 API；默认持久化到本机 MySQL `sound_emotion`（`utf8mb4`），音频与封面由私有阿里云 OSS 后端代理播放（私有连接配置位于被 Git 忽略的 `backend/config/application-local.yml`）。**

## 本地一键联调

环境要求：JDK 17、Maven 3.9+、Node.js 22.12+、npm 10+，以及本机运行中的 MySQL 8 服务。

1. 启动后端（在 `backend/` 目录启动，默认加载 `mysql,local` profile，自动连接 MySQL 与 OSS 配置）：

   ```powershell
   Set-Location D:\code\Online_Music_Web\backend
   mvn spring-boot:run
   ```

   后端地址：`http://127.0.0.1:8080`，接口前缀 `/api/v1`。

2. 另开终端启动前端：

   ```powershell
   Set-Location D:\code\Online_Music_Web\frontend
   npm install
   npm run dev
   ```

   浏览器访问 `http://127.0.0.1:5173`。Vite 会把 `/api` 和 `/media` 代理到后端。

在 `frontend` 目录执行类型检查与生产构建：

```powershell
npm run typecheck
npm run build
```

在 `backend` 目录执行后端测试：

```powershell
mvn clean test
```

## 已实现体验

- 点击、方向键和手机滑动控制 3D 封面轮播。
- 曲库与播放器队列来自后端 `/api/v1/tracks`，歌曲详情按需请求 `/api/v1/tracks/{slug}`，歌词按需请求 `/api/v1/tracks/{slug}/lyric`，均不写死在前端源码。
- 歌词与纯音乐：人声歌曲展示后端返回的同步滚动 LRC 歌词（`lemon`、`kokoronashi` 附中文翻译，点击歌词可跳转播放位置）；6 首纯音乐不抓歌词，歌词区直接显示“纯音乐 · 请欣赏”。
- 真实 MP3 播放、进度、音量、静音、切歌与自动连播（音频由后端 `/media/audio` 提供并支持 Range；支持本地目录或私有阿里云 OSS 代理模式，当前本机配置已接 OSS 私有桶 `online-music-web`）。
- 跨路由连续播放和 Media Session 系统媒体信息。
- Web Audio Analyser 驱动的真实频谱和音频强度。
- 封面光晕、播放器氛围光与播放指示随真实声音变化，暂停后回落。
- 全屏沉浸播放、歌曲情绪标签和 Canvas 频谱。
- 歌曲搜索、风格筛选、详情与相关推荐。
- 音乐期待、自传体记忆、音乐战栗等科普内容。
- 服务端邮箱注册登录（BCrypt 密码哈希、HttpOnly Session Cookie、Session ID 轮换、CSRF 与 Origin 防护）。
- 服务端评论游标分页、发表、本人删除与管理员治理，评论计数事务同步。
- 桌面与手机布局，以及 `prefers-reduced-motion` 降级。

## 文档入口

- [后端 README](backend/README.md)：启动方式、H2/MySQL 配置、媒体目录、管理员引导与环境变量。
- [接口文档 v1](backend/API_REFERENCE.md)：全部 11 个接口的请求、响应、错误码、CSRF 与媒体约定。
- [前端 README](frontend/README.md)：前端结构、启动与构建。
- [项目实施计划](docs/PROJECT_PLAN.md)
- [美术风格定调](docs/ART_DIRECTION.md)
- [功能规划](docs/FEATURE_PLAN.md)
- [音乐封面清单与来源](docs/COVER_SOURCES.md)

## 验收状态

- [x] 前后端目录独立，音乐素材未丢失。
- [x] Vue 前端第一版与视觉精修完成。
- [x] 真实播放、跨页面续播与沉浸频谱已验证。
- [x] 搜索筛选、真实注册登录与评论持久化已实现。
- [x] 桌面与 390px 手机布局已检查。
- [x] Java 后端 11 个接口（含歌词接口）源码与 MySQL 持久化完成（H2 旧账号与评论已迁移，重启数据保留）。
- [x] 前后端真实 API 联调、OSS 媒体播放与 Range、歌词滚动与纯音乐提示、安全测试（13 个测试 + 真实进程 E2E）已通过。

仓库变更保留在本地工作区，未自动创建 Git 提交或推送远端。
