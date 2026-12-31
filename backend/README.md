# Sound Emotion Backend

Sound Emotion（中文项目名“声绪”）的 Java 后端服务。接口契约见 [API_REFERENCE.md](API_REFERENCE.md)，Base Path 为 `/api/v1`。

## 当前状态

后端首版 **已完成实现并与前端联调**，覆盖接口文档中的全部 11 个接口：

- 首页策展内容 `/home`、作品列表 `/tracks`、作品详情 `/tracks/{slug}`、作品歌词 `/tracks/{slug}/lyric`。
- 邮箱注册并自动登录、登录、退出、当前用户 `/auth/me`。
- 评论游标分页查询、发表、本人删除与管理员治理，评论计数在同一事务内同步更新。
- 前端 `stores/user.ts` 与 `stores/comments.ts` 已替换原 localStorage 演示，启动时会话自动恢复，登录与评论操作不会中断音乐播放。
- 前端曲库不再写死在源码中：列表通过 `GET /tracks` 获取，歌曲详情页通过 `GET /tracks/{slug}` 获取，播放器队列、封面与音频地址均使用接口返回的数据（`audioUrl` 默认指向后端 `/media/audio/**`，支持 HTTP Range 拖动进度）。
- 歌词由后端统一存储和下发：人声歌曲的 LRC 种子存放在 `src/main/resources/seed/lyrics/`，启动时同步进数据库 `tracks` 表（`lyrics` / `lyric_translation` 列），`LrcParser` 解析时间轴并配对中文翻译；纯音乐标记 `instrumental=true`，不存歌词，接口返回空 `lines`，前端沉浸播放页显示“纯音乐 · 请欣赏”。
- 后端提供持久化滚动文件日志（默认 `./logs/sound-emotion.log`），控制台与文件日志均带 `requestId`。

## 技术栈

| 项目 | 实现 |
| --- | --- |
| 运行环境 | JDK 17 |
| 框架 | Spring Boot 3.5.9、Spring Web、Spring Validation |
| 构建 | Maven 3.9+ |
| 持久化 | MyBatis（mybatis-spring-boot-starter 3.0.5，SQL 统一写在 `src/main/resources/mapper/*.xml`）+ HikariCP + MySQL 8 驱动；测试用内存 H2（`MODE=MySQL`） |
| 认证 | Spring Security + 服务端 HttpSession + BCrypt（cost=12） |
| Cookie | `SOUND_EMOTION_SESSION`（HttpOnly、SameSite=Lax、默认 7 天）；`XSRF-TOKEN`（非 HttpOnly、SameSite=Lax） |
| CSRF / Origin | Cookie CSRF + `X-XSRF-TOKEN` 请求头 + Origin/Referer 白名单校验 |
| 安全增强 | 登录后 Session ID 轮换、登录/评论限流（429 + `Retry-After`）、请求体大小限制（413）、统一错误格式与 `requestId` |
| 测试 | JUnit 5、Spring Boot Test、MockMvc、Spring Security Test |

## 目录结构

