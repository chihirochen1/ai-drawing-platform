#!/usr/bin/env bash
# 后端启动脚本：从 .env.local 读取邮件等敏感配置（该文件已被 git 忽略）
set -a
source "$(dirname "$0")/.env.local"
set +a

cd "$(dirname "$0")/target"
exec java -jar ai-drawing-server-2.0.0.jar
