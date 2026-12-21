package crawler

import (
	"fmt"
	"regexp"
	"strconv"
	"strings"
)

// OpenVPN 協議支援：解析 .ovpn 配置，轉 Clash (mihomo) openvpn outbound
// mihomo 已支援 type: openvpn

var (
	ovpnRemoteRe = regexp.MustCompile(`(?m)^remote\s+(\S+)\s+(\d+)(?:\s+(\w+))?`)
	ovpnProtoRe  = regexp.MustCompile(`(?m)^proto\s+(\w+)`)
	ovpnCipherRe = regexp.MustCompile(`(?m)^cipher\s+(\S+)`)
	ovpnAuthRe   = regexp.MustCompile(`(?m)^auth\s+(\S+)`)
)

// ParseOVPN 解析 .ovpn 文本為 Proxy
func ParseOVPN(name, text string) (*Proxy, error) {
	m := ovpnRemoteRe.FindStringSubmatch(text)
	if m == nil {
		return nil, fmt.Errorf("ovpn 缺少 remote")
	}
	port, _ := strconv.Atoi(m[2])
	proto := "udp"
	if len(m) > 3 && m[3] != "" {
		proto = strings.ToLower(m[3])
	} else if pm := ovpnProtoRe.FindStringSubmatch(text); pm != nil {
		proto = strings.ToLower(pm[1])
	}
	p := &Proxy{
		Name: name, Type: "openvpn", Server: m[1], Port: port,
		Network: proto, TLS: true,
	}
	if cm := ovpnCipherRe.FindStringSubmatch(text); cm != nil {
		p.Cipher = cm[1]
	}
	// CA/cert/key 內嵌區塊由配置生成時原樣帶入（見 OVPNConfig 欄位擴充）
	return p, nil
}

// IsOVPN 判斷文本是否為 OpenVPN 配置
func IsOVPN(text string) bool {
	return strings.Contains(text, "client") &&
		ovpnRemoteRe.MatchString(text)
}
