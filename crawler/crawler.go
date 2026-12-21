// Package crawler：Clash 內嵌節點抓取核心
// 來源：國際搜尋引擎（發現新源）+ Telegram 公開頻道（穩定產出）
// 設計：一勞永逸——多源冗餘、健康度評分、失效淘汰、自動發現
package crawler

import (
	"context"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"regexp"
	"strings"
	"sync"
	"time"
)

// SearchEngine 搜尋引擎定義
type SearchEngine struct {
	Name     string
	URLTpl   string // %s = 關鍵字（已 URL 編碼）
	Interval time.Duration
}

// Engines 國際搜尋引擎清單（輪換使用，分散頻率）
var Engines = []SearchEngine{
	{"Google", "https://www.google.com/search?q=%s", 3 * time.Second},
	{"Bing", "https://www.bing.com/search?q=%s", 3 * time.Second},
	{"DuckDuckGo", "https://html.duckduckgo.com/html/?q=%s", 2 * time.Second},
	{"Brave", "https://search.brave.com/search?q=%s", 3 * time.Second},
	{"Yandex", "https://yandex.com/search/?text=%s", 3 * time.Second},
	{"Ecosia", "https://www.ecosia.org/search?q=%s", 3 * time.Second},
	{"Mojeek", "https://www.mojeek.com/search?q=%s", 2 * time.Second},
	{"Qwant", "https://www.qwant.com/?q=%s", 3 * time.Second},
	{"Yahoo", "https://search.yahoo.com/search?p=%s", 3 * time.Second},
	{"Startpage", "https://www.startpage.com/sp/search?query=%s", 3 * time.Second},
}

// Keywords 關鍵字池（中英輪換）
var Keywords = []string{
	"vmess 免費節點 訂閱", "trojan free nodes subscription",
	"ss ssr 節點分享", "vless hysteria2 free proxy list",
	"免費機場 節點", "clash 訂閱地址 免費",
	"telegram 節點頻道 vmess", "free v2ray nodes today",
}

// Node 抓到的節點連結
type Node struct {
	Link   string // ss:// vmess:// trojan:// vless:// hysteria2://
	Source string // 來源（引擎名或 TG 頻道）
}

var nodeRe = regexp.MustCompile(
	`(ss|ssr|vmess|trojan|vless|hysteria2|hy2)://[A-Za-z0-9+/=_@.:%\-?&,#]+`)

// SourceHealth 源健康度
type SourceHealth struct {
	Success int
	Fail    int
	Nodes   int
}

func (h *SourceHealth) Score() float64 {
	total := h.Success + h.Fail
	if total == 0 {
		return 0.5
	}
	return float64(h.Success) / float64(total)
}

// Crawler 抓取器
type Crawler struct {
	Client  *http.Client
	Health  map[string]*SourceHealth
	mu      sync.Mutex
	seen    map[string]bool
}

func New() *Crawler {
	return &Crawler{
		Client: &http.Client{Timeout: 2 * time.Second},
		Health: map[string]*SourceHealth{},
		seen:   map[string]bool{},
	}
}

func (c *Crawler) fetch(ctx context.Context, rawURL string) (string, error) {
	req, err := http.NewRequestWithContext(ctx, "GET", rawURL, nil)
	if err != nil {
		return "", err
	}
	req.Header.Set("User-Agent",
		"Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
	resp, err := c.Client.Do(req)
	if err != nil {
		return "", err
	}
	defer resp.Body.Close()
	if resp.StatusCode != 200 {
		return "", fmt.Errorf("HTTP %d", resp.StatusCode)
	}
	body, err := io.ReadAll(io.LimitReader(resp.Body, 2<<20))
	return string(body), err
}

func (c *Crawler) record(source string, ok bool, nodes int) {
	c.mu.Lock()
	defer c.mu.Unlock()
	h, exists := c.Health[source]
	if !exists {
		h = &SourceHealth{}
		c.Health[source] = h
	}
	if ok {
		h.Success++
		h.Nodes += nodes
	} else {
		h.Fail++
	}
}

func (c *Crawler) extract(text, source string) []Node {
	var out []Node
	for _, link := range nodeRe.FindAllString(text, -1) {
		link = strings.TrimRight(link, ".,;)")
		c.mu.Lock()
		if c.seen[link] {
			c.mu.Unlock()
			continue
		}
		c.seen[link] = true
		c.mu.Unlock()
		out = append(out, Node{Link: link, Source: source})
	}
	return out
}

// SearchFromEngines 輪換搜尋引擎抓節點
func (c *Crawler) SearchFromEngines(ctx context.Context) []Node {
	var all []Node
	for i, eng := range Engines {
		kw := Keywords[i%len(Keywords)]
		text, err := c.fetch(ctx, fmt.Sprintf(eng.URLTpl, url.QueryEscape(kw)))
		if err != nil {
			c.record(eng.Name, false, 0)
			continue
		}
		nodes := c.extract(text, eng.Name)
		// 深層：跟進結果連結抓頁面內節點
		links := extractLinks(text, 300)
		var mu sync.Mutex
		var wg sync.WaitGroup
		sem := make(chan struct{}, 16)
		for _, link := range links {
			if ctx.Err() != nil {
				break
			}
			wg.Add(1)
			go func(link string) {
				defer wg.Done()
				sem <- struct{}{}
				defer func() { <-sem }()
				got := c.DeepFetch(ctx, link, eng.Name)
				mu.Lock()
				nodes = append(nodes, got...)
				mu.Unlock()
			}(link)
		}
		wg.Wait()
		c.record(eng.Name, true, len(nodes))
		all = append(all, nodes...)
		select {
		case <-ctx.Done():
			return all
		case <-time.After(eng.Interval):
		}
	}
	return all
}

// FetchTGChannel 抓 Telegram 公開頻道（網頁預覽）
func (c *Crawler) FetchTGChannel(ctx context.Context, channel string) []Node {
	text, err := c.fetch(ctx, "https://t.me/s/"+channel)
	if err != nil {
		c.record("tg:"+channel, false, 0)
		return nil
	}
	nodes := c.extract(text, "tg:"+channel)
	c.record("tg:"+channel, true, len(nodes))
	return nodes
}

// FetchSubscription 抓訂閱地址（base64 或明文節點列表）
func (c *Crawler) FetchSubscription(ctx context.Context, subURL string) []Node {
	text, err := c.fetch(ctx, subURL)
	if err != nil {
		c.record(subURL, false, 0)
		return nil
	}
	nodes := c.extract(text, subURL)
	c.record(subURL, true, len(nodes))
	return nodes
}
