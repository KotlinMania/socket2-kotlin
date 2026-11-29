// port-lint: tests sys/unix.rs
package io.github.kotlinmania.socket2

import kotlin.test.Test
import kotlin.test.assertEquals

class ShutdownTest {
    @Test
    fun testShutdownVariants() {
        val values = Shutdown.entries
        assertEquals(3, values.size)
        assertEquals(Shutdown.Read, Shutdown.valueOf("Read"))
        assertEquals(Shutdown.Write, Shutdown.valueOf("Write"))
        assertEquals(Shutdown.Both, Shutdown.valueOf("Both"))
    }

    @Test
    fun inAddrConvertion() {
        val raw = SocketAddr.V4("127.0.0.1", 80)
        val addr = SockAddr.from(raw)
        assertEquals(raw, addr.asSocketIpv4())

        val custom = SocketAddr.V4("127.34.4.12", 8080)
        val customAddr = SockAddr.from(custom)
        assertEquals(custom, customAddr.asSocketIpv4())
    }

    @Test
    fun in6AddrConvertion() {
        val localhost = SocketAddr.V6("::1", 80, flow = 0u, scope = 0u)
        val localhostAddr = SockAddr.from(localhost)
        assertEquals(localhost, localhostAddr.asSocketIpv6())

        val custom = SocketAddr.V6("2001:db8::1", 8443, flow = 7u, scope = 2u)
        val customAddr = SockAddr.from(custom)
        assertEquals(custom, customAddr.asSocketIpv6())
    }
}
