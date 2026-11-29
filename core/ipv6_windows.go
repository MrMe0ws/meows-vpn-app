package main

import "golang.org/x/sys/windows/registry"

// ipv6Disabled — выключен ли IPv6 в системе (HKLM\SYSTEM\CurrentControlSet\Services\Tcpip6\Parameters\DisabledComponents).
// Тогда у адаптера Wintun нет IPv6, и Xray с маршрутом ::/0 не запускается (proxy/tun/README.md, «WINDOWS SUPPORT»).
// Бит 0x10 — IPv6 выключен на не-туннельных интерфейсах (Wintun — именно такой); 0xFF — выключен всё.
// Не удалось прочитать значение — считаем, что IPv6 включён (значение по умолчанию).
func ipv6Disabled() bool {
	k, err := registry.OpenKey(registry.LOCAL_MACHINE, `SYSTEM\CurrentControlSet\Services\Tcpip6\Parameters`, registry.QUERY_VALUE)
	if err != nil {
		return false
	}
	defer k.Close()
	v, _, err := k.GetIntegerValue("DisabledComponents")
	if err != nil {
		return false
	}
	return v&0x10 != 0 || v&0xFF == 0xFF
}
