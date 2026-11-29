package main

// Режим `meows-core.exe tunclean` — убрать «зависший» адаптер Wintun «MeowsTun».
// Бывает после `Timed out waiting for device query`: адаптер создан наполовину, и следующий запуск падает с
// `Cannot create a file when that file already exists`. WintunCloseAdapter такой адаптер не удаляет (удаляет только
// созданный в этом же процессе), поэтому снимаем устройство через SetupAPI (DIF_REMOVE) — wintun.dll не нужен вовсе.
// Находим устройства класса Net с аппаратным ID «wintun», у которых NetCfgInstanceId совпадает с GUID,
// выбираемым Xray по имени (md5 от имени), или имя соединения равно «MeowsTun». Нечего чистить — выход 0.

import (
	"crypto/md5"
	"fmt"
	"strings"
	"unsafe"

	"golang.org/x/sys/windows"
	"golang.org/x/sys/windows/registry"
)

var netClassGUID = windows.GUID{Data1: 0x4d36e972, Data2: 0xe325, Data3: 0x11ce, Data4: [8]byte{0xbf, 0xc1, 0x08, 0x00, 0x2b, 0xe1, 0x03, 0x18}}

// tunGUID — GUID, с которым Xray создаёт адаптер с этим именем (proxy/tun/tun_windows.go: md5 имени).
func tunGUID(name string) string {
	id := md5.Sum([]byte(name))
	return (*windows.GUID)(unsafe.Pointer(&id[0])).String()
}

func regString(root registry.Key, path, name string) string {
	k, err := registry.OpenKey(root, path, registry.QUERY_VALUE)
	if err != nil {
		return ""
	}
	defer k.Close()
	s, _, _ := k.GetStringValue(name)
	return s
}

func isWintun(set windows.DevInfo, d *windows.DevInfoData) bool {
	v, err := windows.SetupDiGetDeviceRegistryProperty(set, d, windows.SPDRP_HARDWAREID)
	if err != nil {
		return false
	}
	ids, _ := v.([]string)
	for _, id := range ids {
		if strings.Contains(strings.ToLower(id), "wintun") {
			return true
		}
	}
	return false
}

// isOurs — устройство Wintun с нашим именем/GUID.
func isOurs(set windows.DevInfo, d *windows.DevInfoData) bool {
	if !isWintun(set, d) {
		return false
	}
	drv, _ := windows.SetupDiGetDeviceRegistryProperty(set, d, windows.SPDRP_DRIVER)
	drvKey, _ := drv.(string)
	if drvKey == "" {
		return false
	}
	inst := regString(registry.LOCAL_MACHINE, `SYSTEM\CurrentControlSet\Control\Class\`+drvKey, "NetCfgInstanceId")
	if strings.EqualFold(inst, tunGUID(guardTunName)) {
		return true
	}
	conn := regString(registry.LOCAL_MACHINE, `SYSTEM\CurrentControlSet\Control\Network\`+netClassGUID.String()+`\`+inst+`\Connection`, "Name")
	return inst != "" && conn == guardTunName
}

func runTunClean() {
	set, err := windows.SetupDiGetClassDevsEx(&netClassGUID, "", 0, 0, 0, "")
	if err != nil {
		fail("tunclean: " + err.Error())
	}
	defer set.Close()
	removed, failed := 0, 0
	for i := 0; ; i++ {
		d, err := windows.SetupDiEnumDeviceInfo(set, i)
		if err != nil {
			break // ERROR_NO_MORE_ITEMS
		}
		if !isOurs(set, d) {
			continue
		}
		p := &windows.RemoveDeviceParams{ClassInstallHeader: *windows.MakeClassInstallHeader(windows.DIF_REMOVE), Scope: windows.DI_REMOVEDEVICE_GLOBAL}
		err = set.SetClassInstallParams(d, &p.ClassInstallHeader, uint32(unsafe.Sizeof(*p)))
		if err == nil {
			err = set.CallClassInstaller(windows.DIF_REMOVE, d)
		}
		if err != nil {
			failed++
			fmt.Println("tunclean: не удалось удалить адаптер:", err, "(нужны права администратора)")
			continue
		}
		removed++
	}
	if failed > 0 {
		fail(fmt.Sprintf("tunclean: не удалено адаптеров: %d", failed))
	}
	if removed == 0 {
		fmt.Println("tunclean: чистить нечего")
	} else {
		fmt.Printf("tunclean: удалено адаптеров: %d\n", removed)
	}
}
