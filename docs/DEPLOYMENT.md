# 生产部署指南

本文档适用于本项目当前目录结构和配置：Spring Boot 3.3.5/JDK 17、Maven、Vue 3/Vite、MySQL 8、Redis、Nginx。生产示例使用域名 `purchase.example.com`、后端 `127.0.0.1:8080`、Nginx `80/443`。

## 1. 部署前准备

建议使用 Ubuntu 22.04/24.04 或同等发行版，准备一个非 root 的 `purchase` 运行账号。开放防火墙端口 `22`、`80`、`443`；MySQL `3306`、Redis `6379` 只监听内网或本机，不要直接暴露公网。

```bash
sudo useradd --system --home /opt/purchase-plan --shell /usr/sbin/nologin purchase
sudo install -d -o purchase -g purchase /opt/purchase-plan/{releases,current,frontend,uploads}
sudo install -d -o purchase -g purchase /var/log/purchase-plan
sudo install -d -o root -g purchase -m 0750 /etc/purchase-plan
```

安装并确认版本：

```bash
java -version                 # JDK 17+
mvn -version                  # Maven 3.9+
node --version                # Node.js 18+
npm --version                 # npm 9+
mysql --version               # MySQL 8.0+
redis-cli ping                # 应返回 PONG
nginx -v
```

Windows 开发环境使用 PowerShell：`mvnw`（若没有 Maven Wrapper 则使用 `mvn`）、`npm.cmd`、`mysql.exe`；Linux 生产环境使用 `mvn`、`npm`、`mysql`，路径和服务管理命令不能混用。

## 2. 获取代码和初始化数据库

在构建机执行 `git clone` 或上传源码，不要上传 `node_modules/`、`frontend/dist/`、`backend/target/`、`.env`。先创建最小权限账号，再执行初始化脚本：

```sql
CREATE USER 'purchase_app'@'127.0.0.1' IDENTIFIED BY '请填写随机长密码';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX ON purchase_plan.* TO 'purchase_app'@'127.0.0.1';
FLUSH PRIVILEGES;
```

```bash
mysql -uroot -p < sql/init.sql
```

`sql/init.sql` 会创建 `purchase_plan` 数据库、`purchase_plan` 表和一条示例数据。正式环境如不需要示例数据，请在导入前删除最后一段 `INSERT`，或导入后删除该记录。

## 3. 环境变量

复制 `deploy/env.example` 为服务器上的 `/etc/purchase-plan/purchase-plan.env`，填写真实值并限制权限：

```bash
sudo install -o root -g purchase -m 0640 deploy/env.example /etc/purchase-plan/purchase-plan.env
sudoedit /etc/purchase-plan/purchase-plan.env
```

必须填写 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`REDIS_URL`、`CORS_ALLOWED_ORIGINS`、`UPLOAD_DIRECTORY` 和 `SPRING_PROFILES_ACTIVE=prod`。`DB_URL` 与 `application-prod.yml` 的键名一致；`LOG_FILE` 默认写入 `/var/log/purchase-plan/application.log`。

## 4. 后端构建和启动

在 Linux 构建机：

```bash
cd backend
mvn -DskipTests clean package
install -o purchase -g purchase -m 0644 target/purchase-plan-backend-1.0.0.jar /opt/purchase-plan/releases/
ln -sfn /opt/purchase-plan/releases/purchase-plan-backend-1.0.0.jar /opt/purchase-plan/current/app.jar
```

使用 `deploy/purchase-plan.service` 托管，不要以 root 运行：

```bash
sudo install -m 0644 deploy/purchase-plan.service /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable --now purchase-plan
sudo systemctl status purchase-plan --no-pager
```

Windows 本地开发：

```powershell
cd backend
mvn spring-boot:run
```

## 5. 前端构建和发布

生产构建时将 `frontend/.env` 放在源码目录外或构建后删除；内容至少为：

```dotenv
VITE_API_BASE_URL=/api
```

```bash
cd frontend
npm ci
npm run build
sudo rsync -a --delete dist/ /opt/purchase-plan/frontend/
sudo chown -R purchase:purchase /opt/purchase-plan/frontend
```

开发环境使用 `npm run dev`，Vite 在 `5173` 提供页面并把 `/api` 代理到 `8080`；生产环境只发布 `dist/`，不运行 Vite 开发服务器。

