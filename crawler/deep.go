package crawler

import (
	"context"
	"net/url"
	"regexp"
	"strings"
)

// 深層抓取：搜尋結果頁 → 跟進連結 → 頁面內提取節點/訂閱地址
// 節點幾乎不在搜尋結果頁表面，必須往深一層

var (
	hrefRe = regexp.MustCompile(`href=["'](https?://[^"'\s<>]+)["']`)
	// 訂閱地址特徵：含 subscribe/sub/clash/v2ray 等路徑的 URL
	subURLRe = regexp.MustCompile(
		`https?://[^\s"'<>]+(?:subscribe|/sub|clash|v2ray|trojan|vmess)[^\s"'<>]*`)
)

// extractLinks 從 HTML 提取連結（去重、過濾搜尋引擎自身與靜態資源）
func extractLinks(html string, limit int) []string {
	seen := map[string]bool{}
	var out []string
	for _, m := range hrefRe.FindAllStringSubmatch(html, -1) {
		link := strings.ReplaceAll(m[1], "&amp;", "&")
		if seen[link] {
			continue
		}
		seen[link] = true
		u, err := url.Parse(link)
		if err != nil {
			continue
		}
		host := u.Hostname()
		if strings.Contains(host, "google.") || strings.Contains(host, "bing.") ||
			strings.Contains(host, "duckduckgo.") || strings.Contains(host, "brave.") ||
			strings.Contains(host, "yandex.") || strings.Contains(host, "ecosia.") ||
			strings.Contains(host, "mojeek.") || strings.Contains(host, "qwant.") ||
			strings.Contains(host, "yahoo.") || strings.Contains(host, "startpage.") {
			continue
		}
		path := strings.ToLower(u.Path)
		if strings.HasSuffix(path, ".css") || strings.HasSuffix(path, ".js") ||
			strings.HasSuffix(path, ".png") || strings.HasSuffix(path, ".jpg") ||
			strings.HasSuffix(path, ".ico") || strings.HasSuffix(path, ".svg") {
			continue
		}
		out = append(out, link)
		if len(out) >= limit {
			break
		}
	}
	return out
}

// DeepFetch 跟進一個頁面：提取節點 + 頁內訂閱地址再抓一層
func (c *Crawler) DeepFetch(ctx context.Context, pageURL, source string) []Node {
	text, err := c.fetch(ctx, pageURL)
	if err != nil {
		return nil
	}
	nodes := c.extract(text, source)
	// 頁內訂閱地址再深一層
	for _, sub := range subURLRe.FindAllString(text, 5) {
		if ctx.Err() != nil {
			break
		}
		nodes = append(nodes, c.FetchSubscription(ctx, sub)...)
	}
	// 發現新 TG 頻道順手抓
	known := map[string]bool{}
	for _, ch := range DiscoverTGChannels(text, known) {
		if ctx.Err() != nil {
			break
		}
		nodes = append(nodes, c.FetchTGChannel(ctx, ch)...)
	}
	return nodes
}

// FetchTGChannelDeep TG 頻道翻頁抓取（往前翻 3 頁）
func (c *Crawler) FetchTGChannelDeep(ctx context.Context, channel string) []Node {
	var all []Node
	pageURL := "https://t.me/s/" + channel
	for page := 0; page < 3; page++ {
		text, err := c.fetch(ctx, pageURL)
		if err != nil {
			break
		}
		all = append(all, c.extract(text, "tg:"+channel)...)
		// 找翻頁連結 ?before=<id>
		m := regexp.MustCompile(`href="(/s/` + channel + `\?before=\d+)"`).
			FindStringSubmatch(text)
		if m == nil || ctx.Err() != nil {
			break
		}
		pageURL = "https://t.me" + m[1]
	}
	c.record("tg:"+channel, len(all) > 0, len(all))
	return all
}
