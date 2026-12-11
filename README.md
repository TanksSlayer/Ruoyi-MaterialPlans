# 采购计划报备系统（RuoYi 风格基础版）

本项目是一个可在现代浏览器运行的采购计划报备基础系统，采用 Spring Boot、MyBatis-Plus、MySQL、Vue 3、Element Plus 和 Vite。当前版本覆盖计划填报、编辑、提交、列表查询、状态流转、审核、附件地址字段和 Excel 导出。

## 目录结构

```text
backend/   Spring Boot REST API
frontend/  Vue 3 + Element Plus 单页应用
sql/       MySQL 初始化脚本
docs/      接口说明
```

## 环境要求

- JDK 17+
- Maven 3.9+
- Node.js 18+、npm 9+
- MySQL 8.0+

## 快速启动

1. 创建数据库并执行 `sql/init.sql`。
2. 配置环境变量（生产环境必须配置，示例值仅用于本地开发）：

   ```bash
   DB_URL=jdbc:mysql://127.0.0.1:3306/purchase_plan?useUnicode=true&characterEncoding=utf8mb4&serverTimezone=Asia/Shanghai&useSSL=true
   DB_USERNAME=purchase_app
   DB_PASSWORD=请通过部署平台注入
   REDIS_URL=redis://127.0.0.1:6379
   CORS_ALLOWED_ORIGINS=https://purchase.example.com
   UPLOAD_DIRECTORY=/opt/purchase-plan/uploads
   SPRING_PROFILES_ACTIVE=prod
   ```

   不要将密码、令牌或私钥写入仓库；`application-prod.yml` 只引用环境变量。
3. 启动后端：

   ```bash
   cd backend
   mvn spring-boot:run
   ```

4. 启动前端：

   ```bash
   cd frontend
   npm install
   npm run dev
   ```

5. 浏览器访问 `http://localhost:5173`。前端开发服务器会将 `/api` 代理到 `http://localhost:8080`。

### 环境变量清单

| 变量 | 必填 | 说明 |
|---|---:|---|
| `DB_URL` | 是 | MySQL JDBC 连接串 |
| `DB_USERNAME` | 是 | 应用数据库账号，建议使用最小权限账号 |
| `DB_PASSWORD` | 是 | 数据库密码，仅通过环境变量或密钥管理系统注入 |
| `DB_POOL_MAX` / `DB_POOL_MIN` | 否 | HikariCP 最大连接数/最小空闲连接数，默认 20/5 |
| `REDIS_URL` | 否 | Redis 连接地址，默认 `redis://localhost:6379` |
| `CORS_ALLOWED_ORIGINS` | 生产必填 | 允许访问 API 的 HTTPS 前端域名，多个域名逗号分隔 |
| `UPLOAD_DIRECTORY` | 生产必填 | 附件落盘目录，应用账号必须有写权限 |
| `UPLOAD_MAX_FILE_SIZE` / `UPLOAD_MAX_REQUEST_SIZE` | 否 | 单文件/单请求大小，默认 10MB/20MB |
| `LOG_FILE` | 否 | 应用日志文件，默认 `./logs/purchase-plan.log` |
| `SPRING_PROFILES_ACTIVE` | 生产必填 | 设置为 `prod` 启用生产配置 |

`frontend/.env.example` 中的 `VITE_API_BASE_URL` 用于构建前端 API 基址，生产通常设置为 `/api`。

## 默认账号与权限

基础版暂未接入完整 RuoYi 鉴权，接口通过请求头 `X-User-Name` 识别操作人，未传时使用 `admin`。初始化数据中的 `admin` 为默认管理员示例账号。生产环境请接入 RuoYi 的 Spring Security/JWT、用户、角色和菜单权限体系，禁止继续使用默认行为。

## 主要业务流程

1. 新建采购计划，填写标题、部门、申请人、预算、明细和附件地址。
2. 保存为草稿，可继续编辑或删除。
3. 点击提交后状态变为“待审核”，提交人不能再编辑核心字段。
4. 审核人可通过或驳回；驳回后回到“已驳回”，申请人修改后可再次提交。
5. 已通过计划可导出 Excel。

## 生产部署方式

完整的服务器准备、环境变量、systemd、Nginx/HTTPS、备份恢复、升级回滚和故障排查步骤见 [`docs/DEPLOYMENT.md`](docs/DEPLOYMENT.md)。可执行模板位于 `deploy/` 和 `scripts/`，其中所有密码均为占位符。

- 初始化生产目录并授权（示例）：

  ```bash
  sudo install -d -o purchase -g purchase /opt/purchase-plan/uploads
  sudo install -d -o purchase -g purchase /var/log/purchase-plan
  ```

- 后端执行 `mvn -DskipTests clean package`，注入上表环境变量后使用 systemd 启动 `target/purchase-plan-backend-1.0.0.jar`。建议使用 systemd、容器编排或进程管理器托管，不要以 root 运行。
- 前端复制 `frontend/.env.example` 为部署环境配置，设置 `VITE_API_BASE_URL=/api` 后执行 `npm run build`，将 `frontend/dist` 部署到 Nginx。
- `nginx/purchase-plan.conf` 提供 SPA 回退、`/api` 反向代理、转发协议/客户端 IP 请求头和 20MB 请求限制。生产环境应在 Nginx 增加 `listen 443 ssl`、证书路径、现代 TLS 配置，并将 80 端口永久重定向到 HTTPS；证书续期由 certbot 或企业证书平台负责。
- 后端健康检查地址为 `GET /actuator/health`，仅暴露 health/info，不显示数据库详情。
- 上传接口为 `POST /api/uploads`（multipart 字段 `file`），默认限制 10MB 单文件、20MB 请求，并限制为 PDF/JPEG/PNG/XLSX；上传目录需授予应用账号写权限。
- MySQL 使用 HikariCP 连接池，Redis 连接通过 `REDIS_URL` 配置；当前业务未强制依赖 Redis，可按部署规模启用统一缓存/会话能力。

## 限制

当前版本鉴权仍为演示用请求头，生产环境必须替换为 RuoYi 的 Spring Security/JWT 和角色权限；审核流程为单级审核。当前工作区未预装 Maven/Node.js，需在具备上述环境的机器执行构建命令。

## 验证说明

已执行 `git diff --check`，补丁无空白错误。当前执行环境未安装 Maven、Node.js/npm，因此无法在本地执行后端打包和前端生产构建；部署前应在 CI 或具备 JDK/Maven/Node.js 的环境执行 `mvn clean package` 和 `npm ci && npm run build`。

## 更新记录

### 2026-12-04

- 将数据库、Redis、CORS、上传目录和日志路径改为环境变量/生产 profile 配置，避免提交密码等敏感信息。
- 增加 HikariCP 连接池参数、Actuator 健康检查、滚动日志和安全上传限制。
- 增加 Nginx 反向代理配置说明、HTTPS 终止与 HTTP 重定向要点。
- 增加文件上传/下载接口说明，并明确当前鉴权和本地验证限制。
