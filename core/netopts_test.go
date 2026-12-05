package main

import (
	"bytes"
	"encoding/json"
	"strings"
	"testing"

	"github.com/xtls/xray-core/core"
)

// Тесты сетевых опций (ipPref, fragment, appsMode, killSwitch). Запуск — см. docs/features/net-options.md.

func buildFor(t *testing.T, o xkOpts) (map[string]any, string) {
	t.Helper()
	obj, _, err := pickConfig([]byte(sample))
	if err != nil {
		t.Fatal(err)
	}
	addRouting(obj, o)
	sanitizeGeo(obj, "/root/ios/assets-trim")
	b, err := buildTunConfig(obj)
	if err != nil {
		t.Fatal(err)
	}
	if _, err := core.LoadConfig("json", bytes.NewReader(b)); err != nil {
		t.Fatal(err)
	}
	var out map[string]any
	_ = json.Unmarshal(b, &out)
	return out, string(b)
}

func TestIpPrefStrategies(t *testing.T) {
	for _, c := range []struct{ pref, dns, free string }{
		{"", "UseIPv4", "UseIPv4"}, {"junk", "UseIPv4", "UseIPv4"}, {"v4", "UseIPv4", "UseIPv4"},
		{"v6", "UseIP", "UseIPv6v4"}, {"auto", "UseIP", "UseIP"},
	} {
		obj, s := buildFor(t, xkOpts{NoVV: true, IpPref: c.pref})
		if got := obj["dns"].(map[string]any)["queryStrategy"]; got != c.dns {
			t.Fatalf("%q: dns queryStrategy %v, want %s", c.pref, got, c.dns)
		}
		if !strings.Contains(s, `"sockopt":{"domainStrategy":"`+c.free+`"`) {
			t.Fatalf("%q: freedom domainStrategy %s not found in %s", c.pref, c.free, s)
		}
	}
}

func TestIpPrefKeepsSubscriptionWhenAbsent(t *testing.T) {
	obj, _, _ := pickConfig([]byte(strings.Replace(sample, `"dns":{"servers":["1.1.1.1"]}`, `"dns":{"servers":["1.1.1.1"],"queryStrategy":"UseIPv6"}`, 1)))
	addRouting(obj, xkOpts{NoVV: true})
	if got := obj["dns"].(map[string]any)["queryStrategy"]; got != "UseIPv6" {
		t.Fatalf("subscription queryStrategy must stay without ipPref, got %v", got)
	}
	addRouting(obj, xkOpts{NoVV: true, IpPref: "v4"})
	if got := obj["dns"].(map[string]any)["queryStrategy"]; got != "UseIPv4" {
		t.Fatalf("explicit ipPref must override, got %v", got)
	}
}

func TestFragment(t *testing.T) {
	_, off := buildFor(t, xkOpts{NoVV: true})
	if strings.Contains(off, "finalmask") {
		t.Fatal("fragment must be off by default")
	}
	obj, on := buildFor(t, xkOpts{NoVV: true, Fragment: true})
	for _, want := range []string{`"type":"fragment"`, `"packets":"tlshello"`, `"length":"100-200"`, `"delay":"10-20"`} {
		if !strings.Contains(on, want) {
			t.Fatalf("missing %s in %s", want, on)
		}
	}
	for _, x := range obj["outbounds"].([]any) {
		m := x.(map[string]any)
		ss, _ := m["streamSettings"].(map[string]any)
		_, has := ss["finalmask"]
		if (m["tag"] == "proxy") != has {
			t.Fatalf("finalmask only on the proxy outbound, tag=%v has=%v", m["tag"], has)
		}
	}
}

