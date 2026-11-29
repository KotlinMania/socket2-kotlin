// port-lint: tests sockaddr.rs
package io.github.kotlinmania.socket2

import io.github.kotlinmania.libc.unix.bsd.apple.AF_INET
import io.github.kotlinmania.libc.unix.bsd.apple.AF_INET6
import io.github.kotlinmania.libc.unix.bsd.apple.AF_UNIX
import io.github.kotlinmania.libc.unix.linuxlike.SockaddrStorage
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SockAddrTest {
    @Test
    fun testIpv4AddressProperties() {
        val std = SocketAddr.V4("1.2.3.4", 9876)
        assertEquals("1.2.3.4", std.address)
        assertEquals(9876, std.port)

        val storage =
            SockAddrStorage(
                SockaddrStorage(
                    ssFamily = AF_INET.toUShort(),
                    ssPad2 = ByteArray(118),
                ),
            )
        val addr = SockAddr.new(storage, 16u)
        assertTrue(addr.isIpv4())
        assertFalse(addr.isIpv6())
        assertFalse(addr.isUnix())
        assertEquals(AF_INET.toUShort(), addr.family())
        assertEquals(Domain.IPV4, addr.domain())
        assertEquals(16u, addr.len())
    }

    @Test
    fun testIpv6AddressProperties() {
        val std = SocketAddr.V6("1:2:3:4:5:6:7:8", 9876, flow = 11u, scope = 12u)
        assertEquals("1:2:3:4:5:6:7:8", std.address)
        assertEquals(9876, std.port)
        assertEquals(11u, std.flow)
        assertEquals(12u, std.scope)

        val storage =
            SockAddrStorage(
                SockaddrStorage(
                    ssFamily = AF_INET6.toUShort(),
                    ssPad2 = ByteArray(118),
                ),
            )
        val addr = SockAddr.new(storage, 28u)
        assertTrue(addr.isIpv6())
        assertFalse(addr.isIpv4())
        assertFalse(addr.isUnix())
        assertEquals(AF_INET6.toUShort(), addr.family())
        assertEquals(Domain.IPV6, addr.domain())
        assertEquals(28u, addr.len())
    }

    @Test
    fun testIpv6CompressedRoundTrip() {
        val loopback = SocketAddr.V6("::1", 443, flow = 3u, scope = 1u)
        val sock = SockAddr.from(loopback)
        assertEquals(loopback, sock.asSocketIpv6())

        val unspecified = SocketAddr.V6("::", 0)
        assertEquals(unspecified, SockAddr.from(unspecified).asSocketIpv6())
    }

    @Test
    fun testUnixAddressProperties() {
        val storage =
            SockAddrStorage(
                SockaddrStorage(
                    ssFamily = AF_UNIX.toUShort(),
                    ssPad2 = ByteArray(118),
                ),
            )
        val addr = SockAddr.new(storage, 110u)
        assertTrue(addr.isUnix())
        assertFalse(addr.isIpv4())
        assertFalse(addr.isIpv6())
        assertEquals(Domain.UNIX, addr.domain())
    }

    @Test
    fun testSockAddrStorageZeroed() {
        val zeroed = SockAddrStorage.zeroed()
        assertEquals(0u.toUShort(), zeroed.storage.ssFamily)
        assertEquals(128u, zeroed.sizeOf())
        assertEquals(0u.toUShort(), zeroed.viewAsLayout(PrimitiveLayouts.U16))
        assertTrue(zeroed.asStoragePtr().rawAddress != 0L)
        assertTrue(zeroed.asStorageMutPtr().rawAddress != 0L)
    }

    @Test
    fun testSocketAddressEquality() {
        val std1 = SocketAddr.V4("1.2.3.4", 9876)
        val std2 = SocketAddr.V4("1.2.3.4", 9876)
        val std3 = SocketAddr.V4("5.6.7.8", 8765)

        assertEquals(std1, std1)
        assertEquals(std1, std2)
        assertEquals(std2, std1)
        assertNotEquals(std1, std3)
        assertNotEquals(std3, std1)
        assertEquals(std1.hashCode(), std2.hashCode())

        val v6First = SocketAddr.V6("::1", 8080)
        val v6Second = SocketAddr.V6("::1", 8080)
        val v6Third = SocketAddr.V6("::2", 8080)

        assertEquals(v6First, v6Second)
        assertNotEquals(v6First, v6Third)
        assertEquals(v6First.hashCode(), v6Second.hashCode())
    }

    @Test
    fun testSocketAddressInvalidPorts() {
        assertFailsWith<IllegalArgumentException> {
            SocketAddr.V4("127.0.0.1", -1)
        }
        assertFailsWith<IllegalArgumentException> {
            SocketAddr.V4("127.0.0.1", 70000)
        }
        assertFailsWith<IllegalArgumentException> {
            SocketAddr.V6("::1", -1)
        }
        assertFailsWith<IllegalArgumentException> {
            SocketAddr.V6("::1", 65536)
        }
    }

    @Test
    fun testSockAddrToString() {
        val storage = SockAddrStorage.zeroed()
        val addr = SockAddr.new(storage, 128u)
        assertTrue(addr.toString().contains("SockAddr"))
    }

    @Test
    fun ipv4() {
        val std = SocketAddr.V4("1.2.3.4", 9876)
        val addr = SockAddr.from(std)
        assertTrue(addr.isIpv4())
        assertFalse(addr.isIpv6())
        assertFalse(addr.isUnix())
        assertEquals(AF_INET.toUShort(), addr.family())
        assertEquals(Domain.IPV4, addr.domain())
        assertEquals(std, addr.asSocketIpv4())
        assertEquals(null, addr.asSocketIpv6())
    }

    @Test
    fun ipv6() {
        val std = SocketAddr.V6("1:2:3:4:5:6:7:8", 9876, flow = 11u, scope = 12u)
        val addr = SockAddr.from(std)
        assertTrue(addr.isIpv6())
        assertFalse(addr.isIpv4())
        assertFalse(addr.isUnix())
        assertEquals(AF_INET6.toUShort(), addr.family())
        assertEquals(Domain.IPV6, addr.domain())
        assertEquals(null, addr.asSocketIpv4())
        assertEquals(std, addr.asSocketIpv6())
    }

    @Test
    fun ipv4Eq() {
        val std1 = SocketAddr.V4("1.2.3.4", 9876)
        val std2 = SocketAddr.V4("5.6.7.8", 8765)
        testEq(SockAddr.from(std1), SockAddr.from(std1), SockAddr.from(std2))
    }

    @Test
    fun ipv4Hash() {
        val std1 = SocketAddr.V4("1.2.3.4", 9876)
        val std2 = SocketAddr.V4("5.6.7.8", 8765)
        testHash(SockAddr.from(std1), SockAddr.from(std1), SockAddr.from(std2))
    }

    @Test
    fun ipv6Eq() {
        val std1 = SocketAddr.V6("1:2:3:4:5:6:7:8", 9876, flow = 11u, scope = 12u)
        val std2 = SocketAddr.V6("3:4:5:6:7:8:9:0", 7654, flow = 13u, scope = 14u)
        testEq(SockAddr.from(std1), SockAddr.from(std1), SockAddr.from(std2))
    }

    @Test
    fun ipv6Hash() {
        val std1 = SocketAddr.V6("1:2:3:4:5:6:7:8", 9876, flow = 11u, scope = 12u)
        val std2 = SocketAddr.V6("3:4:5:6:7:8:9:0", 7654, flow = 13u, scope = 14u)
        testHash(SockAddr.from(std1), SockAddr.from(std1), SockAddr.from(std2))
    }

    @Test
    fun ipv4Ipv6Eq() {
        val std1 = SocketAddr.V4("1.2.3.4", 9876)
        val std2 = SocketAddr.V6("1:2:3:4:5:6:7:8", 9876, flow = 11u, scope = 12u)
        testEq(SockAddr.from(std1), SockAddr.from(std1), SockAddr.from(std2))
        testEq(SockAddr.from(std2), SockAddr.from(std2), SockAddr.from(std1))
    }

    @Test
    fun ipv4Ipv6Hash() {
        val std1 = SocketAddr.V4("1.2.3.4", 9876)
        val std2 = SocketAddr.V6("1:2:3:4:5:6:7:8", 9876, flow = 11u, scope = 12u)
        testHash(SockAddr.from(std1), SockAddr.from(std1), SockAddr.from(std2))
        testHash(SockAddr.from(std2), SockAddr.from(std2), SockAddr.from(std1))
    }

    fun testEq(
        a0: SockAddr,
        a1: SockAddr,
        b: SockAddr,
    ) {
        assertEquals(a0, a0)
        assertEquals(a0, a1)
        assertEquals(a1, a0)
        assertNotEquals(a0, b)
        assertNotEquals(b, a0)
    }

    fun testHash(
        a0: SockAddr,
        a1: SockAddr,
        b: SockAddr,
    ) {
        assertEquals(calculateHash(a0), calculateHash(a0))
        assertEquals(calculateHash(a0), calculateHash(a1))
        assertNotEquals(calculateHash(a0), calculateHash(b))
    }

    fun calculateHash(x: SockAddr): Int = x.hashCode()

    @Test
    fun testViewAsAndAsPtr() {
        val storage = SockAddrStorage.zeroed()
        val viewed = storage.viewAs<SockaddrStorage>()
        assertEquals(storage.storage, viewed)

        val addr = SockAddr.from(SocketAddr.V4("127.0.0.1", 8080))
        val ptr = addr.asPtr()
        assertEquals(addr.asStorage(), ptr)
        assertTrue(addr.asRawPtr().rawAddress != 0L)
        assertTrue(addr.eq(addr))
        assertEquals(addr.hashCode(), addr.hash())
    }

    @Test
    fun testTryInit() {
        val result =
            SockAddr.tryInit { _, setLen ->
                setLen(16u)
                Result.success("initialized")
            }
        val (ret, addr) = result.getOrThrow()

        assertEquals("initialized", ret)
        assertEquals(16u, addr.len())

        val viaSam = SockAddr.initStorage { 28u }
        assertEquals(28u, viaSam.len())
    }
}
