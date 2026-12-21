#!/bin/bash
# 把抓取核心套用到 ClashMetaForAndroid 原始碼
# 用法：./apply.sh /path/to/ClashMetaForAndroid
set -e
CMFA="$1"
if [ -z "$CMFA" ]; then echo "用法: $0 <ClashMetaForAndroid路徑>"; exit 1; fi
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
mkdir -p "$CMFA/core/src/main/golang/crawler"
cp "$ROOT"/crawler/*.go "$CMFA/core/src/main/golang/crawler/"
cp -r "$ROOT/clash-overlay/core/src/main/golang/native/crawlerbridge" \
  "$CMFA/core/src/main/golang/native/"
echo "✅ 抓取核心已套用。下一步：在 native/main.go 加 JNI 匯出 crawlNodes，Kotlin 主畫面加按鈕。"
