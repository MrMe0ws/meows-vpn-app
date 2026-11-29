//go:build !windows

package main

// guard и tunclean есть только на Windows (WFP, Wintun).
func runGuard()    { fail("guard: только Windows") }
func runTunClean() { fail("tunclean: только Windows") }
