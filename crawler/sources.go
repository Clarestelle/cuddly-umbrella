package crawler

import (
	"context"
	"encoding/json"
	"regexp"
	"strings"
)

// SourceList 源清單（遠端更新，改源不用發新版）
type SourceList struct {
	Version          int      `json:"version"`
	Updated          string   `json:"updated"`
	TelegramChannels []string `json:"telegram_channels"`
	Subscriptions    []string `json:"subscriptions"`
	Keywords         []string `json:"keywords"`
}

// DefaultSourceListURL 本 repo 的源清單（jsDelivr CDN）
const DefaultSourceListURL = "https://cdn.jsdelivr.net/gh/Clarestelle/cuddly-umbrella@main/sources/sources.json"

// FetchSourceList 拉取遠端源清單，失敗回退內建關鍵字
func (c *Crawler) FetchSourceList(ctx context.Context, url string) *SourceList {
	if url == "" {
		url = DefaultSourceListURL
	}
	text, err := c.fetch(ctx, url)
	if err == nil {
		var sl SourceList
		if json.Unmarshal([]byte(text), &sl) == nil && len(sl.Keywords) > 0 {
			Keywords = sl.Keywords
			return &sl
		}
	}
	return &SourceList{Version: 0, Keywords: Keywords, TelegramChannels: []string{"v2rayfree"}, Subscriptions: []string{"https://raw.githubusercontent.com/ermaozi/get_subscribe/main/subscribe/v2ray.txt"}}
}

var tgChannelRe = regexp.MustCompile(`t\.me/(?:s/)?([A-Za-z0-9_]{5,32})`)

// DiscoverTGChannels 從搜尋結果文本發現新 TG 頻道（一勞永逸的補源機制）
func DiscoverTGChannels(text string, known map[string]bool) []string {
	var found []string
	for _, m := range tgChannelRe.FindAllStringSubmatch(text, -1) {
		ch := strings.ToLower(m[1])
		if known[ch] || ch == "share" || ch == "joinchat" {
			continue
		}
		known[ch] = true
		found = append(found, ch)
	}
	return found
}

// RunPipeline 完整流程：拉源清單 → 搜尋引擎+TG+訂閱抓取 → 解析 → 測速 → 生成 YAML
func (c *Crawler) RunPipeline(ctx context.Context) (yaml string, alive int, err error) {
	sl := c.FetchSourceList(ctx, "")
	var nodes []Node
	// 穩定來源先跑（TG/訂閱），搜尋引擎後跑且受時間預算限制
	for _, ch := range sl.TelegramChannels {
		nodes = append(nodes, c.FetchTGChannelDeep(ctx, ch)...)
	}
	for _, sub := range sl.Subscriptions {
		nodes = append(nodes, c.FetchSubscription(ctx, sub)...)
	}
	if ctx.Err() == nil {
		nodes = append(nodes, c.SearchFromEngines(ctx)...)
	}
	var proxies []*Proxy
	for _, n := range nodes {
		if p, e := ParseNode(n.Link); e == nil && p.Server != "" && p.Port > 0 {
			proxies = append(proxies, p)
		}
	}
	aliveProxies := SpeedTest(proxies, 32)
	if len(aliveProxies) == 0 && len(proxies) > 0 {
		// 測速全滅時保留節點（可能是測速環境問題），讓 Clash 自己 url-test 篩
		aliveProxies = proxies
	}
	return ToClashYAML(aliveProxies), len(aliveProxies), nil
}
