# AI Drawing Platform — AI 绘图创作平台

全栈 AI 绘图创作平台，支持 AI 图片生成、作品管理、风格模板管理和用户系统。

## 技术栈

| 层级 | 技术 | 版本 |
|------|------|------|
| **前端框架** | Vue 3 (Composition API) | 3.4 |
| **构建工具** | Vite | 5.3 |
| **UI 库** | Element Plus | 2.7 |
| **状态管理** | Pinia (持久化插件) | 2.1 |
| **路由** | Vue Router 4 | 4.3 |
| **CSS** | SCSS (Dart Sass) | 1.77 |
| **后端框架** | SpringBoot 3 | 3.2.6 |
| **语言** | Java 17 | — |
| **ORM** | MyBatis-Plus | 3.5.7 |
| **数据库** | MySQL | 8.0+ |
| **缓存** | Redis (Redisson) | 3.30.0 |
| **认证** | JJWT (HMAC-SHA256) | 0.12.6 |
| **对象存储** | Aliyun OSS | 3.17.4 |

## 项目结构

```
ai-drawing-platform/
├── README.md
│
├── sql/ai_drawing_platform.sql        # 建表 DDL（项目根目录）
│
├── ai-drawing-platform-back/          # SpringBoot 3 后端
│   ├── pom.xml
│   ├── postman/                       # API 测试集合
│   └── src/main/
│       ├── java/com/aiplatform/
│       │   ├── AiDrawingApplication.java    # 启动类
│       │   ├── config/                      # SpringSecurity/Redis/OSS/MyBatis-Plus配置
│       │   ├── entity/                      # 实体类 (User/Work/UserSettings/StyleTemplate)
│       │   ├── mapper/                      # MyBatis-Plus Mapper
│       │   ├── service/                     # 业务服务层
│       │   │   ├── AuthService.java         # 登录/注册/密码修改
│       │   │   ├── WorkService.java         # 作品 CRUD/点赞/发布
│       │   │   ├── AiGenerateService.java   # 异步 AI 生成（Redis 任务队列）
│       │   │   ├── OssService.java          # 阿里云 OSS 文件管理
│       │   │   ├── CacheService.java        # Redis 缓存（防穿透/击穿/雪崩）
│       │   │   ├── UserService.java         # 用户信息/统计
│       │   │   └── SettingsService.java     # AI 设置/风格模板
│       │   ├── controller/                  # REST 控制器
│       │   ├── security/                    # JWT/鉴权/限流拦截器
│       │   ├── dto/                         # 请求/响应 DTO
│       │   ├── annotation/                  # @NoAuth / @RateLimit
│       │   └── common/                      # Result/PageResult/异常处理
│       └── resources/
│           ├── application.yml              # 主配置（端口/JWT/限流）
│           └── application-dev.yml          # 开发环境（MySQL/Redis/OSS）
│
└── ai-drawing-platform-front/         # Vue 3 前端
    ├── vite.config.js                  # Vite 配置（代理/别名/Sass）
    ├── package.json
    └── src/
        ├── main.js                     # 入口（Pinia/Router/ElementPlus注册）
        ├── App.vue
        ├── router/index.js             # 路由表 + 导航守卫
        ├── stores/                     # Pinia 状态
        │   ├── user.js                 # 用户登录状态
        │   ├── layout.js              # 侧边栏折叠
        │   └── aiSettings.js          # AI 设置 + 模板
        ├── api/                        # Axios 请求封装
        │   ├── index.js               # 实例 + 拦截器
        │   ├── auth.js / works.js / user.js / settings.js
        ├── components/                 # 通用组件
        │   ├── AppLayout.vue          # 主布局
        │   ├── NavBar.vue             # 顶部导航
        │   ├── SideBar.vue            # 侧边栏
        │   ├── WorkCard.vue           # 作品卡片
        │   ├── LoadingSpinner.vue     # 加载动画
        │   ├── Pagination.vue         # 分页
        │   └── ImagePreview.vue       # 全屏预览
        ├── views/                      # 页面
        │   ├── LoginView.vue          # 登录/注册
        │   ├── SquareView.vue         # 作品广场
        │   ├── CreateView.vue         # AI 创作
        │   ├── MyWorkView.vue         # 我的作品
        │   ├── ProfileView.vue        # 个人中心
        │   └── AiSettingView.vue      # AI 设置
        └── styles/                     # 全局样式
            ├── variables.scss         # SCSS 变量
            └── global.scss            # 全局样式重置
```

