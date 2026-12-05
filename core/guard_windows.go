package main

// Режим `meows-core.exe guard` — страж kill switch (Windows).
// Открывает ДИНАМИЧЕСКУЮ сессию WFP и блокирует весь исходящий/входящий трафик (ALE connect + recv/accept, v4 и v6),
// кроме: самого meows-core.exe (ядро и `measure`), loopback, DHCP, обнаружения соседей IPv6, локальной сети
// и любого трафика через адаптер «MeowsTun» (разрешение следит за LUID адаптера, опрос раз в 300 мс).
// Фильтры динамические: умер процесс стража или закрылся stdin — фильтры исчезают, интернет возвращается
// (приложение упало → ПК не остаётся без сети). Печатает XKOK после фиксации фильтров, XKERR <текст> при ошибке.

import (
	"fmt"
	"io"
	"net"
	"net/netip"
	"os"
	"runtime"
	"time"
	"unsafe"

	"golang.org/x/sys/windows"
	"golang.zx2c4.com/wireguard/windows/tunnel/winipcfg"
)

const (
	guardTunName = "MeowsTun"
	wBlock       = 0 // «блок всего» — самый лёгкий; решает самый тяжёлый подходящий фильтр
	wPermit      = 2
)

var guardLAN = []netip.Prefix{
	netip.MustParsePrefix("10.0.0.0/8"), netip.MustParsePrefix("172.16.0.0/12"), netip.MustParsePrefix("192.168.0.0/16"),
	netip.MustParsePrefix("169.254.0.0/16"), netip.MustParsePrefix("224.0.0.0/4"), netip.MustParsePrefix("255.255.255.255/32"),
	netip.MustParsePrefix("fc00::/7"), netip.MustParsePrefix("fe80::/10"), netip.MustParsePrefix("ff00::/8"),
}

type guardLayer struct {
	key  *windows.GUID
	v6   bool
	recv bool
}

var guardLayers = []guardLayer{
	{&layerConnectV4, false, false}, {&layerRecvV4, false, true},
	{&layerConnectV6, true, false}, {&layerRecvV6, true, true},
}

func eq(field *windows.GUID, typ uint32, v uintptr) condition {
	return condition{field: *field, match: matchEqual, val: value{typ: typ, v: v}}
}

type guard struct {
	h     windows.Handle
	sub   windows.GUID
	appID *blob
	pin   runtime.Pinner
}

// lanConds — условия «удалённый адрес в локальной сети» нужного семейства (условия одного поля объединяются по ИЛИ).
func (g *guard) lanConds(v6 bool) []condition {
	var cs []condition
	for _, p := range guardLAN {
		if p.Addr().Is6() != v6 {
			continue
		}
		if v6 {
			a := &v6AddrMask{addr: p.Addr().As16(), prefix: uint8(p.Bits())}
			g.pin.Pin(a)
			cs = append(cs, eq(&condRemoteAddr, fwpV6AddrMask, uintptr(unsafe.Pointer(a))))
		} else {
			b := p.Addr().As4()
			a := &v4AddrMask{addr: uint32(b[0])<<24 | uint32(b[1])<<16 | uint32(b[2])<<8 | uint32(b[3]), mask: ^uint32(0) << (32 - p.Bits())}
			g.pin.Pin(a)
			cs = append(cs, eq(&condRemoteAddr, fwpV4AddrMask, uintptr(unsafe.Pointer(a))))
		}
	}
	return cs
}

// addBase — постоянная часть: блок всего + разрешения. Выполняется в транзакции.
func (g *guard) addBase() error {
	self := []condition{eq(&condAppID, fwpByteBlobType, uintptr(unsafe.Pointer(g.appID)))}
	loop := []condition{{field: condFlags, match: matchFlagsAllSet, val: value{typ: fwpUint32, v: condFlagIsLoopback}}}
	dhcp := []condition{eq(&condProtocol, fwpUint8, windows.IPPROTO_UDP), eq(&condLocalPort, fwpUint16, 68), eq(&condRemotePort, fwpUint16, 67)}
	nd := []condition{eq(&condProtocol, fwpUint8, windows.IPPROTO_ICMPV6)} // тип ICMP лежит в «локальном порту», код — в «удалённом»
	for _, t := range []uintptr{130, 131, 132, 133, 134, 135, 136, 137, 143} {
		nd = append(nd, eq(&condLocalPort, fwpUint16, t))
	}
	nd = append(nd, eq(&condRemotePort, fwpUint16, 0))

	for _, l := range guardLayers {
		if _, err := wfpAddFilter(g.h, &g.sub, l.key, "Meows guard: block all", actionBlock, wBlock, nil); err != nil {
			return err
		}
		permits := []struct {
			name  string
			conds []condition
		}{{"self", self}, {"loopback", loop}, {"LAN", g.lanConds(l.v6)}}
		if l.v6 {
			permits = append(permits, struct {
				name  string
				conds []condition
			}{"IPv6 discovery", nd})
		} else {
			permits = append(permits, struct {
				name  string
				conds []condition
			}{"DHCP", dhcp})
		}
		for _, p := range permits {
			if _, err := wfpAddFilter(g.h, &g.sub, l.key, "Meows guard: permit "+p.name, actionPermit, wPermit, p.conds); err != nil {
				return err
			}
		}
	}
	return nil
}

