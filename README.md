# 拾光约拍（zfl）

拾光约拍是一个独立摄影约拍与成片交付平台，包含 Vue 3 前端与 Spring Boot 后端，覆盖客户、摄影师、管理员三种角色。

## 在线访问

- 前端展示：[GitHub Pages](https://gfs114.github.io/zfl/)
- 后端 API：[https://shiguang.nineone.site](https://shiguang.nineone.site)

推送到 `main` 分支中涉及 `frontend/**` 或部署工作流的提交后，[deploy-pages.yml](.github/workflows/deploy-pages.yml) 会自动构建并部署前端。Pages 构建使用 `/zfl/` 基础路径和 hash 路由，接口地址为 `https://shiguang.nineone.site/api/`。

后端 CORS 默认允许来源 `https://gfs114.github.io`，可通过 `CORS_ALLOWED_ORIGINS`（多个来源用英文逗号分隔）覆盖。

## 主要功能

- 客户：浏览摄影师、套餐与档期，预约下单，查看订单进度，在线选片与加片，查看精修、下载成片，评价与申诉。
- 摄影师：申请入驻，维护资料、套餐与档期，推进订单流转，上传样片并交付精修。
- 管理员：审核摄影师与套餐，管理用户，处理订单纠纷。
- 认证授权：JWT 登录、基于角色的接口权限、BCrypt 密码哈希。
- 文件交付：水印预览图公开访问，无水印原图存放在受保护目录并通过鉴权接口下载。

## 技术栈

- 前端：Vue 3、Vite、Vue Router、Element Plus、Axios、Lenis
- 后端：Java 17、Spring Boot 4.1.2、Spring Security、jjwt、MyBatis-Plus、MySQL、Maven

## 目录结构

```text
zfl/
├── .github/workflows/       # GitHub Pages 自动构建部署
├── frontend/                 # Vue 3 + Vite 前端
│   ├── public/demo/          # 演示图片（数据库演示脚本使用）
│   ├── src/                  # 页面、组件、路由与主题
│   └── package.json
└── backend/
    ├── sql/                  # 建表及演示数据脚本
    ├── src/main/java/        # Spring Boot 业务代码
    ├── src/main/resources/   # 配置示例（application.example.yml）
    └── pom.xml
```

## 本地运行

### 1. 初始化数据库

准备 MySQL 8.0+，在仓库根目录依次执行：

```powershell
mysql -uroot -p --default-character-set=utf8mb4 < backend/sql/init_shiguang_photo.sql
mysql -uroot -p --default-character-set=utf8mb4 < backend/sql/seed_demo_data.sql
mysql -uroot -p --default-character-set=utf8mb4 < backend/sql/seed_more_data.sql
mysql -uroot -p --default-character-set=utf8mb4 < backend/sql/demo_photos.sql
```

`seed_more_data.sql` 与 `demo_photos.sql` 用于加载更完整的演示数据；只需要基础演示数据时可跳过。

### 2. 启动后端

本地配置文件不纳入版本控制。先复制配置示例，再设置数据库密码与 JWT 密钥：

```powershell
cd backend
Copy-Item src/main/resources/application.example.yml src/main/resources/application.yml
$env:DB_PASSWORD = "你的 MySQL 密码"
$env:JWT_SECRET = "至少 32 字节的随机字符串"
.\mvnw.cmd spring-boot:run
```

默认后端地址为 `http://localhost:8080`。也可在 `application.yml` 中直接填入本地配置，但不要提交该文件。数据库连接还支持 `DB_HOST`、`DB_PORT`、`DB_NAME`、`DB_USERNAME` 环境变量。

### 3. 启动前端

另开终端，在仓库根目录执行：

```powershell
cd frontend
npm ci
npm run dev
```

打开 `http://localhost:5173`。Vite 会将 `/api` 与 `/uploads` 代理到 `http://localhost:8080`。Vite 8 需要 Node.js 20.19+ 或 22.12+。

## 演示账号

执行 `seed_demo_data.sql` 后可使用以下账号，密码均为 `123456`：

| 角色 | 用户名 |
| --- | --- |
| 管理员 | `admin` |
| 摄影师 | `photo01` |
| 客户 | `client01` |

这些账号仅用于本地演示，部署前请修改密码并更换 JWT 密钥。

## 版本控制说明

仓库不会提交以下本地内容：

- `backend/src/main/resources/application.yml` 等本地配置与环境密钥
- `frontend/node_modules/`、`frontend/dist/`、`backend/target/` 等依赖与构建产物
- `backend/storage/` 中的运行时上传文件和私有原图
- `.idea/`、`.vscode/`、`.arts/`、`.codeartsdoer/`、`.security/` 等 IDE 或工具缓存
- 日志、系统临时文件