## 数据库设计

| 表 | 说明 | 主要字段 |
|----|------|----------|
| `t_user` | 用户表 | id, username, password(BCrypt), nickname, avatar |
| `t_work` | 作品表 | id, user_id, title, image_url, prompt, style, status, likes, views |
| `t_work_like` | 点赞关联表 | work_id, user_id (联合主键) |
| `t_user_settings` | AI 设置表 | user_id, api_url, api_key, default_* 参数 |
| `t_style_template` | 风格模板表 | id, user_id, name, prompt, negative_prompt |

## API 端点（24个，兼容原 Express API 并补充双 Token 端点）

统一响应格式: `{ code: 200, message: "...", data: {...} }`

### 认证 `/api/auth`
| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| POST | `/login` | 用户登录 | 否 |
| POST | `/register` | 用户注册 | 否 |
| POST | `/refresh` | 用 Refresh Token 换取新 Access Token | 否 |
| POST | `/logout` | 登出（Access + Refresh Token 加入黑名单） | 是 |
| GET | `/userinfo` | 获取当前用户信息 | 是 |
| PUT | `/password` | 修改密码 | 是 |

### 作品 `/api/works`
| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| GET | `/` | 作品列表（分页+搜索+筛选） | 否 |
| GET | `/task/:taskId` | 查询 AI 生成任务状态 | 是 |
| GET | `/:id` | 作品详情（浏览量+1） | 否 |
| POST | `/` | 创建/保存作品 | 是 |
| PUT | `/:id` | 更新作品（所有权校验） | 是 |
| DELETE | `/:id` | 删除作品 | 是 |
| POST | `/batch-delete` | 批量删除 | 是 |
| PUT | `/:id/publish` | 发布作品 | 是 |
| PUT | `/:id/unpublish` | 取消发布 | 是 |
| POST | `/:id/like` | 点赞/取消点赞 | 是 |
| POST | `/generate` | AI 生成图片（异步） | 是 |

### 用户 `/api/user`
| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| PUT | `/profile` | 更新昵称/头像 | 是 |
| GET | `/stats` | 用户统计数据 | 是 |

### 设置 `/api/settings`
| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| GET | `/` | 获取 AI 设置（API Key 脱敏） | 是 |
| PUT | `/` | 保存 AI 设置 | 是 |
| POST | `/templates` | 添加风格模板 | 是 |
| PUT | `/templates/:id` | 更新风格模板 | 是 |
| DELETE | `/templates/:id` | 删除风格模板 | 是 |

## 核心特性

### 异步 AI 生成
```
POST /api/works/generate → 立即返回 { taskId }
  → 每 2 秒轮询 GET /api/works/task/:taskId
    → pending → processing → completed/failed
```
- 生成完成后自动保存为草稿，可在"我的作品"中编辑
- 生成结果自动上传至阿里云 OSS，解决外部链接失效问题

### 双 Token 认证
- **Access Token**: 15 分钟有效期，HMAC-SHA256 签名
- **Refresh Token**: 7 天有效期，支持无感刷新
- 登出时 Token 加入 Redis 黑名单
- 密码使用 BCrypt 加密存储
- **密码重置**：登录页「忘记密码」支持自助重置——填注册邮箱 → 获取验证码 → 设置新密码（`POST /api/auth/reset-password`）。已登录用户也可通过 `PUT /api/auth/password` 改密。

### 邮箱注册
- 注册流程：填写邮箱 → 获取验证码 → 提交邮箱 + 验证码 + 昵称 + 密码；**邮箱即登录账号**。
- 验证码存 Redis，5 分钟有效、单次使用；同一邮箱 60 秒内不可重复发送。
- **注册邮箱不限服务商**：QQ / 163 / Gmail / 企业邮箱都能注册收验证码，只校验邮箱格式。
- **发件邮箱**通过环境变量配置，默认 QQ：

