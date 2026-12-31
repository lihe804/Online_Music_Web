# Sound Emotion 接口文档 v1

> API Base Path：`/api/v1`  
> 内容规模：约 10 首人工策划作品  
> 认证方式：服务端 Session + Cookie  
> 数据格式：JSON；请求与响应默认使用 UTF-8  
> 文档状态：已实现并完成前后端联调（Spring Boot 3.5.9 + Spring Security + MyBatis）

## 1. 设计原则

- 接口只服务作品展示、播放、登录和评论，不提供公开上传或复杂后台 API。
- 作品列表一次返回全部已发布作品，首版不分页。
- 评论采用游标分页，避免新增评论造成页码错位。
- 音频和封面通过 URL 由静态资源服务/CDN 提供，API 不转发音频流。
- 时间使用 ISO 8601 UTC 格式，例如 `2026-12-27T08:30:00Z`。
- ID 在 JSON 中使用字符串，避免不同前端对长整数的精度问题。
- 所有输入在服务端重新校验，前端校验只用于改善体验。

## 2. 通用约定

### 2.1 Content-Type

JSON 请求：

`Content-Type: application/json`

`204 No Content` 响应不包含响应体。

### 2.2 成功响应

单个资源：

```json
{
  "data": {
    "id": "01JEXAMPLE",
    "displayName": "听众"
  }
}
```

列表及分页：

```json
{
  "data": [],
  "meta": {
    "nextCursor": null,
    "hasMore": false
  }
}
```

无分页列表可以省略 `meta`，或仅返回 `total` 等必要信息。

### 2.3 错误响应

```json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "提交内容未通过校验",
    "details": [
      {
        "field": "content",
        "message": "评论长度必须为 1–500 个字符"
      }
    ]
  },
  "requestId": "req_01JEXAMPLE"
}
```

`message` 用于开发诊断和通用提示；前端应根据 `code` 和字段错误提供稳定、友好的用户文案。生产环境不得返回堆栈、SQL 或内部路径。

### 2.4 状态码与错误码

| HTTP | 场景 | 常见错误码 |
| --- | --- | --- |
| 400 | 参数或请求体校验失败 | `VALIDATION_ERROR`、`INVALID_CURSOR` |
| 401 | 未登录、登录凭证错误或会话失效 | `UNAUTHORIZED`、`INVALID_CREDENTIALS` |
| 403 | 已登录但无权操作，或 CSRF 校验失败 | `FORBIDDEN`、`CSRF_INVALID` |
| 404 | 作品或评论不存在 | `TRACK_NOT_FOUND`、`COMMENT_NOT_FOUND` |
| 409 | 邮箱已注册或资源状态冲突 | `EMAIL_ALREADY_EXISTS` |
| 413 | 请求体过大 | `PAYLOAD_TOO_LARGE` |
| 415 | Content-Type 不支持 | `UNSUPPORTED_MEDIA_TYPE` |
| 429 | 请求过于频繁 | `RATE_LIMITED` |
| 500 | 未预期服务端错误 | `INTERNAL_ERROR` |

`429` 响应应包含 `Retry-After` 响应头，单位为秒。

## 3. 认证与安全

### 3.1 Session Cookie

登录成功后，服务端创建会话并设置 Cookie：

- 名称：`SOUND_EMOTION_SESSION`（可通过 `server.servlet.session.cookie.name` 调整）。
- `HttpOnly`：开启，前端 JavaScript 不读取会话值。
- `Secure`：生产 HTTPS 环境通过 `SESSION_COOKIE_SECURE=true` 开启。
- `SameSite=Lax`：默认；生产前后端保持同源。
- 会话默认有效期 7 天（`server.servlet.session.timeout`），不在接口中返回密码或会话密钥。

登录成功后轮换 Session ID，降低会话固定攻击风险。

### 3.2 CSRF

使用 Cookie 会话时，所有 `POST`、`DELETE` 等修改请求需要 CSRF 防护：

