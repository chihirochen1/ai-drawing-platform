#!/usr/bin/env bash
# 后端启动脚本：从 .env.local 读取邮件等敏感配置（该文件已被 git 忽略）
# 注意：必须在 back 目录下运行，保证 ./uploads 相对路径指向 back/uploads，
#       而不是 target/uploads（mvn clean 会删除 target，导致已上传图片丢失）
set -a
source "$(dirname "$0")/.env.local"
set +a

cd "$(dirname "$0")"
exec java -jar target/ai-drawing-server-2.0.0.jar
