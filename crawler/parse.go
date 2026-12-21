package crawler

import (
	"encoding/base64"
	"encoding/json"
	"fmt"
	"net"
	"net/url"
	"strconv"
	"strings"
	"sync"
	"time"
)

// Proxy Clash 節點
type Proxy struct {
	Name     string
	Type     string // ss vmess trojan vless hysteria2
	Server   string
	Port     int
	Password string
	UUID     string
	Cipher   string
	AlterID  int
	Network  string
	TLS      bool
	SNI      string
	Latency  time.Duration // 測速結果，0=未測/不通
}

func b64decode(s string) (string, error) {
	s = strings.TrimSpace(s)
	if pad := len(s) % 4; pad != 0 {
		s += strings.Repeat("=", 4-pad)
	}
	for _, enc := range []*base64.Encoding{
		base64.StdEncoding, base64.URLEncoding,
		base64.RawStdEncoding, base64.RawURLEncoding,
	} {
		if b, err := enc.DecodeString(s); err == nil {
			return string(b), nil
		}
	}
	return "", fmt.Errorf("base64 解碼失敗")
}

// ParseNode 解析節點連結
func ParseNode(link string) (*Proxy, error) {
	switch {
	case strings.HasPrefix(link, "vmess://"):
		return parseVMess(link)
	case strings.HasPrefix(link, "ss://"):
		return parseSS(link)
	case strings.HasPrefix(link, "trojan://"),
		strings.HasPrefix(link, "vless://"),
		strings.HasPrefix(link, "hysteria2://"),
		strings.HasPrefix(link, "hy2://"):
		return parseURLStyle(link)
	}
	return nil, fmt.Errorf("不支援的協議: %s", link[:min(12, len(link))])
}

func parseVMess(link string) (*Proxy, error) {
	raw, err := b64decode(strings.TrimPrefix(link, "vmess://"))
	if err != nil {
		return nil, err
	}
	var v struct {
		Ps   string `json:"ps"`
		Add  string `json:"add"`
		Port any    `json:"port"`
		ID   string `json:"id"`
		Aid  any    `json:"aid"`
		Scy  string `json:"scy"`
		Net  string `json:"net"`
		TLS  string `json:"tls"`
		SNI  string `json:"sni"`
		Host string `json:"host"`
	}
	if err := json.Unmarshal([]byte(raw), &v); err != nil {
		return nil, err
	}
	port, _ := strconv.Atoi(fmt.Sprint(v.Port))
	aid, _ := strconv.Atoi(fmt.Sprint(v.Aid))
	name := v.Ps
	if name == "" {
		name = v.Add
	}
	return &Proxy{
		Name: name, Type: "vmess", Server: v.Add, Port: port,
		UUID: v.ID, AlterID: aid, Cipher: v.Scy,
		Network: v.Net, TLS: v.TLS == "tls", SNI: v.SNI,
	}, nil
}

func parseSS(link string) (*Proxy, error) {
	body := strings.TrimPrefix(link, "ss://")
	name := ""
	if i := strings.Index(body, "#"); i >= 0 {
		name, _ = url.QueryUnescape(body[i+1:])
		body = body[:i]
	}
	// SIP002: base64(method:password)@server:port 或舊式全 base64
	if !strings.Contains(body, "@") {
		decoded, err := b64decode(body)
		if err != nil {
			return nil, err
		}
		body = decoded
	}
	at := strings.LastIndex(body, "@")
	if at < 0 {
		return nil, fmt.Errorf("ss 格式錯誤")
	}
	userinfo, hostport := body[:at], body[at+1:]
	if decoded, err := b64decode(userinfo); err == nil && strings.Contains(decoded, ":") {
		userinfo = decoded
	}
	parts := strings.SplitN(userinfo, ":", 2)
	if len(parts) != 2 {
		return nil, fmt.Errorf("ss 認證格式錯誤")
	}
	host, portStr, err := net.SplitHostPort(hostport)
	if err != nil {
		return nil, err
	}
	port, _ := strconv.Atoi(portStr)
	if name == "" {
		name = host
	}
	return &Proxy{
		Name: name, Type: "ss", Server: host, Port: port,
		Cipher: parts[0], Password: parts[1],
	}, nil
}