```text
backend/
├─ pom.xml
├─ README.md
├─ API_REFERENCE.md
└─ src/
   ├─ main/
   │  ├─ java/com/soundemotion/
   │  │  ├─ SoundEmotionApplication.java  # 启动类（@SpringBootApplication + @MapperScan("com.soundemotion.dao")）
   │  │  ├─ controller/     # Web 控制层：AuthController / TrackController / CommentController / OssMediaController（@RestController）
   │  │  ├─ service/        # Service 接口层：AuthService / TrackService / CommentService / RateLimitService（面向接口编程）
   │  │  │  └─ impl/        # Service 实现层：XxxServiceImpl（接口不加 I 前缀，实现类以 Impl 结尾）
   │  │  ├─ dao/            # MyBatis 持久层接口：UserMapper / TrackMapper / CommentMapper（@Mapper，与 XML 一一对应）
   │  │  ├─ model/          # 数据模型层（阿里 DO / DTO / VO / Enum 命名规约）
   │  │  │  ├─ entity/      # 数据库映射 DO：UserDO / TrackDO / CommentDO（包名 entity，因 do 是 Java 关键字）
   │  │  │  ├─ dto/         # 入参 DTO：LoginDTO / RegisterDTO / CommentCreateDTO / CommentRowDTO（联表查询行）
   │  │  │  ├─ vo/          # 出参 VO：UserVO / TrackSummaryVO / TrackDetailVO / CommentVO / TrackLyricVO 等（独立文件）
   │  │  │  └─ enums/       # 枚举：UserRoleEnum（Enum 后缀）
   │  │  ├─ converter/      # DO 与 VO 对象转换器：TrackConverter
   │  │  ├─ config/         # 配置层：SecurityConfig / WebConfig / MediaOssConfig / *Properties / CatalogContent
   │  │  ├─ runner/         # 启动初始化：CatalogDataInitializer（CommandLineRunner，幂等同步种子与歌词）
   │  │  ├─ filter/         # Servlet 过滤器：RequestIdFilter / ApiRequestGuardFilter / CsrfCookieFilter / RateLimitFilter
   │  │  ├─ security/       # Spring Security 身份主体：AppUserPrincipal
   │  │  ├─ common/         # 通用层：exception/（ApiException、GlobalExceptionHandler、ApiErrorWriter）、result/（响应信封）
   │  │  ├─ util/           # 工具类（包名单数）：LrcParser / CursorCodec / MediaSupport
   │  │  ├─ media/          # 媒体同步组件：OssMediaSync（启动时把本地 MP3/封面上传同步至 OSS）
   │  │  └─ mybatis/typehandler/ # MyBatis 自定义 TypeHandler（时间 UTC、JSON 列表与署名序列化）
   │  └─ resources/
   │     ├─ application.yml / application-mysql.yml
   │     ├─ schema.sql      # 幂等建表 DDL（CREATE TABLE IF NOT EXISTS，启动时不丢已有数据）
   │     ├─ mapper/         # MyBatis XML SQL 映射文件：UserMapper.xml / TrackMapper.xml / CommentMapper.xml
   │     └─ seed/           # tracks.json 与 seed/lyrics/*.lrc 种子资源（只用于启动同步入库）
   └─ test/              # 13 个测试（含认证/评论/曲目/歌词集成测试、LRC 解析与 OSS 控制器单测、限流测试）
```
## 快速启动（本机默认 MySQL + OSS）

本机默认激活 `mysql,local` 两个 profile（见 `application.yml` 的 `spring.profiles.default`）：
- 数据源连接 MySQL `sound_emotion`（账号密码在已被 Git 忽略的 `backend/config/application-local.yml` 中配置）。
- 媒体使用私有阿里云 OSS 代理（同一文件中的 `app.media` 配置）。

**工作目录要求**：`application-local.yml` 物理位置在 `backend/config/`。为了让工作目录设为 `backend/` 或项目根目录 `D:\code\Online_Music_Web`（例如 IDEA 直接 Run）都能自动加载到它，仓库根目录建了一个目录联接 `config` 指向 `backend/config`（两个路径都被 `.gitignore` 忽略）。若换机器或误删了根目录的 `config` 联接，在 PowerShell 执行 `New-Item -ItemType Junction -Path D:\code\Online_Music_Web\config -Target D:\code\Online_Music_Web\backend\config` 重建即可；否则请把工作目录设为 `D:\code\Online_Music_Web\backend` 启动：

```powershell
Set-Location D:\code\Online_Music_Web\backend
mvn clean package
java -jar target\sound-emotion-backend-0.1.0.jar
```

或开发模式直接运行：

```powershell
Set-Location D:\code\Online_Music_Web\backend
mvn spring-boot:run
```