// addTun разрешает всё через интерфейс с данным LUID (локальный интерфейс и следующий/входной — оба TUN, как в Xray).
// Второе разрешение — для повторной проверки (reauthorization) открытых соединений: Windows перепроверяет их,
// когда меняются фильтры WFP (брандмауэр перестраивает свои при каждой смене сети — Teredo, Wi-Fi…), и если
// проверку запускает входящий пакет, следующий интерфейс неизвестен — первое разрешение не совпадает, «блок всего»
// молча убивает соединение (без RST; см. docs/features/net-options.md). Для перепроверки хватает локального интерфейса.
func (g *guard) addTun(luid uint64) ([]uint64, error) {
	l := new(uint64)
	*l = luid
	g.pin.Pin(l)
	onTun := func(f *windows.GUID) condition { return eq(f, fwpUint64, uintptr(unsafe.Pointer(l))) }
	reauth := condition{field: condFlags, match: matchFlagsAllSet, val: value{typ: fwpUint32, v: condFlagIsReauth}}
	var ids []uint64
	err := wfpTxn(g.h, func() error {
		for _, ly := range guardLayers {
			via := &condNexthopIf
			if ly.recv {
				via = &condArrivalIf
			}
			for name, conds := range map[string][]condition{
				"Meows guard: permit TUN":         {onTun(&condLocalIf), onTun(via)},
				"Meows guard: permit TUN reauth": {onTun(&condLocalIf), reauth},
			} {
				id, err := wfpAddFilter(g.h, &g.sub, ly.key, name, actionPermit, wPermit, conds)
				if err != nil {
					return err
				}
				ids = append(ids, id)
			}
		}
		return nil
	})
	return ids, err
}

// tunLUID — LUID адаптера MeowsTun или 0, если его нет.
func tunLUID() uint64 {
	ifc, err := net.InterfaceByName(guardTunName)
	if err != nil {
		return 0
	}
	luid, err := winipcfg.LUIDFromIndex(uint32(ifc.Index))
	if err != nil {
		return 0
	}
	return uint64(luid)
}

func runGuard() {
	exe, err := os.Executable()
	if err != nil {
		fail("guard: " + err.Error())
	}
	g := &guard{}
	defer g.pin.Unpin()
	if g.appID, err = wfpAppID(exe); err != nil {
		fail("guard: " + err.Error())
	}
	if g.h, err = wfpOpen("Meows guard"); err != nil {
		fail("guard: " + err.Error())
	}
	defer wfpClose(g.h)
	err = wfpTxn(g.h, func() error {
		var e error
		if g.sub, e = wfpAddSublayer(g.h, "Meows guard", 0xffff); e != nil {
			return e
		}
		return g.addBase()
	})
	if err != nil {
		fail(fmt.Sprintf("guard: %v (нужны права администратора)", err))
	}
	fmt.Println("XKOK")

	stop := make(chan struct{})
	done := make(chan struct{})
	go func() { // слежение за адаптером MeowsTun
		defer close(done)
		var cur uint64
		var ids []uint64
		t := time.NewTicker(300 * time.Millisecond)
		defer t.Stop()
		for {
			if now := tunLUID(); now != cur {
				var fresh []uint64
				if now != 0 {
					var e error
					if fresh, e = g.addTun(now); e != nil {
						fmt.Fprintln(os.Stderr, "guard: TUN:", e)
						fresh, now = nil, 0
					}
				}
				for _, id := range ids { // сначала добавили новые, потом убрали старые — без провала
					wfpDeleteFilter(g.h, id)
				}
				cur, ids = now, fresh
			}
			select {
			case <-stop:
				return
			case <-t.C:
			}
		}
	}()
	_, _ = io.Copy(io.Discard, os.Stdin) // родитель закрыл stdin (или умер) — снимаем защиту
	close(stop)
	<-done
}
