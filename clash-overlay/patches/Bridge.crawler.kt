// 加到 core/src/main/java/com/github/kr328/clash/core/bridge/Bridge.kt 的 Bridge 物件內
// 自動抓取節點：回傳生成的 Clash YAML（空字串=失敗）
external fun nativeCrawlNodes(timeoutSeconds: Int): String