默认监听 `http://127.0.0.1:8080`，健康自检接口为 `GET http://127.0.0.1:8080/api/v1/tracks`（应返回 10 首作品）。首次启动会自动建表并把 `seed/tracks.json` 的 10 首作品与 `seed/lyrics/` 的人声歌词幂等同步入库；不会伪造初始评论。

### 临时切回本地 H2 / 本地音频（不连 MySQL 或 OSS）

OS 环境变量优先级高于 `./config/application-local.yml` 里的字面值，用标准属性名覆盖即可（`APP_MEDIA_PROVIDER` 对应 `app.media.provider`）：

```powershell
Set-Location D:\code\Online_Music_Web\backend
$env:SPRING_DATASOURCE_URL = "jdbc:h2:file:./data/sound-emotion;MODE=MySQL;DATABASE_TO_UPPER=false;NON_KEYWORDS=USER,VALUE"
$env:SPRING_DATASOURCE_USERNAME = "sa"
$env:SPRING_DATASOURCE_PASSWORD = ""
$env:SPRING_DATASOURCE_DRIVER_CLASS_NAME = "org.h2.Driver"
$env:APP_MEDIA_PROVIDER = "local"
java -jar target\sound-emotion-backend-0.1.0.jar
```

`backend/data/` 已加入 `.gitignore`，原先 H2 文件库里的 `lihe` 账号和《Lemon》评论已无损迁移到 MySQL，原 H2 文件保留未删。

### 同时启动前端联调

开发环境下 Vite 已将 `/api` 和 `/media` 代理到 `http://127.0.0.1:8080`（配置在 `frontend/vite.config.ts`），前后端同源访问，无跨域 Cookie 问题：

```powershell
# 终端 1
Set-Location D:\code\Online_Music_Web\backend
mvn spring-boot:run

# 终端 2
Set-Location D:\code\Online_Music_Web\frontend
npm run dev
```

浏览器访问 `http://127.0.0.1:5173` 即可直接注册、登录和发表评论。

## MySQL 8 配置说明（默认已启用）

本机 MySQL 8（Windows 服务名 `MySQL`，版本 8.0.34）已创建数据库 `sound_emotion`（`utf8mb4` / `utf8mb4_unicode_ci`）。后端默认激活 `mysql,local` profile：

- `application-mysql.yml` 提供 MySQL 默认连接串与 `com.mysql.cj.jdbc.Driver`；
- 本机私有文件 `backend/config/application-local.yml`（已被 Git 忽略）里写了 `spring.datasource.username` / `password` 与 OSS 密钥。修改数据库密码只需改这个文件里的 `spring.datasource.password`，改完重启后端即可；
- 也可以不改文件，直接用环境变量临时覆盖（环境变量优先级高于配置文件）：`$env:DB_PASSWORD = "..."`；
- 若在别的机器部署且没有 `backend/config/application-local.yml`，用环境变量 `DB_PASSWORD` + `SPRING_PROFILES_DEFAULT=mysql`（或在 `SPRING_PROFILES_ACTIVE=mysql` 下覆盖数据源参数）启动，避免 `local` profile 去找 `application-local.yml`。

本项目持久层为 **MyBatis**，不依赖 JPA/Hibernate 的自动建表：启动时 Spring `spring.sql.init` 执行 `classpath:schema.sql`（全部为 `CREATE TABLE IF NOT EXISTS`，幂等安全、不会清空或覆盖已有表数据），随后 `CatalogDataInitializer` 用 `DatabaseMetaData` 幂等补齐 `tracks` 表新增列并通过 `dao` 包的 Mapper 同步种子元数据与歌词（保留已有 `comment_count`）。后续如需新增列或变更字段类型，直接在 `schema.sql` 维护新库 DDL，并在 `CatalogDataInitializer` 中登记旧库补列语句；正式上线多环境部署建议再引入 Flyway 管理版本化迁移。

## 媒体存储（本地目录 / 阿里云 OSS）

