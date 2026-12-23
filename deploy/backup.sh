#!/usr/bin/env bash
# 博客全量备份：MySQL 元数据+正文冗余 + MongoDB 主正文 + 上传附件
# 用法：修改下方路径后加入 crontab，例如每天凌晨 3 点：
#   0 3 * * * /opt/blog/deploy/backup.sh >> /var/log/blog-backup.log 2>&1
set -euo pipefail

BACKUP_DIR="${BLOG_BACKUP_DIR:-/var/backups/blog}"
KEEP_DAYS="${BLOG_BACKUP_KEEP_DAYS:-14}"
UPLOAD_DIR="${BLOG_UPLOAD_DIR:-/var/www/blog/uploads}"
MYSQL_DB="${MYSQL_DB:-blog}"
MYSQL_USER="${MYSQL_USER:-root}"
MONGODB_URI="${MONGODB_URI:-mongodb://localhost:27018/blog}"
STAMP="$(date +%Y%m%d-%H%M%S)"
TARGET="$BACKUP_DIR/$STAMP"

mkdir -p "$TARGET"

echo "[$(date)] 备份开始: $TARGET"

# MySQL：--single-transaction 保证 InnoDB 一致性，不锁表
mysqldump --single-transaction --quick --routines --triggers \
  -u "$MYSQL_USER" -p"${MYSQL_PASSWORD:-}" "$MYSQL_DB" \
  | gzip > "$TARGET/mysql.sql.gz"

# MongoDB：正文主存储
mongodump --uri="$MONGODB_URI" --archive --gzip > "$TARGET/mongodb.archive.gz"

# 上传的图片与音频
if [ -d "$UPLOAD_DIR" ]; then
  tar -czf "$TARGET/uploads.tar.gz" -C "$(dirname "$UPLOAD_DIR")" "$(basename "$UPLOAD_DIR")"
fi

# 清理过期备份（仅删本目录下 14 天前的 blog 备份目录）
find "$BACKUP_DIR" -maxdepth 1 -mindepth 1 -type d -name '20*' -mtime +"$KEEP_DAYS" -exec rm -rf {} +

echo "[$(date)] 备份完成"
