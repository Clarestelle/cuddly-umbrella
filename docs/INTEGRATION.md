# 嵌入 ClashMetaForAndroid 整合方案

## 底層結構（已查證）
ClashMetaForAndroid 模組：app（UI）/ core（JNI+Go 內核）/ service（VPN+Profile）/ design / common
Go 內核在 core/src/main/golang（cfa 模組，mihomo 以 replace 指向本地）
建置：GolangBuildTask 編 Go → CMake 連結 → libclash.so；JDK 11+、Android SDK、CMake、Golang

## 整合方式（最小侵入）
1. 把本 repo crawler/ 套件複製到 core/src/main/golang/crawler/
2. 在 native 橋接層新增 JNI 匯出：crawlNodes() 回傳生成的 Clash YAML 字串
3. Kotlin 層：主畫面加「自動抓取節點」按鈕，呼叫 JNI 後把 YAML 存為新 Profile 並啟用
4. 設定開關：啟動時自動抓取、定時更新（WorkManager）

## 建置與 CI
- GitHub Actions：JDK 17 + Go + Android SDK + NDK，assembleMeta-AlphaDebug
- 沿用她的規則：debug 用她的簽名（Secrets）、versionCode 自動疊加、APK 檔名每次不同、只出 debug
- workflow 檔需她手動加入（GitHub App 無 workflows 權限）

## 待辦
- [ ] fork ClashMetaForAndroid 進 cuddly-umbrella（或以 submodule 引用）
- [ ] crawler 套件搬入 core golang 模組並接 JNI
- [ ] Kotlin UI 按鈕 + Profile 寫入
- [ ] CI workflow 文字給她手動加