接口返回的 `audioUrl` / `coverUrl` 默认均为后端同源 `/media/audio/{file}` 与 `/media/covers/{file}`，支持 HTTP `Range`（`206 Partial Content`）与 7 天缓存，播放器与 Web Audio 无需跨域处理。由 `app.media.provider`（环境变量 `MEDIA_PROVIDER`）决定实际来源：

### 1. 本地目录模式（`local`，仓库默认）

- 自动定位 `frontend/music/`，使用 Spring 静态资源处理器提供媒体。
- `MEDIA_AUDIO_DIR`、`MEDIA_COVER_DIR`：自定义本地媒体目录。
- `MEDIA_PUBLIC_BASE_URL`：可选 CDN 前缀；留空则回到同源 `/media/...`。

### 2. 阿里云 OSS 模式（`oss`）

- 支持私有 Bucket（无需开启公共读、无需配置 OSS CORS）：后端通过官方 `aliyun-sdk-oss` 读取对象并流式转发到 `/media/audio/{file}`、`/media/covers/{file}`，透传 `Range` / `Content-Range`（越界返回 `416`）、`Content-Length`、`ETag` 与 MIME。
- 对象键规则：`<keyPrefix>/audio/{audioFile}` 与 `<keyPrefix>/covers/{coverFile}`（`keyPrefix` 默认 `sound-emotion`）。
- 启动同步（`OssMediaSync`）：4 线程并发把 `frontend/music` 中种子引用的 MP3 与封面上传到 OSS；若远端对象已存在且大小与本地一致则跳过。同步在种子曲库写入后执行，失败会导致启动报错暴露问题。
- 本机配置方式：未显式指定 `SPRING_PROFILES_ACTIVE` 时，`spring.profiles.default` 默认为 `local`，会自动加载外部文件 `backend/config/application-local.yml`（从 `backend/` 启动）。该目录已在 `.gitignore` 中忽略（`/backend/config/`），AccessKey 可安全放在其中：

  ```yaml
  # backend/config/application-local.yml（不入 Git）
  app:
    media:
      provider: oss
      oss:
        endpoint: https://oss-cn-beijing.aliyuncs.com
        bucket: online-music-web
        access-key-id: "你的AccessKeyId"
        access-key-secret: "你的AccessKeySecret"
        key-prefix: sound-emotion
  ```

- 也可直接用环境变量覆盖：`MEDIA_PROVIDER=oss`、`OSS_ENDPOINT`、`OSS_BUCKET`、`OSS_KEY_PREFIX`、`OSS_ACCESS_KEY_ID` / `OSS_ACCESS_KEY_SECRET`（兼容 `ALIBABA_CLOUD_ACCESS_KEY_ID` / `ALIBABA_CLOUD_ACCESS_KEY_SECRET`）、`OSS_SECURITY_TOKEN`（STS 临时凭证可选）。
- 注意：私有 Bucket 代理模式下 `MEDIA_PUBLIC_BASE_URL` 必须留空，不要让接口返回指向私有桶的匿名直链。

## 管理员账户

注册接口永远只创建 `USER`。首个 `ADMIN` 通过环境变量在启动时引导创建（数据库中不存在该邮箱时才会创建；若邮箱已被普通用户占用，只记录警告、不自动提权）：

```powershell
$env:ADMIN_EMAIL = "admin@example.com"
$env:ADMIN_PASSWORD = "请设置至少 12 位的强密码"
$env:ADMIN_DISPLAY_NAME = "策展管理员"
mvn spring-boot:run
```

管理员登录后可删除任意用户评论（评论查询返回 `canDelete=true`，删除接口由服务端再次校验角色）。

## 日志位置与排查

后端同时输出到控制台和滚动日志文件：