1. 客户端先请求 `GET /auth/me` 或其他约定 GET 接口。
2. 服务端通过非 HttpOnly 的 `XSRF-TOKEN` Cookie 提供令牌。
3. 客户端在修改请求中携带 `X-XSRF-TOKEN` 请求头。
4. 服务端同时校验 Origin/Referer，生产环境不开放任意跨域写操作。

具体令牌生成与旋转由 Spring Security 配置实现，前端不得自行生成。当前实现使用 `CookieCsrfTokenRepository`：`XSRF-TOKEN` Cookie 为非 HttpOnly、`SameSite=Lax`，客户端在修改请求中携带同名 Cookie 值到 `X-XSRF-TOKEN` 请求头即可（前端 `src/api/client.ts` 已自动处理）。`GET /api/v1/auth/me` 会确保下发该 Cookie。

此外：
- 修改请求会校验 `Origin`（无 `Origin` 时回退校验 `Referer`），允许来源由 `CORS_ALLOWED_ORIGINS` 配置，后端自身同源始终允许。
- 登录与注册默认每个 IP 每 60 秒最多 20 次，发表评论默认每用户每 60 秒最多 30 次；触发后返回 `429 RATE_LIMITED` 与 `Retry-After`。
- 默认 JSON 请求体上限为 64 KiB，超过返回 `413 PAYLOAD_TOO_LARGE`。

### 3.3 角色

- `USER`：发表和删除自己的评论。
- `ADMIN`：删除任意评论，用于内容治理。

注册接口只创建 `USER`，不能通过请求字段提升角色。

## 4. 数据模型

### 4.1 User

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | string | 用户 ID |
| email | string? | 仅当前用户本人接口返回；评论公开用户信息不返回 |
| displayName | string | 展示昵称，2–24 个字符 |
| avatarUrl | string/null | 首版可为空，前端显示首字母占位 |
| role | string | `USER` 或 `ADMIN`，仅 `/auth/me` 需要返回 |
| createdAt | string? | 仅当前用户本人接口需要返回 |

### 4.2 TrackSummary

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | string | 稳定作品 ID |
| slug | string | 详情与分享使用的稳定字符串 |
| title | string | 作品名 |
| subtitle | string/null | 副标题、原曲名或版本信息（前端原曲名行读取此字段） |
| instrumental | boolean | 是否纯音乐：`true` 时不抓取也不存储歌词，前端直接显示“纯音乐 · 请欣赏” |
| artist | object | 至少包含 `id`、`name`；首版不开放音乐人接口 |
| album | string/null | 专辑名称 |
| coverUrl | string | 高清封面地址 |
| audioUrl | string | 可公开试听的音频地址 |
| duration | integer | 秒数，由可信音频元数据生成 |
| releaseYear | integer/null | 发行年份（只知道年份、不知道具体月日时返回年份，`releaseDate` 保持 `null`） |
| genres | string[] | 风格标签 |
| moods | string[] | 情绪或场景标签 |
| featuredOrder | integer | 人工策划顺序，从 1 开始 |
| visual | object | 局部主题色和可视化类型 |
| commentCount | integer | 当前可见评论数 |
| description | string | 作品简介 |

### 4.3 TrackDetail

在 `TrackSummary` 基础上增加：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| statement | string/null | 创作阐述或策展说明 |
| credits | object[] | 制作人员，包含 `role`、`name` |
| releaseDate | string/null | `YYYY-MM-DD`；只知道年份时为 `null` |
| waveformPeaks | number[]/null | 0–1 的归一化波形，建议 120 个点 |
| publishedAt | string | 发布时间 |

### 4.4 VisualTheme

```json
{
  "accentColor": "#7C5CFF",
  "secondaryColor": "#55D6BE",
  "surfaceColor": "#151321",
  "effect": "waves"
}
```

