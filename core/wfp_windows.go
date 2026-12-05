package main

// Тонкая обёртка над Windows Filtering Platform (fwpuclnt.dll) для режима guard (guard_windows.go).
// Раскладки структур — по fwpmtypes.h / fwptypes.h (как их использует и Xray в proxy/tun/tun_windows_wfp.go).

import (
	"fmt"
	"unsafe"

	"golang.org/x/sys/windows"
)

var (
	modFwp               = windows.NewLazySystemDLL("fwpuclnt.dll")
	procEngineOpen       = modFwp.NewProc("FwpmEngineOpen0")
	procEngineClose      = modFwp.NewProc("FwpmEngineClose0")
	procTxnBegin         = modFwp.NewProc("FwpmTransactionBegin0")
	procTxnCommit        = modFwp.NewProc("FwpmTransactionCommit0")
	procTxnAbort         = modFwp.NewProc("FwpmTransactionAbort0")
	procSubLayerAdd      = modFwp.NewProc("FwpmSubLayerAdd0")
	procFilterAdd        = modFwp.NewProc("FwpmFilterAdd0")
	procFilterDeleteByID = modFwp.NewProc("FwpmFilterDeleteById0")
	procGetAppIDFromFile = modFwp.NewProc("FwpmGetAppIdFromFileName0")
)

const (
	rpcCAuthnWinNT     = 10 // RPC_C_AUTHN_WINNT
	sessionFlagDynamic = 1  // FWPM_SESSION_FLAG_DYNAMIC: фильтры исчезают при закрытии сессии/смерти процесса
	fwpUint8           = 1
	fwpUint16          = 2
	fwpUint32          = 3
	fwpUint64          = 4
	fwpByteBlobType    = 12
	fwpV4AddrMask      = 0x100
	fwpV6AddrMask      = 0x101
	matchEqual         = 0
	matchFlagsAllSet   = 6
	condFlagIsLoopback = 1
	condFlagIsReauth   = 4 // FWP_CONDITION_FLAG_IS_REAUTHORIZE: повторная проверка уже открытого соединения
	actionBlock        = 0x1001
	actionPermit       = 0x1002
)

func guid(d1 uint32, d2, d3 uint16, d4 ...byte) windows.GUID {
	g := windows.GUID{Data1: d1, Data2: d2, Data3: d3}
	copy(g.Data4[:], d4)
	return g
}

var (
	layerConnectV4 = guid(0xc38d57d1, 0x05a7, 0x4c33, 0x90, 0x4f, 0x7f, 0xbc, 0xee, 0xe6, 0x0e, 0x82)
	layerConnectV6 = guid(0x4a72393b, 0x319f, 0x44bc, 0x84, 0xc3, 0xba, 0x54, 0xdc, 0xb3, 0xb6, 0xb4)
	layerRecvV4    = guid(0xe1cd9fe7, 0xf4b5, 0x4273, 0x96, 0xc0, 0x59, 0x2e, 0x48, 0x7b, 0x86, 0x50)
	layerRecvV6    = guid(0xa3b42c97, 0x9f04, 0x4672, 0xb8, 0x7e, 0xce, 0xe9, 0xc4, 0x83, 0x25, 0x7f)

	condFlags      = guid(0x632ce23b, 0x5167, 0x435c, 0x86, 0xd7, 0xe9, 0x03, 0x68, 0x4a, 0xa8, 0x0c)
	condArrivalIf  = guid(0x618a9b6d, 0x386b, 0x4136, 0xad, 0x6e, 0xb5, 0x15, 0x87, 0xcf, 0xb1, 0xcd)
	condLocalIf    = guid(0x4cd62a49, 0x59c3, 0x4969, 0xb7, 0xf3, 0xbd, 0xa5, 0xd3, 0x28, 0x90, 0xa4)
	condLocalPort  = guid(0x0c1ba1af, 0x5765, 0x453f, 0xaf, 0x22, 0xa8, 0xf7, 0x91, 0xac, 0x77, 0x5b) // для ICMP — тип
	condNexthopIf  = guid(0x93ae8f5b, 0x7f6f, 0x4719, 0x98, 0xc8, 0x14, 0xe9, 0x74, 0x29, 0xef, 0x04)
	condProtocol   = guid(0x3971ef2b, 0x623e, 0x4f9a, 0x8c, 0xb1, 0x6e, 0x79, 0xb8, 0x06, 0xb9, 0xa7)
	condRemoteAddr = guid(0xb235ae9a, 0x1d64, 0x49b8, 0xa4, 0x4c, 0x5f, 0xf3, 0xd9, 0x09, 0x50, 0x45)
	condRemotePort = guid(0xc35a604d, 0xd22b, 0x4e1a, 0x91, 0xb4, 0x68, 0xf6, 0x74, 0xee, 0x67, 0x4b) // для ICMP — код
	condAppID      = guid(0xd78e1e87, 0x8644, 0x4ea5, 0x94, 0x37, 0xd8, 0x09, 0xec, 0xef, 0xc9, 0x71)
)

