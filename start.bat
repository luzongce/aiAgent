@echo off
chcp 65001 >nul
echo.
echo 🚀 启动 Java AI Agent 服务...
echo.

REM 检查 Docker 是否安装
where docker >nul 2>nul
if %errorlevel% neq 0 (
    echo ❌ Docker 未安装，请先安装 Docker
    pause
    exit /b 1
)

REM 检查 docker-compose 是否安装
where docker-compose >nul 2>nul
if %errorlevel% neq 0 (
    echo ❌ docker-compose 未安装，请先安装
    pause
    exit /b 1
)

REM 构建并启动所有服务
echo 📦 构建并启动 MySQL、Redis、Java AI Agent 和 Nginx...
docker-compose up -d --build

REM 等待服务启动
echo.
echo ⏳ 等待服务启动...
timeout /t 30 /nobreak >nul

REM 检查服务状态
echo.
echo 📊 服务状态：
docker-compose ps

echo.
echo ✅ 启动完成！
echo.
echo 📝 访问地址：
echo    - 前端：http://localhost
echo    - 后端 API: http://localhost:8080
echo    - Actuator 健康检查：http://localhost:8080/actuator/health
echo.
echo 🗄️  数据库信息：
echo    - MySQL: localhost:3306
echo    - 用户名：root
echo    - 密码：asdlkj4658
echo    - 数据库名：aiagent
echo.
echo 💾 Redis 信息：
echo    - Redis: localhost:6379
echo.
echo 📋 常用命令：
echo    - 查看日志：docker-compose logs -f java-ai-agent
echo    - 停止服务：docker-compose down
echo    - 重启服务：docker-compose restart
echo.
pause