func parseURLStyle(link string) (*Proxy, error) {
	u, err := url.Parse(link)
	if err != nil {
		return nil, err
	}
	port, _ := strconv.Atoi(u.Port())
	typ := u.Scheme
	if typ == "hy2" {
		typ = "hysteria2"
	}
	name, _ := url.QueryUnescape(u.Fragment)
	if name == "" {
		name = u.Hostname()
	}
	p := &Proxy{
		Name: name, Type: typ, Server: u.Hostname(), Port: port,
		SNI: u.Query().Get("sni"),
	}
	if typ == "vless" {
		p.UUID = u.User.Username()
		p.Network = u.Query().Get("type")
		p.TLS = u.Query().Get("security") == "tls" ||
			u.Query().Get("security") == "reality"
	} else {
		p.Password = u.User.Username()
		p.TLS = true
	}
	return p, nil
}

// SpeedTest TCP 連通測速（並發，逾時 3 秒）
func SpeedTest(proxies []*Proxy, concurrency int) []*Proxy {
	sem := make(chan struct{}, concurrency)
	var wg sync.WaitGroup
	for _, p := range proxies {
		wg.Add(1)
		go func(p *Proxy) {
			defer wg.Done()
			sem <- struct{}{}
			defer func() { <-sem }()
			start := time.Now()
			conn, err := net.DialTimeout("tcp",
				net.JoinHostPort(p.Server, strconv.Itoa(p.Port)),
				3*time.Second)
			if err == nil {
				p.Latency = time.Since(start)
				conn.Close()
			}
		}(p)
	}
	wg.Wait()
	var alive []*Proxy
	for _, p := range proxies {
		if p.Latency > 0 {
			alive = append(alive, p)
		}
	}
	return alive
}

// ToClashYAML 生成 Clash 配置
func ToClashYAML(proxies []*Proxy) string {
	var b strings.Builder
	b.WriteString("mixed-port: 7890\nallow-lan: false\nmode: rule\nlog-level: info\n\nproxies:\n")
	seen := map[string]int{}
	var names []string
	for _, p := range proxies {
		name := p.Name
		seen[name]++
		if seen[name] > 1 {
			name = fmt.Sprintf("%s-%d", name, seen[name])
		}
		names = append(names, name)
		fmt.Fprintf(&b, "  - name: %q\n    type: %s\n    server: %s\n    port: %d\n",
			name, p.Type, p.Server, p.Port)
		switch p.Type {
		case "ss":
			fmt.Fprintf(&b, "    cipher: %s\n    password: %q\n", p.Cipher, p.Password)
		case "vmess", "vless":
			fmt.Fprintf(&b, "    uuid: %s\n", p.UUID)
			if p.Type == "vmess" {
				cipher := p.Cipher
				if cipher == "" {
					cipher = "auto"
				}
				fmt.Fprintf(&b, "    alterId: %d\n    cipher: %s\n", p.AlterID, cipher)
			}
			if p.Network != "" {
				fmt.Fprintf(&b, "    network: %s\n", p.Network)
			}
			if p.TLS {
				b.WriteString("    tls: true\n")
			}
		case "trojan", "hysteria2":
			fmt.Fprintf(&b, "    password: %q\n", p.Password)
		}
		if p.SNI != "" {
			fmt.Fprintf(&b, "    sni: %s\n", p.SNI)
		}
	}
	b.WriteString("\nproxy-groups:\n  - name: AUTO\n    type: url-test\n    url: http://www.gstatic.com/generate_204\n    interval: 300\n    proxies:\n")
	for _, n := range names {
		fmt.Fprintf(&b, "      - %q\n", n)
	}
	b.WriteString("\nrules:\n  - MATCH,AUTO\n")
	return b.String()
}