- 颜色使用 `#RRGGBB`。
- `effect` 首版枚举：`waves`、`spectrum`、`orbit`、`particles`。
- 主题色只影响作品主视觉和可视化，不随意改变全站导航与正文颜色。
- 无音频可视化时仍可使用静态封面展示。

### 4.5 Comment

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | string | 评论 ID |
| trackId | string | 所属作品 ID |
| content | string | 纯文本，1–500 个字符 |
| author | object | 仅包含 `id`、`displayName`、`avatarUrl` |
| createdAt | string | 发布时间 |
| canDelete | boolean | 当前请求用户是否可删除；访客固定为 false |

首版没有 `parentId`、回复数和点赞数。

## 5. 首页与作品接口

### 5.1 获取首页策展内容

`GET /home`

权限：公开。

用途：一次返回首屏文案与人工排序的主推作品，避免首页连续请求多个接口。

响应 `200 OK`：

```json
{
  "data": {
    "hero": {
      "eyebrow": "SOUND EMOTION · MUSIC IN FOCUS",
      "title": "此刻 只听这一首",
      "description": "从熟悉的旋律到没听过的声音，按自己的节奏选一首。"
    },
    "tracks": [
      {
        "id": "trk_001",
        "slug": "neon-rain",
        "title": "Neon Rain",
        "subtitle": null,
        "artist": {
          "id": "art_001",
          "name": "Sound Emotion Studio"
        },
        "album": "Inner Landscape",
        "coverUrl": "/media/covers/neon-rain.webp",
        "audioUrl": "/media/audio/neon-rain.mp3",
        "duration": 213,
        "releaseYear": 2026,
        "genres": ["Electronic"],
        "moods": ["Night", "Rain"],
        "featuredOrder": 1,
        "visual": {
          "accentColor": "#7C5CFF",
          "secondaryColor": "#55D6BE",
          "surfaceColor": "#151321",
          "effect": "waves"
        },
        "commentCount": 0,
        "description": "一段关于城市夜雨与霓虹倒影的电子音乐习作。"
      }
    ],
    "totalTracks": 10
  }
}
```

约定：只返回已发布作品，按 `featuredOrder` 升序；首版无筛选和分页参数。

### 5.2 获取全部作品

`GET /tracks`

权限：公开。

用途：全部作品网格和前端风格/情绪筛选。

响应 `200 OK`：`data` 为 `TrackSummary[]`，`meta.total` 为作品总数。

```json
{
  "data": [],
  "meta": {
    "total": 10
  }
}
```

首版不接收 `page`、`size`、`keyword`。约 10 首作品由前端一次加载并本地筛选。

### 5.3 获取作品详情

`GET /tracks/{slug}`

权限：公开。

路径参数：

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| slug | string | 作品稳定 slug，例如 `neon-rain` |

响应 `200 OK`：

```json
{
  "data": {
    "id": "trk_001",
    "slug": "neon-rain",
    "title": "Neon Rain",
    "subtitle": null,
    "artist": {
      "id": "art_001",
      "name": "Sound Emotion Studio"
    },
    "album": "Inner Landscape",
    "coverUrl": "/media/covers/neon-rain.webp",
    "audioUrl": "/media/audio/neon-rain.mp3",
    "duration": 213,
    "releaseYear": 2026,
    "genres": ["Electronic"],
    "moods": ["Night", "Rain"],
    "featuredOrder": 1,
    "visual": {
      "accentColor": "#7C5CFF",
      "secondaryColor": "#55D6BE",
      "surfaceColor": "#151321",
      "effect": "waves"
    },
    "commentCount": 2,
    "description": "一段关于城市夜雨与霓虹倒影的电子音乐习作。",
    "statement": "通过合成器琶音、低频脉冲与空间混响表现雨夜中的移动感。",
    "credits": [
      {
        "role": "Composer",
        "name": "Sound Emotion Studio"
      }
    ],
    "releaseDate": "2026-12-27",
    "waveformPeaks": [0.08, 0.21, 0.36, 0.18],
    "publishedAt": "2026-12-27T08:00:00Z"
  }
}
```

