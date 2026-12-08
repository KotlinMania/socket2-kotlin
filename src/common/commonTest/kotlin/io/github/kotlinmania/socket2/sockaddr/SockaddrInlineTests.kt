// port-lint: tests sockaddr.rs
package io.github.kotlinmania.socket2.sockaddr

import io.github.kotlinmania.rustlang.core.hash.Hasher
import io.github.kotlinmania.rustlang.core.mem.UnresolvedTypeLayout
import io.github.kotlinmania.rustlang.core.mem.sizeOf
import io.github.kotlinmania.rustlang.core.net.ipaddr.Ipv4Addr
import io.github.kotlinmania.rustlang.core.net.ipaddr.Ipv6Addr
import io.github.kotlinmania.rustlang.core.net.socketaddr.SocketAddr
import io.github.kotlinmania.rustlang.core.net.socketaddr.SocketAddrV4
import io.github.kotlinmania.rustlang.core.net.socketaddr.SocketAddrV6
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len
import io.github.kotlinmania.rustlang.std.collections.hashmap.DefaultHasher
import io.github.kotlinmania.socket2.Domain
import io.github.kotlinmania.socket2.sys.SockaddrIn
import io.github.kotlinmania.socket2.sys.SockaddrIn6
import io.github.kotlinmania.socket2.sys.windows.AF_INET
import io.github.kotlinmania.socket2.sys.windows.AF_INET6

// allow a0 == a0 check
internal fun testEq(a0: SockAddr, a1: SockAddr, b: SockAddr) {
    check(a0 == a0)
    check(a0 == a1)
    check(a1 == a0)
    check(a0 != b)
    check(b != a0)
}

internal fun testHash(a0: SockAddr, a1: SockAddr, b: SockAddr) {
    check(calculateHash(a0) == calculateHash(a0))
    check(calculateHash(a0) == calculateHash(a1))
    // technically unequal values can have the same hash, in this case x != z and both have different hashes
    check(calculateHash(a0) != calculateHash(b))
}

internal fun calculateHash(x: SockAddr): ULong {
    val hasher = object : Hasher { private var state: ULong = 0xcbf29ce484222325uL; override fun finish(): ULong = state; override fun write(bytes: List<UByte>) { for (b in bytes) { state = (state xor b.toULong()) * 0x100000001b3uL } } }
    x.hash(hasher)
    return hasher.finish()
}

public class SockaddrInlineTests {
    @kotlin.test.Test
    public fun ipv4() {
        val std = SocketAddrV4.new(Ipv4Addr.new(1u.toUByte(), 2u.toUByte(), 3u.toUByte(), 4u.toUByte()), 9876u.toUShort())
        val addr = SockAddr.from(std)
        check(addr.isIpv4())
        check(!addr.isIpv6())
        check(!addr.isUnix())
        check(addr.family() == AF_INET.toUShort())
        check(addr.domain() == Domain.IPV4)
        check(addr.len() == sizeOf<SockaddrIn>(typeLayoutT = UnresolvedTypeLayout<SockaddrIn>()).toUInt())
        check(addr.asSocket() == SocketAddr.v4(std))
        check(addr.asSocketIpv4() == std)
        check(addr.asSocketIpv6() == null)
        val addr1 = SockAddr.from(SocketAddr.from(std))
        check(addr1.family() == AF_INET.toUShort())
        check(addr1.len() == sizeOf<SockaddrIn>(typeLayoutT = UnresolvedTypeLayout<SockaddrIn>()).toUInt())
        check(addr1.asSocket() == SocketAddr.v4(std))
        check(addr1.asSocketIpv4() == std)
        check(addr1.asSocketIpv6() == null)
        run {
            check(addr1.asPathname() == null)
            check(addr1.asAbstractNamespace() == null)
        }
    }

    @kotlin.test.Test
    public fun ipv6() {
        val std = SocketAddrV6.new(Ipv6Addr.new(1u.toUShort(), 2u.toUShort(), 3u.toUShort(), 4u.toUShort(), 5u.toUShort(), 6u.toUShort(), 7u.toUShort(), 8u.toUShort()), 9876u.toUShort(), 11u, 12u)
        val addr = SockAddr.from(std)
        check(addr.isIpv6())
        check(!addr.isIpv4())
        check(!addr.isUnix())
        check(addr.family() == AF_INET6.toUShort())
        check(addr.domain() == Domain.IPV6)
        check(addr.len() == sizeOf<SockaddrIn6>(typeLayoutT = UnresolvedTypeLayout<SockaddrIn6>()).toUInt())
        check(addr.asSocket() == SocketAddr.v6(std))
        check(addr.asSocketIpv4() == null)
        check(addr.asSocketIpv6() == std)
        val addr1 = SockAddr.from(SocketAddr.from(std))
        check(addr1.family() == AF_INET6.toUShort())
        check(addr1.len() == sizeOf<SockaddrIn6>(typeLayoutT = UnresolvedTypeLayout<SockaddrIn6>()).toUInt())
        check(addr1.asSocket() == SocketAddr.v6(std))
        check(addr1.asSocketIpv4() == null)
        check(addr1.asSocketIpv6() == std)
        run {
            check(addr1.asPathname() == null)
            check(addr1.asAbstractNamespace() == null)
        }
    }