| 环境变量 | 说明 | 默认值 |
|---|---|---|
| `MAIL_USERNAME` | 发件邮箱地址 | 空（开发模式） |
| `MAIL_PASSWORD` | SMTP 授权码（不是登录密码） | 空 |
| `MAIL_HOST` | SMTP 服务器 | `smtp.qq.com` |
| `MAIL_PORT` | SMTP 端口 | `465` |
| `MAIL_PROTOCOL` | `smtps`(SSL) / `smtp`(STARTTLS) | `smtps` |

常见发件邮箱配置：
- QQ：`MAIL_HOST=smtp.qq.com`、`MAIL_PORT=465`（授权码在 QQ 邮箱「设置 → 账户 → POP3/SMTP服务」生成）
- 163：`MAIL_HOST=smtp.163.com`、`MAIL_PORT=465`（授权码在 163 邮箱「设置 → POP3/SMTP/IMAP」生成）
- Gmail：`MAIL_HOST=smtp.gmail.com`、`MAIL_PORT=465`（需用 Google 应用专用密码）
- Outlook：`MAIL_HOST=smtp.office365.com`、`MAIL_PORT=587`、`MAIL_PROTOCOL=smtp`，另外需把配置里的 `socketFactory` 相关两行注释掉（Outlook 用 STARTTLS 而非 SSL）

- 未设置 `MAIL_USERNAME` 时进入开发模式：验证码只打印在后端日志里，不真实发信，便于本地测试。
- 验证码同时用于注册和重置密码；同一邮箱 60 秒内只能发一次。
- **人机校验**：发验证码前需完成滑块拼图（`GET /api/auth/captcha/slider` 取挑战，拖动后随 `send-code` 提交 token + 轨迹）。后端校验缺口位置、拖动时长、纵向抖动与速度波动，拒绝脚本的匀速直线拖动；token 一次性使用。

### 分布式限流
- IP 维度: 60 次/分钟
- 用户维度: 50 次/天 (AI 生成)
- 基于 Redisson 分布式限流器

### 缓存策略 (Cache-Aside)
- 防穿透: null 值缓存 1 分钟
- 防击穿: Redisson 分布式锁
- 防雪崩: 随机 TTL ±20%

## 快速启动

### 前置要求
- Java 17+
- MySQL 8.0+ (或 XAMPP MySQL)
- Redis 7.0+
- Node.js 18+
- Maven 3.8+

### 1. 初始化数据库
```bash
# 在 MySQL 中执行建表脚本（路径相对于项目根目录）
mysql -u root -p < sql/ai_drawing_platform.sql
```

### 2. 配置 OSS 和数据库
编辑 `ai-drawing-platform-back/src/main/resources/application-dev.yml`：
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/ai_drawing_platform?...
    username: root
    password: your-password
oss:
  endpoint: oss-cn-hangzhou.aliyuncs.com
  access-key-id: your-access-key-id
  access-key-secret: your-access-key-secret
  bucket-name: ai-drawing-platform-dev
```

### 3. 启动后端
```bash
cd ai-drawing-platform-back
mvn spring-boot:run
# 后端运行在: http://localhost:8080
```

### 4. 启动前端
```bash
cd ai-drawing-platform-front
npm install
npm run dev
# 前端运行在: http://localhost:3000
```

### 5. 访问
打开浏览器访问 `http://localhost:3000`

## 运行端口

| 服务 | 端口 | 说明 |
|------|------|------|
| 前端 (Vite) | 3000 | 开发服务器，代理 `/api` 到后端 |
| 后端 (SpringBoot) | 8080 | REST API 服务 |
| MySQL | 3306 | 数据库 |
| Redis | 6379 | 缓存/限流 |

## 迁移说明

本项目从 Express.js + JSON 文件存储迁移至 SpringBoot 3 + MySQL + Redis，修复了原架构的 5 个核心缺陷：

| 缺陷 | 原方案 | 现方案 |
|------|--------|--------|
| 存储 | JSON 文件 + 内存 Map | MySQL + Redis |
| 认证 | Base64 无过期 Token | JJWT 双 Token (15min + 7d) |
| 限流 | 无 | Redisson 分布式限流 |
| 密码 | 明文存储 | BCrypt 哈希 |
| 图片 | 外部 URL | 阿里云 OSS 持久化 |

前端 API 完全兼容，无需修改任何前端代码。
