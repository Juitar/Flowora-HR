# Flowora-HR

HRMS 前后端项目骨架。需求与接口设计以 `HRMS-Docks/定稿文档` 为准。

## 技术基线

- 后端：Java 21、Spring Boot 3.5、Spring Security、MyBatis-Plus、MySQL、Redis、Flyway、MinIO
- 前端：React 18、TypeScript 5、Vite 5、React Router 6、Ant Design 5、Axios、Zustand、AntV G2

## 目录

- `backend/`：Spring Boot 标准 MVC 后端。
- `frontend/`：React 管理端。
- `deploy/`：本地依赖服务编排。

## 本地启动

1. 将 `backend/.env.example` 复制为 `backend/.env`，填入云 MySQL、Redis 和对象存储的连接信息；仓库维护者本地已配置时可跳过。
2. 在当前 PowerShell 会话临时指定 JDK 21 后启动后端：

   ```powershell
   $env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.10.7-hotspot'
   $env:Path = "$env:JAVA_HOME\bin;$env:Path"
   mvn spring-boot:run
   ```
3. 在 `frontend` 目录执行 `npm install`、`npm run dev`。

前端开发地址为 `http://localhost:5173`，后端为 `http://localhost:8080`。Vite 会将 `/api` 请求代理至后端。

## 前端演示模式

在 `frontend` 目录运行 `npm install` 后执行 `npm run dev:demo`，打开终端显示的地址。演示模式无需后端或账号，使用本地模拟身份和数据，Flora 支持简单问答与演示会话；会话保存在页面内存，刷新后清空。演示数据并未覆盖全部接口，业务写操作不会提交。普通 `npm run dev` 仍连接后端并使用正常鉴权，生产构建不会启用演示模式。

本机 Redis/MinIO 仅在需要时执行 `docker compose up -d`；云端 MySQL 不再由 Compose 启动。若 Redis 与对象存储也采用云服务，则不需要 Docker。

上述 PowerShell 设置只在当前终端有效，不会修改系统或用户环境变量。可先执行 `mvn -version`，确认输出为 Java 21。

## 云端环境注意事项

- 云数据库需使用 MySQL 8.4 或兼容版本，并在安全组/白名单中放行本机或部署服务器 IP。
- 不要提交 `application-cloud.yml`，账号、密码、连接串和对象存储密钥只保留在本地或部署平台的密钥管理中。
- 若云 MySQL 未启用 TLS，请按云服务商文档调整 JDBC 参数；生产环境不建议关闭 TLS。
