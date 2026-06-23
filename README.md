
# Blessing Software 惠天下

> 一个基于 Spring Boot + Vue 3 的社交媒平台，支持实时聊天、内容分享、社区互动和会员体系。

## 功能特性

- **用户系统** — 手机号/邮箱注册登录，JWT 双 Token 认证，图形验证码，密码 MD5 + BCrypt 双兼容
- **用户设置** — 隐私设置、账号管理（换绑手机/邮箱、修改密码）、个人资料编辑
- **实时聊天** — WebSocket 一对一私聊、群聊、世界频道，消息撤回、已读回执、离线消息
- **内容分享** — 图片/视频上传（阿里云 OSS 分片上传）、作品审核、AI 作品提交、分享功能
- **社交网络** — 关注/粉丝、好友管理（分组/星标/备注）、黑名单
- **会员体系** — VIP 月度/季度/年度/终身套餐、电力（积分）系统、等级经验、头像框
- **弹幕评论** — 视频弹幕、作品评论（点赞/回复/举报）、审核管理
- **表情系统** — 自定义表情包、收藏表情、Emoji 选择器
- **管理后台** — 用户管理、作品审核、举报审核、系统设置、操作日志、数据统计
- **安全防护** — IP 登录安全检测（渐进式锁定）、敏感词过滤（DFA）、频率限制（Redis）、操作审计
- **通知系统** — 系统通知、好友申请、消息推送

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端框架 | Spring Boot 3.2.7, Java 17, Maven |
| ORM | MyBatis + PageHelper |
| 数据库 | MySQL 8.0+ + Redis (Lettuce) |
| 消息推送 | WebSocket (Spring WebSocket) |
| 文件存储 | 阿里云 OSS（分片上传/断点续传） |
| 短信 | 阿里云 Dypns 号码认证 |
| 邮件 | QQ SMTP (Spring Mail) |
| API 文档 | SpringDoc OpenAPI (Swagger) 2.3.0 |
| 前端框架 | Vue 3.5 + Vite 6 + Pinia + Vue Router 4 |
| UI 组件 | Element Plus |
| 容器化 | Docker + Docker Compose |
| 许可证 | MIT |

## 快速开始

### 使用 Docker（推荐）

```bash
# 构建并启动（MySQL + Redis + App）
docker-compose up -d

# 查看日志
docker-compose logs -f app
```

### 手动运行

#### 环境要求

- JDK 17+, Maven 3.6+, MySQL 8.0+, Redis 6+, Node.js 18+

#### 后端

```bash
# 1. 初始化数据库（执行 docs/database/ 下的 SQL 文件）

# 2. 修改 application-dev.yml 中的数据库/Redis 连接信息

# 3. 启动（默认 dev 环境）
mvn spring-boot:run

# 生产模式
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

#### 前端

```bash
cd frontend

# 安装依赖
npm install

# 启动开发服务器（自动代理 /api → localhost:8080）
npm run dev

# 生产构建
npm run build
```

访问 http://localhost:5173

## 配置

三套配置环境：

| 环境 | 配置文件 | 数据库 | 用途 |
|------|----------|--------|------|
| dev（默认） | `application-dev.yml` | 本地 MySQL | 本地开发 |
| prod | `application-prod.yml` | 环境变量 | 生产部署 |
| test | `application-test.yml` | H2 内存库 | 自动化测试 |

生产环境需配置的环境变量：`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`, `OSS_ENDPOINT`, `OSS_ACCESS_KEY_ID`, `OSS_ACCESS_KEY_SECRET`, `OSS_BUCKET_NAME`, `ALIYUN_DYPNS_ACCESS_KEY_ID`, `ALIYUN_DYPNS_ACCESS_KEY_SECRET`, `JWT_SECRET`, `MAIL_USERNAME`, `MAIL_PASSWORD`。

## 项目结构

```
blessing-software/
├── src/main/java/com/itheima/
│   ├── annotation/          # 自定义注解（@Log, @Monitor, @RequireAdmin 等）
│   ├── aspect/              # AOP 切面（操作日志、权限校验）
│   ├── common/              # 常量定义
│   ├── config/              # Spring 配置（CORS, Redis, WebSocket, OSS 等）
│   ├── controller/          # REST 控制器（30 个）
│   ├── dto/                 # 数据传输对象（48 个）
│   ├── exception/           # 全局异常处理
│   ├── interceptors/        # JWT 登录拦截器
│   ├── mapper/              # MyBatis 数据访问接口（43 个）
│   ├── pojo/                # 实体模型（48 个）
│   ├── service/             # 服务层（32 接口 + 50 实现）
│   ├── task/                # 定时任务（清理、审核、VIP 过期检查）
│   ├── utils/               # 工具类（JWT, OSS, Redis, 地理位置 等）
│   ├── websocket/           # WebSocket 消息处理
│   └── BlessingSoftwareApplication.java
├── src/main/resources/
│   ├── mapper/*.xml         # MyBatis SQL 映射
│   ├── application.yml      # 主配置
│   ├── application-dev.yml  # 开发环境配置
│   ├── application-prod.yml # 生产环境配置
│   ├── sql/                 # 数据库初始化脚本
│   └── sensitive-words.txt  # 敏感词库
├── frontend/
│   ├── src/
│   │   ├── api/             # Axios API 模块（21 个）
│   │   ├── components/      # 可复用组件
│   │   ├── components/admin/# 管理后台组件
│   │   ├── composables/     # Vue 组合式函数
│   │   ├── router/          # 路由配置
│   │   ├── stores/          # Pinia 状态管理
│   │   ├── utils/           # 工具（请求封装、WebSocket）
│   │   └── views/           # 页面组件（30+）
│   └── server/              # Express 文件上传辅助服务
├── docs/database/           # 数据库文档与迁移脚本
├── Dockerfile               # 后端容器构建
├── docker-compose.yml       # Docker 编排（MySQL + Redis + App）
├── LICENSE                  # MIT 许可证
└── CLAUDE.md                # AI 辅助开发指引
```

## API 概览

API 统一响应格式：

```json
{ "code": 0, "msg": "操作成功", "data": {} }
```

| 模块 | 路径 | 说明 |
|------|------|------|
| 用户认证 | `/user/**` | 注册、登录、验证码、Token 刷新 |
| 用户设置 | `/user/setting/**` | 隐私设置、账号换绑、资料编辑 |
| 社交 | `/social/**` | 好友、关注、私信、分组 |
| 内容管理 | `/media/**`, `/submit/**` | 作品上传、审核、状态管理 |
| 评论 | `/comment/**` | 评论/回复、点赞、举报 |
| 群聊 | `/group/**` | 群组管理、群消息 |
| 世界聊天 | `/world/**` | 世界频道消息 |
| 会员/VIP | `/vip/**` | VIP 套餐、订单、支付 |
| 头像框 | `/avatarFrame/**` | 头像框购买、佩戴 |
| 弹幕 | `/danmaku/**` | 视频弹幕 |
| 表情 | `/emoji/**` | 表情包管理 |
| 系统消息 | `/systemMessage/**` | 系统通知 |
| 管理后台 | `/admin/**` | 用户管理、作品审核、举报审核、系统设置、统计 |

启动后访问 `http://localhost:8080/swagger-ui.html` 查看完整 API 文档。

## 许可证

[MIT](LICENSE) © 2026 ZSWGIT2024
