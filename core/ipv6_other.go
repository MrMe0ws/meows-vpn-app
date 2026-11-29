//go:build !windows

package main

// ipv6Disabled: проверка нужна только Windows TUN (buildWinTunConfig); на остальных платформах — заглушка.
func ipv6Disabled() bool { return false }
