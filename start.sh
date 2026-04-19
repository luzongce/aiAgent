#!/bin/bash

echo "🚀 启动 Java AI Agent 服务..."

# 检查 Docker 是否安装
if ! command -v docker &> /dev/null; then
    echo "❌ Docker 未安装，请先安装 Docker"
    exit 1
fi

# 检查 docker-compose 是否安装
if ! command -v docker-compose &> /dev/null; then
    echo "❌ docker-compose 未安装，请先安装"
    exit 1
fi

# 构建并启动所有服务
echo "📦 构建并启动 MySQL、Redis、Java AI Agent 和 Nginx..."
docker-compose up -d --build

# 等待服务启动
echo "⏳ 等待服务启动..."
sleep 30

# 检查服务状态
echo "📊 服务状态："
docker-compose ps

echo ""
echo "✅ 启动完成！"
echo ""
echo "📝 访问地址："
echo "   - 前端：http://localhost"
echo "   - 后端 API: http://localhost:8080"
echo "   - Actuator 健康检查：http://localhost:8080/actuator/health"
echo ""
echo "🗄️  数据库信息："
echo "   - MySQL: localhost:3306"
echo "   - 用户名：root"
echo "   - 密码：asdlkj4658"
echo "   - 数据库名：aiagent"
echo ""
echo "💾 Redis 信息："
echo "   - Redis: localhost:6379"
echo ""
echo "📋 常用命令："
echo "   - 查看日志：docker-compose logs -f java-ai-agent"
echo "   - 停止服务：docker-compose down"
echo "   - 重启服务：docker-compose restart"
echo ""
