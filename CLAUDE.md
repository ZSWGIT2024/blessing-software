# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

A social media + chat platform (Blessing Software) with media sharing, real-time messaging, and community features. Monorepo with a Spring Boot 3.2 backend and Vue 3 frontend.

## Build & Run

```bash
# Backend (Spring Boot 3.2.7, Java 17, Maven)
mvn spring-boot:run                        # Start backend on :8080 (dev profile)
mvn spring-boot:run -Dspring-boot.run.profiles=prod  # Production mode
mvn test                                   # Run backend tests
./mvnw spring-boot:run                     # Use Maven wrapper if available

# Frontend (cd frontend/) — Vue 3 + Vite 6
npm run dev                                # Dev server on :5173, proxies /api → :8080
npm run build                              # Production build
```

The Vite dev server proxies `/api/*` → `http://localhost:8080` (strips `/api` prefix).

## Profiles

| Profile | Config | Database | Use Case |
|---------|--------|----------|----------|
| `dev` (default) | `application-dev.yml` | MySQL `blessing_software` | Local development |
| `prod` | `application-prod.yml` | Env vars | Production deployment |
| `test` | `application-test.yml` | H2 in-memory | Automated testing |

## Production Deployment

### Health Check

- Actuator endpoints enabled in prod
- Graceful shutdown configured
- Management port shares main port

## Logging & Security

### Production Logging

- Level: INFO (no DEBUG in prod)
- File: `logs/application.log`, 10MB rollover, 30-day retention
- No sensitive data (passwords, tokens, phone numbers) logged at any level
- Request/response logging via `LogAspect` excludes PII fields
- SMS verification codes never written to logs
- DB credentials and OSS secrets configured via environment variables, not hardcoded

### Security Notes

- JWT access token: 30min expiry, refresh token: 7 days (rotated on use)
- Tokens blacklisted in Redis on logout
- Rate limiting on login, SMS, friend apply, follow endpoints (Redis-based)
- IP-based login security with progressive lockout
- Passwords hashed with BCrypt (via `BCryptUtil`, Spring Security Crypto)
- Sensitive word filtering (DFA algorithm) on all user-generated content, runtime-managed via `SensitiveFilterService`
- CORS configured in `CorsConfig`
- File upload: 500MB max, type restricted, daily quota per user (VIP-dependent)

## Architecture

Standard Spring Boot layered backend (~33 controllers, ~51 service impls, ~44 MyBatis mappers) + Vue 3 Composition API frontend.

### Backend Modules

| Module | Key Files |
|--------|-----------|
| User/Auth | `UserController`, `AuthService`, `JwtTokenService` |
| User Settings | `UserSettingController`, `UserSettingService` |
| Admin | `UserAdminController`, `AdminController`, `StatisticsPanel` |
| Media/Upload | `MediaController`, `SubmitMediaController`, `AliOssUtil` |
| Social/Follow/Friend | `SocialController`, `SocialService` |
| Chat (Group/World) | `ChatWebSocketHandler`, `GroupChat**`, `WorldChatController` |
| VIP/Payment | `UserVipController`, `VipConfigController` |
| Points/Exp/Level | `UserPointsController`, `ExpController`, `UserLevelController` |
| Comment | `CommentController`, `CommentAdminController` |
| AvatarFrame | `AvatarFrameController`, `AvatarFrameService` |
| Danmaku | `VideoDanmakuController`, `VideoDanmakuService` |
| Report | `ReportService`, `ReportMapper` |
| Feedback/Emoji/Favorites | `FeedbackController`, `Emoji*`, `Favorite*` |
| System Message | `SystemMessageController` |
| Search (Elasticsearch) | `EsSearchController`, `EsSyncService`, `MediaSearchService`, `GroupSearchService`, `UserSearchService` |
| User Statistics | `UserStatisticsController` |

### Key Tech Stack

- **Persistence:** MyBatis + MySQL + Redis (Lettuce pool, max 8) + Elasticsearch 8.x
- **Auth:** Custom JWT (jjwt + auth0 java-jwt) via `LoginInterceptor`, no Spring Security
- **Real-time:** WebSocket `/ws/chat` via `ChatWebSocketHandler`
- **Search:** Elasticsearch 8.x (`spring-boot-starter-data-elasticsearch`), pinyin4j for Chinese pinyin
- **File Storage:** Aliyun OSS (primary) / local (fallback in test profile)
- **SMS:** Aliyun Dypns (号码认证服务)
- **Email:** QQ SMTP via Spring Mail