type displayData struct{ name, description *uint16 }

type session struct {
	key        windows.GUID
	display    displayData
	flags      uint32
	txnTimeout uint32
	processID  uint32
	sid        *windows.SID
	username   *uint16
	kernelMode int32
}

type sublayer struct {
	key          windows.GUID
	display      displayData
	flags        uint32
	providerKey  *windows.GUID
	providerSize uint32
	providerData *byte
	weight       uint16
}

type blob struct {
	size uint32
	data *byte
}

// value — FWP_VALUE0 / FWP_CONDITION_VALUE0: тип и объединение (скаляр ≤32 бит или указатель).
type value struct {
	typ uint32
	v   uintptr
}

type condition struct {
	field windows.GUID
	match uint32
	val   value
}

type filter struct {
	key         windows.GUID
	display     displayData
	flags       uint32
	providerKey *windows.GUID
	provider    blob
	layer       windows.GUID
	sublayer    windows.GUID
	weight      value
	nConds      uint32
	conds       *condition
	actionType  uint32
	actionKey   windows.GUID
	_           uint32 // выравнивание объединения rawContext/providerContextKey до 8 байт
	contextKey  windows.GUID
	reserved    *windows.GUID
	_           [8 - unsafe.Sizeof(uintptr(0))]byte
	id          uint64
	effective   value
}

type v4AddrMask struct{ addr, mask uint32 }

type v6AddrMask struct {
	addr   [16]byte
	prefix uint8
}

func u16(s string) *uint16 { p, _ := windows.UTF16PtrFromString(s); return p }

func fwpErr(op string, r uintptr) error {
	if r == 0 {
		return nil
	}
	return fmt.Errorf("%s: %w", op, windows.Errno(r))
}

func wfpOpen(name string) (windows.Handle, error) {
	if err := modFwp.Load(); err != nil {
		return 0, err
	}
	s := session{display: displayData{name: u16(name)}, flags: sessionFlagDynamic}
	var h windows.Handle
	r, _, _ := procEngineOpen.Call(0, rpcCAuthnWinNT, 0, uintptr(unsafe.Pointer(&s)), uintptr(unsafe.Pointer(&h)))
	if err := fwpErr("FwpmEngineOpen0", r); err != nil {
		return 0, err
	}
	return h, nil
}

func wfpClose(h windows.Handle) { procEngineClose.Call(uintptr(h)) }

// wfpTxn выполняет fn в транзакции: фильтры вступают в силу все сразу (или не вступает ни один).
func wfpTxn(h windows.Handle, fn func() error) error {
	if err := fwpErr("FwpmTransactionBegin0", callR(procTxnBegin.Call(uintptr(h), 0))); err != nil {
		return err
	}
	if err := fn(); err != nil {
		procTxnAbort.Call(uintptr(h))
		return err
	}
	return fwpErr("FwpmTransactionCommit0", callR(procTxnCommit.Call(uintptr(h))))
}

func callR(r1, _ uintptr, _ error) uintptr { return r1 }

func wfpAddSublayer(h windows.Handle, name string, weight uint16) (windows.GUID, error) {
	key, err := windows.GenerateGUID()
	if err != nil {
		return key, err
	}
	sl := sublayer{key: key, display: displayData{name: u16(name)}, weight: weight}
	return key, fwpErr("FwpmSubLayerAdd0", callR(procSubLayerAdd.Call(uintptr(h), uintptr(unsafe.Pointer(&sl)), 0)))
}

// wfpAddFilter добавляет фильтр и возвращает его id (для удаления). conds должны жить до возврата (указатели не копируются Go).
func wfpAddFilter(h windows.Handle, sub, layer *windows.GUID, name string, action uint32, weight uint8, conds []condition) (uint64, error) {
	f := filter{
		display: displayData{name: u16(name)}, layer: *layer, sublayer: *sub,
		weight: value{typ: fwpUint8, v: uintptr(weight)}, nConds: uint32(len(conds)), actionType: action,
	}
	if len(conds) > 0 {
		f.conds = &conds[0]
	}
	var id uint64
	r, _, _ := procFilterAdd.Call(uintptr(h), uintptr(unsafe.Pointer(&f)), 0, uintptr(unsafe.Pointer(&id)))
	return id, fwpErr("FwpmFilterAdd0 ("+name+")", r)
}

func wfpDeleteFilter(h windows.Handle, id uint64) {
	procFilterDeleteByID.Call(uintptr(h), uintptr(id))
}

// wfpAppID — идентификатор приложения для условия ALE_APP_ID. Память не освобождаем: нужна до конца процесса.
func wfpAppID(path string) (*blob, error) {
	var b *blob
	r, _, _ := procGetAppIDFromFile.Call(uintptr(unsafe.Pointer(u16(path))), uintptr(unsafe.Pointer(&b)))
	if err := fwpErr("FwpmGetAppIdFromFileName0 ("+path+")", r); err != nil {
		return nil, err
	}
	return b, nil
}