错误：不存在或未发布返回 `404 TRACK_NOT_FOUND`，不向访客区分“草稿”和“不存在”。

### 5.4 获取作品歌词

`GET /tracks/{slug}/lyric`

权限：公开。

路径参数：

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| slug | string | 作品稳定 slug，例如 `lemon` |

数据来源：人声歌曲的 LRC 原文与可选中文翻译存放在后端 `src/main/resources/seed/lyrics/{slug}.lrc`（翻译为 `{slug}.zh.lrc`），启动时入库到数据库 `tracks` 表，由后端解析 LRC 时间轴并按时间差（≤150ms）配对中文翻译后统一返回，前端不写死歌词。纯音乐不抓取也不保存歌词。

字段说明：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| slug | string | 作品 slug |
| instrumental | boolean | 是否纯音乐 |
| synced | boolean | 是否带时间轴（逐行 `timeMs` 非空） |
| lines | object[] | 歌词行列表；纯音乐固定为 `[]` |
| lines[].timeMs | integer/null | 该行起始时间（毫秒），用于同步高亮；无时间轴时为 `null` |
| lines[].text | string | 原文歌词；纯音乐间隔空白行可能为 `""`，用于间隔期推进高亮 |
| lines[].translation | string | 中文翻译；没有对应翻译时省略该字段 |

人声歌曲响应 `200 OK` 示例：

```json
{
  "data": {
    "slug": "lemon",
    "instrumental": false,
    "synced": true,
    "lines": [
      {
        "timeMs": 851,
        "text": "夢ならばどれほどよかったでしょう",
        "translation": "如果这一切都是梦境该有多好"
      }
    ]
  }
}
```

纯音乐响应 `200 OK` 示例（前端据此直接显示“纯音乐 · 请欣赏”）：

```json
{
  "data": {
    "slug": "komorebi",
    "instrumental": true,
    "synced": false,
    "lines": []
  }
}
```

错误：作品不存在或未发布返回 `404 TRACK_NOT_FOUND`。

## 6. 认证接口

### 6.1 注册并自动登录

`POST /auth/register`

权限：公开。需要 CSRF 防护。

请求体：

| 字段 | 类型 | 规则 |
| --- | --- | --- |
| email | string | 合法邮箱，最长 254 字符，规范化后唯一 |
| displayName | string | 去除首尾空白后 2–24 字符 |
| password | string | 8–64 字符，不明文记录或返回 |

```json
{
  "email": "listener@example.com",
  "displayName": "夜航听众",
  "password": "example-password"
}
```

响应 `201 Created`：创建 `USER` 并建立会话，返回当前用户。

```json
{
  "data": {
    "id": "usr_001",
    "email": "listener@example.com",
    "displayName": "夜航听众",
    "avatarUrl": null,
    "role": "USER",
    "createdAt": "2026-12-27T08:30:00Z"
  }
}
```

错误：邮箱冲突 `409 EMAIL_ALREADY_EXISTS`；字段错误 `400 VALIDATION_ERROR`；限流 `429 RATE_LIMITED`。

### 6.2 登录

`POST /auth/login`

权限：公开。需要 CSRF 防护。

请求体：

```json
{
  "email": "listener@example.com",
  "password": "example-password"
}
```

响应 `200 OK`：建立会话并返回当前用户，结构同注册成功响应。

失败时统一返回 `401 INVALID_CREDENTIALS`，提示邮箱或密码错误，不泄露邮箱是否已注册。

### 6.3 退出登录

`POST /auth/logout`

权限：登录或会话已失效的客户端均可调用。需要 CSRF 防护。

行为：使当前会话失效并清理会话 Cookie；接口保持幂等。

响应：`204 No Content`。

### 6.4 获取当前用户

`GET /auth/me`

权限：公开，用于页面启动时恢复登录状态并获取 CSRF Cookie。

