# Sound Emotion Backend

Sound Emotion（中文项目名“声绪”）的 Java 后端目录。

## 当前状态

**当前只有后端接口契约与实施说明，尚未初始化 Java 源码，暂时不能启动后端服务。**

前端目前可以独立运行，登录与评论使用浏览器本地演示。开始后端开发后，应按接口文档逐步实现，再替换前端的本地演示 store。

## 文档入口

- [接口文档 v1](API_REFERENCE.md)：完整的请求、响应、错误码、认证、评论分页与静态媒体约定。

接口 Base Path：`/api/v1`。

## 技术约束

| 项目 | 约定 |
| --- | --- |
| Java | JDK 17 |
| 框架 | Spring Boot 3.x |
| 构建 | Maven |
| Web | Spring Web + Bean Validation |
| 认证 | Spring Security + 服务端 Session |
| Cookie | HttpOnly + SameSite，生产环境启用 Secure |
| CSRF | 所有修改请求按接口文档校验 |
| 数据格式 | JSON + UTF-8 |
| 媒体 | 静态资源服务或 CDN，不经 Java 中转音频流 |

数据库选型与连接配置在实际初始化后端时确定，不在文档阶段伪造可运行配置。

## 首版实现顺序

1. 初始化 Maven 与 Spring Boot 工程，建立统一响应和异常处理。
2. 实现首页、歌曲列表与歌曲详情只读接口。
3. 实现注册、登录、退出和当前用户接口，接入 Session 与 CSRF。
4. 实现评论查询、发表与本人删除，补充服务端校验和权限检查。
5. 配置静态媒体 URL、跨域与生产环境安全策略。
6. 将前端 localStorage 演示替换为真实 API，再执行完整联调。

## 安全底线

- 密码必须使用专用密码哈希算法，不明文存储，也不使用普通 SHA-256 直接哈希密码。
- 登录成功后轮换 Session ID。
- 修改请求需要 CSRF 防护与 Origin 校验。
- 评论内容按纯文本处理，输出时防止 XSS。
- 删除评论必须校验本人或管理员权限，不能只依赖前端隐藏按钮。
- 不向客户端暴露数据库异常、堆栈或服务器敏感配置。

开始编码前先阅读 [API_REFERENCE.md](API_REFERENCE.md)，避免前后端各自定义字段和错误格式。