## 6. Nginx、HTTPS 和上传目录

复制 `nginx/purchase-plan.conf` 到 `/etc/nginx/sites-available/purchase-plan.conf`，将 `server_name`、证书路径替换为真实值并启用站点。配置包含 SPA 回退、`/api` 反向代理、20 MB 请求限制和上传下载路径。

```bash
sudo ln -sfn /etc/nginx/sites-available/purchase-plan.conf /etc/nginx/sites-enabled/purchase-plan.conf
sudo nginx -t
sudo systemctl reload nginx
```

使用 Certbot 时先确保 DNS 已指向服务器，再申请证书；续期后执行 `systemctl reload nginx`。生产必须把 80 重定向到 HTTPS，`CORS_ALLOWED_ORIGINS` 也必须使用同一 HTTPS 域名。

上传目录必须可由 `purchase` 写入，但不要让 Nginx 直接列目录：

```bash
sudo chown -R purchase:purchase /opt/purchase-plan/uploads
sudo chmod 0750 /opt/purchase-plan/uploads
```

## 7. 健康检查、日志和常用运维

```bash
curl -fsS https://purchase.example.com/actuator/health
sudo journalctl -u purchase-plan -n 100 --no-pager
sudo tail -f /var/log/purchase-plan/application.log
sudo tail -f /var/log/nginx/access.log /var/log/nginx/error.log
```

健康检查应返回 `{"status":"UP"}`。应用接口前缀为 `/api`，上传接口为 `POST /api/uploads`，单文件默认 10 MB、单请求默认 20 MB。

## 8. 备份和恢复

将 `scripts/` 复制到服务器后使用 `scripts/db-backup.sh` 备份数据库；该脚本从环境变量读取连接信息，不把密码写入命令行历史：

```bash
sudo install -d -o purchase -g purchase /opt/purchase-plan/scripts
sudo install -o purchase -g purchase -m 0750 scripts/db-backup.sh scripts/db-restore.sh /opt/purchase-plan/scripts/
sudo -u purchase /opt/purchase-plan/scripts/db-backup.sh
sudo systemctl stop purchase-plan
sudo -u purchase /opt/purchase-plan/scripts/db-restore.sh /var/backups/purchase-plan/purchase_plan_YYYYmmdd_HHMMSS.sql.gz
sudo systemctl start purchase-plan
```

数据库备份不包含上传文件；请同时对 `/opt/purchase-plan/uploads` 做定期、加密、异地备份，并定期演练恢复。

## 9. 升级与回滚

升级前先备份数据库和上传目录，构建新 JAR 到新的 `releases/` 文件，执行 `deploy/deploy.sh` 或手工切换 `current/app.jar`，再检查健康接口。回滚时停止服务，将符号链接指回上一版本并启动：

```bash
sudo systemctl stop purchase-plan
sudo ln -sfn /opt/purchase-plan/releases/purchase-plan-backend-上一版本.jar /opt/purchase-plan/current/app.jar
sudo systemctl start purchase-plan
curl -fsS https://purchase.example.com/actuator/health
```

前端发布目录使用 `frontend/releases/<版本>/` 保留上一版本；发现静态资源异常时恢复目录并 `systemctl reload nginx`。

## 10. 故障排查

* 服务无法启动：检查 `systemctl status`、`journalctl`，确认 JDK 17、JAR 路径和 env 文件权限。
* 数据库连接失败：确认 MySQL 监听地址、账号主机部分、`DB_URL` 参数和防火墙；不要把密码写入日志。
* Redis 连接失败：执行 `redis-cli -u "$REDIS_URL" ping`，确认密码和 TLS 参数；当前业务不是所有流程都强依赖 Redis。
* 502：确认后端监听 `127.0.0.1:8080`，检查 Nginx `proxy_pass` 和本机防火墙。
* 页面刷新 404：确认 Nginx `try_files ... /index.html` 和 `root` 指向 `frontend` 发布目录。
* 上传失败：检查 `UPLOAD_DIRECTORY`、`purchase` 写权限、Nginx 20 MB 限制和允许 MIME 类型。
* CORS：确认前端域名与 `CORS_ALLOWED_ORIGINS` 完全一致，不要在生产使用 `*`。
* 磁盘满：检查 `df -h`、日志滚动、上传目录和备份保留策略。