> **详细信息见:** `.claude/rules/architecture.md` — 后端模块拆分、认证流程、WebSocket、前端目录结构

## 媒体资源 API 区分规则（CRITICAL）

项目中有两套独立的媒体资源 API 和数据表，**必须根据 category 字段正确区分**：

| 类型 | 判断条件 | API 文件 | 数据表/接口前缀 | 来源组件 |
|------|----------|---------|----------------|----------|
| **AI 作品** | `category` 包含 `（AI）`（如 `（AI）二次元`） | `@/api/media.js` | `/media/*` → `user_media` 表 | AIGallery.vue |
| **用户上传作品** | `category` **不**包含 `（AI）`（如 `二次元`） | `@/api/submit.js` | `/submit/*` → `submit_media` 表 | UserSubmission.vue |

### 判断方式

```javascript
// 核心判断：用全角括号 （AI）
const isAI = (category || '').includes('（AI）')
```

**注意**：必须用全角括号 `（AI）`，不能用半角 `(AI)` 或 `AI`。

### Lightbox / LightBox2 中的 API 分支

Lightbox.vue 和 LightBox2.vue 会同时被 AIGallery.vue 和 UserSubmission.vue 打开，**在所有 API 操作中必须根据 `isAI` 分支选择正确的 API**：

| 操作 | AI 作品（media.js） | 用户作品（submit.js） |
|------|-------------------|---------------------|
| 编辑更新 | `updateMediaService` | `updateSubmitService` |
| 删除 | `deleteMediaService` | `deleteSubmitService` |
| 点赞 | `toggleLikeService` | `toggleLikeSubmitService` |
| 浏览数 | `incrementMediaViewService` | `incrementSubmitViewService` |
| 点赞状态 | `checkMediaLikeStatusService` | `checkSubmitLikeStatusService` |
| mediaSource | `'user_media'` | `'submit_media'` |

> **后果**：混用 API 会导致操作错误的数据库表，数据混乱、操作无效。

## Rules & Conventions

| 文件 | 说明 |
|------|------|
| `.claude/rules/architecture.md` | 架构详细说明 |
| `.claude/rules/api-design.md` | API 设计规范（响应格式、分页、命名） |
| `.claude/rules/ui-components.md` | 前端组件规范 |
| `.claude/rules/security.md` | 安全规范（JWT、权限、数据保护） |
| `.claude/rules/testing.md` | 测试规范 |
| `.claude/rules/mybatis.md` | MyBatis SQL 编写规范（动态 SQL 必须写在 XML 中） |

## Personal Coding Style

> **详细信息见:** `.claude/output-styles/my-rules.md` — 个人代码风格、注释规范、数据库/缓存注意事项、AI生成安全要求

前端代码使用 Composition API `<script setup>`，提示信息用 ELMessage/ElMessageBox，所有代码标注详细注释。后端同样全量注释，联表查询规避 N+1，注意缓存穿透/击穿/雪崩，AI 生成代码必须规避安全与性能隐患。

## Auto-Update

在每次会话中，如果发现当前项目有新的变化（新增模块、配置文件变更、依赖更新等），或发现自己在生成代码中犯了错误/做得不好的地方，应自动更新本 CLAUDE.md 文件以及 `.claude/memory/` 中的记忆文件：

| 记忆文件 | 说明 |
|----------|------|
| `.claude/memory/MEMORY.md` | 记忆索引（每次读取 CLAUDE.md 时加载） |
| `.claude/memory/debugging.md` | 记录常见错误与避免方式 |
| `.claude/memory/api-conventions.md` | API 约定模式 |

每次读取本 CLAUDE.md 时，必须同时加载 `.claude/memory/MEMORY.md` 中索引的所有记忆文件。

## Database

如需创建新的数据库表，若无法直接操作数据库，则将完整的建表语句（需包含索引优化查询）写入 SQL 文件提供给用户复制执行。

## Response Style

Keep answers short and direct. No repetitive explanations, no restating the same point in different words. Answer the question and stop. Never quote large blocks of text the user just sent. Give Linux instructions as single copy-paste command blocks, not split across sections.

## API Conventions

All responses use `Result<T>` envelope: `{ code: 0, msg: "操作成功", data: T }`. Code 0 = success, 1 = failure. Auth endpoints excluded from login interceptor: `/user/register`, `/user/login`, `/user/loginByCode`, `/user/captcha`, `/user/sendSMSCode`, `/user/refreshToken`.

> **详细信息见:** `.claude/rules/api-design.md`