    @kotlin.test.Test
    public fun ipv4Eq() {
        val std1 = SocketAddrV4.new(Ipv4Addr.new(1u.toUByte(), 2u.toUByte(), 3u.toUByte(), 4u.toUByte()), 9876u.toUShort())
        val std2 = SocketAddrV4.new(Ipv4Addr.new(5u.toUByte(), 6u.toUByte(), 7u.toUByte(), 8u.toUByte()), 8765u.toUShort())
        testEq(SockAddr.from(std1), SockAddr.from(std1), SockAddr.from(std2))
    }

    @kotlin.test.Test
    public fun ipv4Hash() {
        val std1 = SocketAddrV4.new(Ipv4Addr.new(1u.toUByte(), 2u.toUByte(), 3u.toUByte(), 4u.toUByte()), 9876u.toUShort())
        val std2 = SocketAddrV4.new(Ipv4Addr.new(5u.toUByte(), 6u.toUByte(), 7u.toUByte(), 8u.toUByte()), 8765u.toUShort())
        testHash(SockAddr.from(std1), SockAddr.from(std1), SockAddr.from(std2))
    }

    @kotlin.test.Test
    public fun ipv6Eq() {
        val std1 = SocketAddrV6.new(Ipv6Addr.new(1u.toUShort(), 2u.toUShort(), 3u.toUShort(), 4u.toUShort(), 5u.toUShort(), 6u.toUShort(), 7u.toUShort(), 8u.toUShort()), 9876u.toUShort(), 11u, 12u)
        val std2 = SocketAddrV6.new(Ipv6Addr.new(3u.toUShort(), 4u.toUShort(), 5u.toUShort(), 6u.toUShort(), 7u.toUShort(), 8u.toUShort(), 9u.toUShort(), 0u.toUShort()), 7654u.toUShort(), 13u, 14u)
        testEq(SockAddr.from(std1), SockAddr.from(std1), SockAddr.from(std2))
    }

    @kotlin.test.Test
    public fun ipv6Hash() {
        val std1 = SocketAddrV6.new(Ipv6Addr.new(1u.toUShort(), 2u.toUShort(), 3u.toUShort(), 4u.toUShort(), 5u.toUShort(), 6u.toUShort(), 7u.toUShort(), 8u.toUShort()), 9876u.toUShort(), 11u, 12u)
        val std2 = SocketAddrV6.new(Ipv6Addr.new(3u.toUShort(), 4u.toUShort(), 5u.toUShort(), 6u.toUShort(), 7u.toUShort(), 8u.toUShort(), 9u.toUShort(), 0u.toUShort()), 7654u.toUShort(), 13u, 14u)
        testHash(SockAddr.from(std1), SockAddr.from(std1), SockAddr.from(std2))
    }

    @kotlin.test.Test
    public fun ipv4Ipv6Eq() {
        val std1 = SocketAddrV4.new(Ipv4Addr.new(1u.toUByte(), 2u.toUByte(), 3u.toUByte(), 4u.toUByte()), 9876u.toUShort())
        val std2 = SocketAddrV6.new(Ipv6Addr.new(1u.toUShort(), 2u.toUShort(), 3u.toUShort(), 4u.toUShort(), 5u.toUShort(), 6u.toUShort(), 7u.toUShort(), 8u.toUShort()), 9876u.toUShort(), 11u, 12u)
        testEq(SockAddr.from(std1), SockAddr.from(std1), SockAddr.from(std2))
        testEq(SockAddr.from(std2), SockAddr.from(std2), SockAddr.from(std1))
    }

    @kotlin.test.Test
    public fun ipv4Ipv6Hash() {
        val std1 = SocketAddrV4.new(Ipv4Addr.new(1u.toUByte(), 2u.toUByte(), 3u.toUByte(), 4u.toUByte()), 9876u.toUShort())
        val std2 = SocketAddrV6.new(Ipv6Addr.new(1u.toUShort(), 2u.toUShort(), 3u.toUShort(), 4u.toUShort(), 5u.toUShort(), 6u.toUShort(), 7u.toUShort(), 8u.toUShort()), 9876u.toUShort(), 11u, 12u)
        testHash(SockAddr.from(std1), SockAddr.from(std1), SockAddr.from(std2))
        testHash(SockAddr.from(std2), SockAddr.from(std2), SockAddr.from(std1))
    }
}