- 默认文件路径：`./logs/sound-emotion.log`（在 `backend/` 目录启动时即 `backend/logs/sound-emotion.log`；`logs/` 已被 `.gitignore` 忽略）。
- 可通过环境变量 `LOG_FILE` 指定其他绝对路径。
- 滚动策略：单文件最大 10 MB、最多保留 7 天、总大小上限 100 MB。
- 日志字符集固定为 UTF-8，格式：`时间 级别 [requestId] 类名 - 消息`；业务异常响应中的 `requestId` 与 `X-Request-Id` 响应头一致，可据此在日志文件中检索单次请求。
- 注意：Spring Boot 会先打印 `Started SoundEmotionApplication` 并开放端口，随后才同步执行 `CommandLineRunner`；首次上传 OSS 媒体期间 `/api/v1/tracks` 已可访问，OSS 同步完成后媒体文件才全部就绪。
- 说明：MyBatis 不会自动生成或修改表结构，启动建表完全由 `schema.sql`（`CREATE TABLE IF NOT EXISTS`）和 `CatalogDataInitializer` 的元数据补列逻辑幂等完成，不会再出现 Hibernate `ddl-auto` 重复建索引的 WARN 噪音。

## 环境变量一览

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | 服务端口 |
| `SPRING_PROFILES_DEFAULT` | `mysql,local` | 未指定 `SPRING_PROFILES_ACTIVE` 时激活的默认 profile；加载 `application-mysql.yml` 与外部 `./config/application-local.yml` |
| `MEDIA_PROVIDER` | `local`（仓库默认；本机 `application-local.yml` 覆盖为 `oss`） | 媒体来源：`local`（本地目录）或 `oss`（私有 OSS 由后端代理并支持 Range）；临时覆盖本机 `local` 配置请用 `APP_MEDIA_PROVIDER` |
| `OSS_ENDPOINT` / `OSS_BUCKET` / `OSS_KEY_PREFIX` | 空 / 空 / `sound-emotion` | OSS 地域 Endpoint（自动补 `https://`）、Bucket 名、对象前缀 |
| `OSS_ACCESS_KEY_ID` / `OSS_ACCESS_KEY_SECRET` | 空（兼容 `ALIBABA_CLOUD_*`） | OSS 访问密钥；建议放本机 `backend/config/application-local.yml` 或环境变量，勿写进 Git |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | 见 `application-mysql.yml` 与私有 `config/application-local.yml` | 数据源连接（当前默认 MySQL `sound_emotion`）；可通过环境变量临时覆盖切回 H2，测试 profile 固定使用内存 H2 不读此项 |
| `CORS_ALLOWED_ORIGINS` | `http://127.0.0.1:5173,http://localhost:5173` | 允许的跨域来源列表，逗号分隔；后端自身同源始终允许 |
| `SESSION_COOKIE_SECURE` | `false` | HTTPS 部署时设为 `true`，同时给会话和 CSRF Cookie 加 `Secure` |
| `CURSOR_SIGNING_SECRET` | 开发默认值 | 评论游标 HMAC-SHA256 签名密钥，生产环境必须覆盖为长随机字符串 |
| `AUTH_RATE_LIMIT` / `COMMENT_RATE_LIMIT` | `20` / `30` | 60 秒窗口内允许次数（认证按 IP、评论按登录用户或 IP） |
| `RATE_LIMIT_WINDOW_SECONDS` | `60` | 限流窗口秒数 |
| `MAX_REQUEST_BODY_BYTES` | `65536` | API 请求体最大字节数，超限返回 413 |
| `LOG_FILE` | `./logs/sound-emotion.log` | 持久化滚动日志文件路径 |

修改作品文案、专辑、年份、排序、`instrumental` 或音频/封面文件名时，编辑 `src/main/resources/seed/tracks.json` 后重启后端即可幂等同步到数据库（保留各作品已有 `commentCount` 与评论记录）；人声歌曲歌词修改对应 `src/main/resources/seed/lyrics/{slug}.lrc`（可选中文翻译 `{slug}.zh.lrc`）后重启即可同步到 `tracks.lyrics` 与 `tracks.lyric_translation`，纯音乐两列自动置空。注意：启动种子会覆盖数据库中相同 ID 作品的这些元数据与歌词字段，因此若要长期修改曲库或歌词，请改种子文件而不是只在数据库里临时改。

