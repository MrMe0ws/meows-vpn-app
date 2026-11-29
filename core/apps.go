package main

import "strings"

// cleanApps — имена процессов из настроек без пустых строк (для правил `process`).
func cleanApps(list []string) []any {
	apps := []any{}
	for _, a := range list {
		if a = strings.TrimSpace(a); a != "" {
			apps = append(apps, a)
		}
	}
	return apps
}

// appsOnlyRules — режим appsMode=only («через VPN только эти программы», Windows):
//  1. блок рекламы (если включён) — выше всего, чтобы реклама не уходила и «напрямую»;
//  2. программы из apps → VPN (балансировщик подписки или первый прокси);
//  3. всё остальное → напрямую.
//
// Правила «всегда напрямую» (VkusVill, 77.88.8.8) стоят в addRouting выше этих и остаются в силе.
// DNS-правило TUN (порт 53 → xk-dns-out) ставится buildTunConfig ещё выше, поэтому DNS не ломается.
func appsOnlyRules(apps []any, o xkOpts, direct, block string, proxyRule map[string]any) []any {
	var rules []any
	if o.BlockAds && block != "" {
		rules = append(rules, map[string]any{"type": "field", "domain": []any{"geosite:category-ads", "geosite:win-spy"}, "outboundTag": block})
	}
	toProxy := map[string]any{"type": "field", "process": apps}
	for k, v := range proxyRule {
		toProxy[k] = v
	}
	return append(rules, toProxy, map[string]any{"type": "field", "network": "tcp,udp", "outboundTag": direct})
}
