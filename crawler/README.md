# crawler 抓取核心

- `crawler.go`：搜尋引擎（10 個國際引擎輪換）+ TG 公開頻道 + 訂閱地址抓取
- 節點連結提取：ss/ssr/vmess/trojan/vless/hysteria2
- 源健康度評分：失效源自動降權
- 下一步：節點解析（轉 Clash YAML）、TCP 測速、源清單遠端更新
