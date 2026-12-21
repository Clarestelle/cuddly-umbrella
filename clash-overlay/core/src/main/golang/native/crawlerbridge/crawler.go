// Package crawlerbridge：把抓取核心接進 Clash 內核
// Kotlin 層透過 JNI 呼叫 CrawlNodes，取得生成的 Clash YAML
package crawlerbridge

import (
	"context"
	"time"

	"cfa/crawler"
)

// CrawlNodes 執行完整抓取管線，回傳 YAML 與可用節點數
func CrawlNodes(timeout time.Duration) (string, int, error) {
	ctx, cancel := context.WithTimeout(context.Background(), timeout)
	defer cancel()
	return crawler.New().RunPipeline(ctx)
}
