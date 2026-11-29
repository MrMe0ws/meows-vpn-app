package main

import "strings"

// Сетевые опции приложения (Android и Windows, общий путь addRouting → applyNetOptions):
//   ipPref   — какое семейство адресов предпочитать (DNS + прямые выходы), см. ipPrefOf;
//   fragment — дробить TLS ClientHello к серверу VPN (обход DPI), см. applyFragment.
// Опции Windows TUN (маршруты IPv6, kill switch) живут в conf.go (buildWinTunConfig).

const (
	prefV4   = "v4"
	prefV6   = "v6"
	prefAuto = "auto"
)

// ipPrefOf — выбранный режим и признак «задан явно» (поле ipPref есть в opts).
// Пусто/неизвестное значение → "v4". Явно заданное значение перекрывает то, что поставила подписка;
// если поле не пришло (старое приложение), подписка сохраняет свои queryStrategy/domainStrategy.
func ipPrefOf(o xkOpts) (mode string, explicit bool) {
	v := strings.ToLower(strings.TrimSpace(o.IpPref))
	switch v {
	case prefV6, prefAuto:
		return v, true
	}
	return prefV4, v != ""
}

// Значения Xray (проверены по infra/conf на закреплённом коммите):
//
//	dns.queryStrategy — только UseIP | UseIPv4 | UseIPv6 («предпочесть» там нет, поэтому v6/auto = UseIP);
//	freedom.domainStrategy — есть UseIPv4v6 / UseIPv6v4 («предпочесть с запасным вариантом»).
//	v4:   DNS UseIPv4,  прямые выходы UseIPv4   (только IPv4: в TUN IPv6 всё равно заблокирован)
//	v6:   DNS UseIP,    прямые выходы UseIPv6v4 (IPv6 в приоритете, при неудаче IPv4)
//	auto: DNS UseIP,    прямые выходы UseIP     (как отдаст DNS)
func ipStrategies(mode string) (dnsQS, freedomDS string) {
	switch mode {
	case prefV6:
		return "UseIP", "UseIPv6v4"
	case prefAuto:
		return "UseIP", "UseIP"
	}
	return "UseIPv4", "UseIPv4"
}

// applyNetOptions применяет ipPref и fragment к конфигу подписки (после addRoutingRules).
func applyNetOptions(obj map[string]any, o xkOpts) {
	applyIpPref(obj, o)
	if o.Fragment {
		applyFragment(obj)
	}
}

func applyIpPref(obj map[string]any, o xkOpts) {
	mode, explicit := ipPrefOf(o)
	dnsQS, freedomDS := ipStrategies(mode)

	dns, _ := obj["dns"].(map[string]any)
	if dns == nil {
		dns = map[string]any{"servers": []any{"1.1.1.1", "8.8.8.8"}}
		obj["dns"] = dns
	}
	if cur, _ := dns["queryStrategy"].(string); explicit || strings.TrimSpace(cur) == "" {
		dns["queryStrategy"] = dnsQS
	}
	if explicit { // у отдельного DNS-сервера своя queryStrategy сильнее общей
		servers, _ := dns["servers"].([]any)
		for _, s := range servers {
			if m, ok := s.(map[string]any); ok {
				if _, has := m["queryStrategy"]; has {
					m["queryStrategy"] = dnsQS
				}
			}
		}
	}

	outs, _ := obj["outbounds"].([]any)
	for _, x := range outs {
		m, ok := x.(map[string]any)
		if !ok || m["protocol"] != "freedom" {
			continue
		}
		// В Xray domainStrategy внутри freedom устарел (мигрируется в sockopt) — пишем сразу в streamSettings.sockopt.
		set, _ := m["settings"].(map[string]any)
		ss, _ := m["streamSettings"].(map[string]any)
		if ss == nil {
			ss = map[string]any{}
			m["streamSettings"] = ss
		}
		so, _ := ss["sockopt"].(map[string]any)
		if so == nil {
			so = map[string]any{}
			ss["sockopt"] = so
		}
		_, hasDS := set["domainStrategy"]
		_, hasTS := set["targetStrategy"]
		_, hasOT := m["targetStrategy"]
		_, hasSO := so["domainStrategy"]
		if explicit || !(hasDS || hasTS || hasOT || hasSO) {
			delete(set, "domainStrategy")
			delete(set, "targetStrategy")
			delete(m, "targetStrategy")
			so["domainStrategy"] = freedomDS
		}
	}
}

// Какие транспорты идут по TCP (маска finalmask.tcp применима) — остальные (kcp, quic, hysteria…) пропускаем.
var tcpTransports = map[string]bool{
	"": true, "tcp": true, "raw": true, "ws": true, "websocket": true,
	"httpupgrade": true, "grpc": true, "xhttp": true, "splithttp": true,
}

// applyFragment включает дробление TLS ClientHello на прокси-выходах (не на freedom/blackhole/dns).
// Используется `streamSettings.finalmask.tcp` с маской fragment (штатный способ на закреплённом коммите;
// fragment внутри freedom там помечен устаревшим). Параметры: packets=tlshello, length=100-200 байт, delay=10-20 мс.
// Пропускаем: UDP-транспорты, security не tls/reality, xhttp поверх h3, выходы с dialerProxy
// (ClientHello уходит внутри другого прокси) и выходы, где подписка уже задала свои tcp-маски.
func applyFragment(obj map[string]any) {
	outs, _ := obj["outbounds"].([]any)
	for _, x := range outs {
		m, ok := x.(map[string]any)
		if !ok || !fragmentable(m) {
			continue
		}
		ss, _ := m["streamSettings"].(map[string]any)
		fm, _ := ss["finalmask"].(map[string]any)
		if fm == nil {
			fm = map[string]any{}
			ss["finalmask"] = fm
		}
		fm["tcp"] = []any{map[string]any{
			"type": "fragment",
			"settings": map[string]any{
				"packets": "tlshello", "length": "100-200", "delay": "10-20",
			},
		}}
	}
}

func fragmentable(m map[string]any) bool {
	switch m["protocol"] {
	case "freedom", "blackhole", "dns", "loopback", "hysteria", nil:
		return false
	}
	ss, _ := m["streamSettings"].(map[string]any)
	if ss == nil {
		return false
	}
	net, _ := ss["network"].(string)
	if !tcpTransports[strings.ToLower(net)] {
		return false
	}
	sec, _ := ss["security"].(string)
	var tlsCfg map[string]any
	switch strings.ToLower(sec) {
	case "tls":
		tlsCfg, _ = ss["tlsSettings"].(map[string]any)
	case "reality":
	default:
		return false
	}
	if alpn, _ := tlsCfg["alpn"].([]any); containsStr(alpn, "h3") {
		return false // xhttp/http3 — это QUIC (UDP)
	}
	if so, _ := ss["sockopt"].(map[string]any); so != nil {
		if dp, _ := so["dialerProxy"].(string); dp != "" {
			return false
		}
	}
	if fm, _ := ss["finalmask"].(map[string]any); fm != nil {
		if masks, _ := fm["tcp"].([]any); len(masks) > 0 {
			return false
		}
	}
	return true
}

func containsStr(l []any, want string) bool {
	for _, e := range l {
		if s, _ := e.(string); strings.EqualFold(s, want) {
			return true
		}
	}
	return false
}