已登录响应 `200 OK`：

```json
{
  "data": {
    "authenticated": true,
    "user": {
      "id": "usr_001",
      "email": "listener@example.com",
      "displayName": "夜航听众",
      "avatarUrl": null,
      "role": "USER",
      "createdAt": "2026-12-27T08:30:00Z"
    }
  }
}
```

未登录响应同样为 `200 OK`：

```json
{
  "data": {
    "authenticated": false,
    "user": null
  }
}
```

## 7. 评论接口

### 7.1 获取作品评论

`GET /tracks/{trackId}/comments?cursor={cursor}&limit={limit}`

权限：公开。

路径参数：`trackId` 为作品 ID，不是 slug。这样评论资源与稳定内部 ID 关联，作品 slug 调整不影响数据关系。

查询参数：

| 参数 | 必填 | 规则 |
| --- | --- | --- |
| cursor | 否 | 上一页返回的不透明游标；首页不传 |
| limit | 否 | 默认 20，范围 1–50 |

排序：`createdAt DESC, id DESC`，保证稳定游标分页。

响应 `200 OK`：

```json
{
  "data": [
    {
      "id": "cmt_001",
      "trackId": "trk_001",
      "content": "封面和低频脉冲的雨夜氛围很统一。",
      "author": {
        "id": "usr_001",
        "displayName": "夜航听众",
        "avatarUrl": null
      },
      "createdAt": "2026-12-27T09:00:00Z",
      "canDelete": true
    }
  ],
  "meta": {
    "nextCursor": "opaque-cursor",
    "hasMore": true
  }
}
```

错误：游标无效 `400 INVALID_CURSOR`；作品不存在 `404 TRACK_NOT_FOUND`。

### 7.2 发表评论

`POST /tracks/{trackId}/comments`

权限：`USER` 或 `ADMIN`。需要 CSRF 防护。

请求体：

```json
{
  "content": "封面和低频脉冲的雨夜氛围很统一。"
}
```

规则：

- 去除首尾空白后为 1–500 个字符。
- 只接受纯文本，不解析 HTML、Markdown 或脚本。
- 服务端重新确认作品存在且已发布。
- 评论创建后更新作品可见评论数。

响应 `201 Created`：返回完整 `Comment`，其中作者本人 `canDelete=true`。

错误：

- 未登录：`401 UNAUTHORIZED`。
- 内容无效：`400 VALIDATION_ERROR`。
- 作品不存在：`404 TRACK_NOT_FOUND`。
- 触发限流：`429 RATE_LIMITED` + `Retry-After`。

### 7.3 删除评论

`DELETE /comments/{commentId}`

权限：评论作者本人或 `ADMIN`。需要 CSRF 防护。

行为：删除后评论不再出现在公开列表，作品评论数同步减少。首版无回复关系，可采用硬删除；如后续增加审计需求再调整存储策略。

响应：`204 No Content`。

错误：

- 未登录：`401 UNAUTHORIZED`。
- 非本人且非管理员：`403 FORBIDDEN`。
- 评论不存在：`404 COMMENT_NOT_FOUND`。

重复删除已由他人移除的评论可返回 404，前端应同步移除本地条目，不将其视为严重错误。

## 8. 静态媒体与播放约定

### 8.1 音频

- `audioUrl` 可直接交给浏览器 Audio 元素。后端默认输出 `/media/audio/{URL 编码文件名}`，封面输出 `/media/covers/{URL 编码文件名}`。
- 媒体来源由 `app.media.provider` 控制：默认 `local` 从项目 `frontend/music/` 目录（或 `MEDIA_AUDIO_DIR`、`MEDIA_COVER_DIR` 指定目录）提供静态媒体；设为 `oss` 时由后端从私有阿里云 OSS Bucket（对象前缀默认 `sound-emotion`）读取并流式转发，保持 Bucket 私有与同源播放。两种模式均支持正确 MIME、ETag/7 天缓存、HTTP Range `206 Partial Content`（非法/越界 Range 返回 `416`）。也可通过 `MEDIA_PUBLIC_BASE_URL` 配置外部公开 CDN 前缀。
- 首版可提供 MP3/AAC 等兼容格式，后续再增加多码率。
- 默认只加载元数据，用户明确点击后播放。
- 不设计 `POST /play` 或播放量接口，首版不展示不可信的播放统计。

