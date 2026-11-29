package app.meows.desktop.vpn

import kotlin.test.Test
import kotlin.test.assertEquals

class InboundsTest {
    @Test fun validPorts() {
        assertEquals(PortCheck.Ok, Inbounds.check("10808", "10809"))
        assertEquals(PortCheck.Ok, Inbounds.check(" 1024 ", "65535"))
    }

    @Test fun badPorts() {
        assertEquals(PortCheck.Bad, Inbounds.check("", "10809"))
        assertEquals(PortCheck.Bad, Inbounds.check("1023", "10809"))
        assertEquals(PortCheck.Bad, Inbounds.check("10808", "65536"))
        assertEquals(PortCheck.Bad, Inbounds.check("abc", "10809"))
    }

    @Test fun portsMustDiffer() {
        assertEquals(PortCheck.Same, Inbounds.check("12000", "12000"))
    }
}