启动时会通过 JDBC `DatabaseMetaData` 检查并按需补齐 `tracks` 表的新增列（`album`、`release_year`、`instrumental`、`lyrics`、`lyric_translation`），同时兼容 H2 与 MySQL 8。若开启 OSS 媒体模式，种子入库后会并发校验并上传缺失的音频/封面对象到 OSS，全部就绪后才完成启动初始化（默认日志编码已统一为 UTF-8）。

## 前端 CSRF 调用约定（手动调试时参考）

浏览器客户端在第一次 `POST` / `DELETE` 前，自动携带 Cookie 中的 `XSRF-TOKEN` 值到请求头 `X-XSRF-TOKEN` 即可（`frontend/src/api/client.ts` 已封装）。使用 curl 调试时：

```powershell
# 1. 获取 XSRF-TOKEN Cookie 并保存会话 Cookie（未登录也可拿 CSRF Cookie）
curl.exe -c cookies.txt -b cookies.txt http://127.0.0.1:8080/api/v1/auth/me

# 2. 从 cookies.txt 读取 XSRF-TOKEN 的值后携带请求头
curl.exe -b cookies.txt -c cookies.txt `
  -H "Content-Type: application/json" `
  -H "X-XSRF-TOKEN: <上一步 Cookie 中的值>" `
  -H "Origin: http://127.0.0.1:5173" `
  -d '{"email":"listener@example.com","displayName":"夜航听众","password":"password123"}' `
  http://127.0.0.1:8080/api/v1/auth/register
```

## 测试与验收

```powershell
Set-Location D:\code\Online_Music_Web\backend
mvn clean test
```

当前 13 个测试全部通过（认证 4 个、曲目与歌词接口集成测试 4 个、LRC 解析器单测 2 个、OSS 媒体控制器单测 2 个、限流测试 1 个），覆盖：

- 首页、列表、详情字段契约与 `TRACK_NOT_FOUND` / `INVALID_CURSOR` 错误格式。
- 真实音频 Range `206` 与封面访问、CORS 响应头。
- 无 CSRF 拒绝（403 `CSRF_INVALID`）、恶意 Origin 拒绝（统一 JSON `CSRF_INVALID`）。
- 注册规范化与重复邮箱 `409`、字段校验 `400`、BCrypt 哈希存储、统一 `401 INVALID_CREDENTIALS`。
- 登录会话轮换与退出幂等 `204`、未登录操作 `401 UNAUTHORIZED`。
- 评论归属与管理员删除权限、非本人删除 `403 FORBIDDEN`、评论数同步增减、纯文本输出不渲染 HTML（前端使用 Vue 文本插值转义，无 `v-html`）。
- 游标分页新增评论不错位、不重复；限流 `429 RATE_LIMITED` 与 `Retry-After`；请求体过大 `413 PAYLOAD_TOO_LARGE`。

- 歌词接口：`lemon` 返回 42 行日文原词与中文翻译配对、`greatest-works-of-art` 简体中文歌词、纯音乐返回 `instrumental=true` 且 `lines=[]`、未知 slug 返回 404 `TRACK_NOT_FOUND`。
- OSS 媒体代理 Range 206、越界 416、HEAD、ETag 与本地目录模式切换。

此外已使用打包后的真实 Tomcat 进程与 Chrome CDP 做过端到端联调验证：HttpOnly/SameSite Cookie 属性、Tomcat Session ID 轮换、全部 11 个接口、OSS 音频字节哈希与 Range 校验、歌词滚动高亮与点击跳转、纯音乐提示渲染、Vite 代理链路以及重启后数据持久化均通过。