### 8.2 封面

- 列表与轮播使用合适尺寸的 WebP/AVIF，保留高清原图用于详情。
- 图片服务必须允许同源或正确 CORS 使用；如果 Canvas 需要读取封面像素，资源响应必须具备适当 CORS 头。
- 封面 URL 失效时前端显示稳定占位图，不影响播放和评论。

## 9. 前端调用流程

### 启动

1. 请求 `/tracks` 获取曲库，并并行请求 `/auth/me` 恢复会话（首页首屏策展文案使用 `/home` 时也可并行请求 `/home`）。
2. 建立作品列表与当前用户状态。
3. 用户点击播放后再创建或恢复音频播放，不自动出声。

### 打开作品详情

1. 根据 slug 请求 `/tracks/{slug}`。
2. 同时请求第一页评论。
3. 若作品已在首页缓存，可先展示缓存摘要，再用详情响应补全。
4. 不为了打开详情而停止当前音乐。

### 发表评论

1. 未登录时打开登录弹层并保留当前页面与播放状态。
2. 登录成功后恢复原评论草稿，由用户再次确认提交。
3. 发表成功后将新评论插入列表顶部，并更新本地评论数。
4. 失败时保留草稿，显示可理解错误。

## 10. 非功能要求

- 首页与作品接口正常网络下目标响应时间：服务端处理尽量控制在 200ms 内，不含大型媒体下载。
- 所有列表只输出公开字段，用户邮箱不得出现在评论和作品接口中。
- 密码哈希、登录失败提示、CSRF、Origin 校验、XSS 防护与限流属于首版验收范围。
- 数据库异常不得暴露内部实现；记录 `requestId` 便于排查。
- 生产环境只开放必要跨域来源，优先同源部署。
- 评论创建、删除和计数更新需要在同一业务事务中处理，避免计数明显不一致。

## 11. 首版接口清单

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| GET | `/api/v1/home` | 公开 | 首页策展内容 |
| GET | `/api/v1/tracks` | 公开 | 全部约 10 首作品 |
| GET | `/api/v1/tracks/{slug}` | 公开 | 作品详情 |
| GET | `/api/v1/tracks/{slug}/lyric` | 公开 | 作品歌词（含纯音乐标记） |
| POST | `/api/v1/auth/register` | 公开 + CSRF | 注册并登录 |
| POST | `/api/v1/auth/login` | 公开 + CSRF | 登录 |
| POST | `/api/v1/auth/logout` | 会话 + CSRF | 退出，幂等 |
| GET | `/api/v1/auth/me` | 公开 | 恢复会话与当前用户 |
| GET | `/api/v1/tracks/{trackId}/comments` | 公开 | 评论游标分页 |
| POST | `/api/v1/tracks/{trackId}/comments` | 登录 + CSRF | 发表评论 |
| DELETE | `/api/v1/comments/{commentId}` | 本人/管理员 + CSRF | 删除评论 |

以上 11 个接口构成当前版本完整闭环（原 10 个业务接口 + 歌词统一查询接口）。其余收藏、回复、点赞、上传、作品管理和推荐接口均不在当前版本承诺范围内。

补充通用错误码：未映射路径返回 `404 NOT_FOUND`，不支持的请求方法返回 `405 METHOD_NOT_ALLOWED`，非邮箱类的并发唯一约束冲突返回 `409 RESOURCE_CONFLICT`；所有错误响应均带 `requestId`，并在 `X-Request-Id` 响应头同步返回。
