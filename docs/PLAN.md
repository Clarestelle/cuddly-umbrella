# 計畫：Clash 內嵌 proxypool 自抓節點

## 目標
打開 App 即自動抓取、測速、生成 Clash 配置，無需外部訂閱。

## 抓取源「一勞永逸」設計（核心）
單一源必死，靠機制長久：
1. 多源冗餘：TG 頻道、公開訂閱、GitHub 公開節點庫、網頁模糊抓取，同時跑
2. 源清單遠端更新：源列表放在本 repo，App 定期拉取最新源清單（改源不用發新版）
3. 源健康度評分：每個源統計抓到節點數/可用率，連續失效自動降權淘汰
4. 新源自動發現：從 GitHub 搜尋公開節點庫、TG 頻道目錄補充新源
5. 節點層測速：TCP 連通 + 延遲測試，只留可用，自動分組 url-test

## 架構
- 底層：fork ClashMetaForAndroid（Kotlin UI + Go 內核 mihomo）
- 抓取：proxypool 核心邏輯移植（Go），編入內核或獨立模組
- 配置生成：抓取結果轉 Clash YAML，寫入 App 配置目錄，熱重載

## 階段
1. 源清單格式 + 遠端更新機制
2. 抓取模組（訂閱解析 SS/SSR/VMess/Trojan/VLESS/Hysteria2）
3. 測速去重 + 配置生成
4. 嵌入 Clash 安卓版 UI（一鍵抓取按鈕、自動更新開關）
5. CI 出 debug APK（沿用她的簽名與自動版本號規則）

## 風險
- 公開免費節點品質參差、壽命短（靠測速篩選緩解）
- fork 維護：官方更新需定期合併
- 抓取源需社群維護（靠遠端清單降低成本）

## 抓取源來源（2026-12-20 她指定）
- 搜尋引擎：Google / Bing 搜尋公開節點頁面與訂閱地址
  - 注意：搜尋引擎有反爬與頻率限制，需節流、快取結果、輪換關鍵字
  - 關鍵字池：vmess/trojan/ss 訂閱、免費節點、proxy list 等中英關鍵字
- Telegram 頻道：公開頻道網頁預覽（t.me/s/<channel>）抓取節點訊息
  - 頻道清單遠端更新，新頻道從搜尋引擎結果自動發現補充
- 兩者互補：搜尋引擎負責發現新源，TG 頻道負責穩定產出

## 搜尋引擎清單（國際，2026-12-20 她指定多來幾個）
Google、Bing、DuckDuckGo、Brave Search、Yandex、Ecosia、Mojeek、Qwant、Yahoo Search、Startpage
- 輪換使用、分散頻率，避免單一引擎反爬封鎖
- 每個引擎獨立節流與失敗退避，健康度評分同源機制