func TestFragmentSkips(t *testing.T) {
	mk := func(ss string) map[string]any {
		var m map[string]any
		if err := json.Unmarshal([]byte(`{"protocol":"vless","tag":"p","streamSettings":`+ss+`}`), &m); err != nil {
			t.Fatal(err)
		}
		return m
	}
	for ss, want := range map[string]bool{
		`{"network":"tcp","security":"reality"}`:                                     true,
		`{"network":"ws","security":"tls"}`:                                          true,
		`{"network":"grpc","security":"tls"}`:                                        true,
		`{"network":"xhttp","security":"tls","tlsSettings":{"alpn":["h2"]}}`:         true,
		`{"network":"xhttp","security":"tls","tlsSettings":{"alpn":["h3"]}}`:         false,
		`{"network":"kcp","security":"none"}`:                                        false,
		`{"network":"quic","security":"tls"}`:                                        false,
		`{"network":"tcp","security":"none"}`:                                        false,
		`{"network":"tcp","security":"tls","sockopt":{"dialerProxy":"x"}}`:           false,
		`{"network":"tcp","security":"tls","finalmask":{"tcp":[{"type":"sudoku"}]}}`: false,
	} {
		if got := fragmentable(mk(ss)); got != want {
			t.Fatalf("%s: got %v want %v", ss, got, want)
		}
	}
	for _, p := range []string{"freedom", "blackhole", "dns", "hysteria"} {
		if fragmentable(map[string]any{"protocol": p, "streamSettings": map[string]any{"network": "tcp", "security": "tls"}}) {
			t.Fatalf("%s must be skipped", p)
		}
	}
}

func TestAppsBypassIsDefault(t *testing.T) {
	_, s := buildFor(t, xkOpts{NoVV: true, Apps: []string{"a.exe"}})
	if !strings.Contains(s, `"process":["a.exe"]`) {
		t.Fatal("no process rule: " + s)
	}
	if strings.Contains(s, `"network":"tcp,udp","outboundTag":"direct"`) {
		t.Fatal("bypass mode must not add a catch-all direct")
	}
}

func TestAppsOnly(t *testing.T) {
	// без sanitizeGeo: он выбросил бы правила с geosite, которых нет в тестовых данных
	obj, _, _ := pickConfig([]byte(sample))
	addRouting(obj, xkOpts{NoVV: true, BlockAds: true, RuDirect: true, Apps: []string{"a.exe", " "}, AppsMode: "only"})
	bs, _ := json.Marshal(obj)
	s := string(bs)
	rules := obj["routing"].(map[string]any)["rules"].([]any)
	idx := func(pred func(m map[string]any) bool) int {
		for i, r := range rules {
			if pred(r.(map[string]any)) {
				return i
			}
		}
		return -1
	}
	proc := idx(func(m map[string]any) bool { return m["process"] != nil })
	all := idx(func(m map[string]any) bool { return m["network"] == "tcp,udp" && m["outboundTag"] == "direct" })
	ads := idx(func(m map[string]any) bool { return m["outboundTag"] == "xk-block" || m["outboundTag"] == "block" })
	if proc < 0 || all != proc+1 {
		t.Fatalf("catch-all direct must follow the process rule: proc=%d all=%d", proc, all)
	}
	if rules[proc].(map[string]any)["balancerTag"] != "bal" {
		t.Fatal("apps must go to the subscription balancer")
	}
	if ads < 0 || ads > proc {
		t.Fatalf("ad block must stay above apps rule: %d %d", ads, proc)
	}
	if strings.Contains(s, "geoip:whitelist") {
		t.Fatal("ru-direct rules are unreachable in only mode and must be dropped")
	}
	if !strings.Contains(s, `"process":["a.exe"]`) {
		t.Fatal("blank app name must be dropped")
	}
	// пустой список приложений в режиме only — обычная маршрутизация (VPN не превращается в «ничего»)
	_, s = buildFor(t, xkOpts{NoVV: true, AppsMode: "only"})
	if strings.Contains(s, `"network":"tcp,udp","outboundTag":"direct"`) {
		t.Fatal("empty apps in only mode must not add catch-all direct")
	}
}

func TestWinTunSettings(t *testing.T) {
	str := func(m map[string]any, k string) string { b, _ := json.Marshal(m[k]); return string(b) }

	v4 := winTunSettings(xkOpts{}, false)
	if str(v4, "autoSystemRoutingTable") != `["0.0.0.0/0"]` || str(v4, "autoSystemWfpBlockLeak") != `["dns","misconfigtun"]` || strings.Contains(str(v4, "gateway"), "fd66") {
		t.Fatalf("v4: %v", v4)
	}
	for _, pref := range []string{"v6", "auto"} {
		m := winTunSettings(xkOpts{IpPref: pref}, false)
		if str(m, "autoSystemRoutingTable") != `["0.0.0.0/0","::/0"]` || !strings.Contains(str(m, "gateway"), "fd66:f83a:c650::1/126") || strings.Contains(str(m, "autoSystemWfpBlockLeak"), "misconfigtun") {
			t.Fatalf("%s: %v", pref, m)
		}
	}
	// IPv6 выключен в системе — откат на поведение v4
	m := winTunSettings(xkOpts{IpPref: "v6"}, true)
	if str(m, "autoSystemRoutingTable") != `["0.0.0.0/0"]` || !strings.Contains(str(m, "autoSystemWfpBlockLeak"), "misconfigtun") {
		t.Fatalf("v6 with IPv6 disabled must fall back to v4: %v", m)
	}
	ks := winTunSettings(xkOpts{KillSwitch: true}, false)
	if str(ks, "autoSystemWfpBlockLeak") != `["dns","misconfigtun"]` { // блок вне туннеля — у стража, не у Xray
		t.Fatalf("killSwitch: %v", ks)
	}
}

// Конфиг Windows TUN целиком проходит разбор Xray (поля autoSystem*, gateway и т.д. существуют на закреплённом коммите).
func TestWinTunConfigLoads(t *testing.T) {
	for _, o := range []xkOpts{{NoVV: true}, {NoVV: true, IpPref: "auto", KillSwitch: true, Fragment: true}} {
		obj, _, _ := pickConfig([]byte(sample))
		addRouting(obj, o)
		sanitizeGeo(obj, "/root/ios/assets-trim")
		b, err := buildWinTunConfig(obj, o)
		if err != nil {
			t.Fatal(err)
		}
		if _, err := core.LoadConfig("json", bytes.NewReader(b)); err != nil {
			t.Fatalf("%+v: %v\n%s", o, err, b)
		}
	}
}

func TestAllVpnIgnoresAppsButKeepsNetOptions(t *testing.T) {
	_, s := buildFor(t, xkOpts{AllVpn: true, Apps: []string{"a.exe"}, AppsMode: "only", IpPref: "v6", Fragment: true})
	if strings.Contains(s, "a.exe") {
		t.Fatal("apps are ignored in all-VPN mode")
	}
	if !strings.Contains(s, `"type":"fragment"`) || !strings.Contains(s, "\"domainStrategy\":\"UseIPv6v4\"") {
		t.Fatal("net options must apply in all-VPN mode too")
	}
}

func TestParseOptsNetFields(t *testing.T) {
	o := parseOpts(`{"ipPref":"auto","fragment":true,"appsMode":"only","killSwitch":true}`)
	if o.IpPref != "auto" || !o.Fragment || o.AppsMode != "only" || !o.KillSwitch || !o.RuDirect {
		t.Fatalf("%+v", o)
	}
}

func TestParseOptsTrafficAndAccessLog(t *testing.T) {
	if parseOpts(`{}`).Traffic || !parseOpts(`{"traffic":true}`).Traffic {
		t.Fatal("traffic flag parsing")
	}
	out := withAccessLog([]byte(`{"log":{"loglevel":"warning"}}`))
	s := string(out)
	if !strings.Contains(s, `"access":""`) || !strings.Contains(s, `"loglevel":"info"`) {
		t.Fatal(s)
	}
}
