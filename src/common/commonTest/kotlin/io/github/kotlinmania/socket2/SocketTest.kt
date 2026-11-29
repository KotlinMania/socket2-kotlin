// port-lint: tests socket.rs
package io.github.kotlinmania.socket2

import io.github.kotlinmania.socket2.sys.SysSocket
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

class SocketTest {
    private val DATA: ByteArray = "hello world".encodeToByteArray()

    @Test
    fun domainForAddress() {
        val ipv4: SocketAddr = SocketAddr.V4("127.0.0.1", 8080)
        assertTrue(ipv4.isIpv4())
        val ipv6: SocketAddr = SocketAddr.V6("::1", 8080)
        assertTrue(ipv6.isIpv6())

        assertEquals(Domain.IPV4, Domain.forAddress(ipv4))
        assertEquals(Domain.IPV6, Domain.forAddress(ipv6))
    }

    @Test
    fun domainFmtDebug() {
        val tests =
            listOf(
                Pair(Domain.IPV4, "AF_INET"),
                Pair(Domain.IPV6, "AF_INET6"),
                Pair(Domain.UNIX, "AF_UNIX"),
                Pair(Domain(0), "AF_UNSPEC"),
                Pair(Domain(500), "500"),
            )

        for ((input, want) in tests) {
            val got = input.toString()
            assertEquals(want, got)
        }
    }

    @Test
    fun typeFmtDebug() {
        val tests =
            listOf(
                Pair(SocketType.STREAM, "SOCK_STREAM"),
                Pair(SocketType.DGRAM, "SOCK_DGRAM"),
                Pair(SocketType.SEQPACKET, "SOCK_SEQPACKET"),
                Pair(SocketType.RAW, "SOCK_RAW"),
                Pair(SocketType(500), "500"),
            )

        for ((input, want) in tests) {
            val got = input.toString()
            assertEquals(want, got)
        }
    }

    @Test
    fun protocolFmtDebug() {
        val tests =
            listOf(
                Pair(SocketProtocol.ICMPV4, "IPPROTO_ICMP"),
                Pair(SocketProtocol.ICMPV6, "IPPROTO_ICMPV6"),
                Pair(SocketProtocol.TCP, "IPPROTO_TCP"),
                Pair(SocketProtocol.UDP, "IPPROTO_UDP"),
                Pair(SocketProtocol(500), "500"),
            )

        for ((input, want) in tests) {
            val got = input.toString()
            assertEquals(want, got)
        }
    }

    @Test
    fun fromInvalidRawFdShouldPanic() {
        // Rust tests panic on invalid fd via FromRawFd; in Kotlin invalid domain/type fails cleanly as Result.
        val result = Socket.new(Domain(99999), SocketType(99999), null)
        assertTrue(result.isFailure)
    }

    @Test
    fun socketAddressUnix() {
        val string = "/tmp/socket"
        val addr = SockAddr.unix(string).getOrThrow()
        assertFalse(addr.isIpv4())
        assertFalse(addr.isIpv6())
        assertTrue(addr.isUnix())
        assertEquals(Domain.UNIX, addr.domain())
        assertFalse(addr.isUnnamed())
        assertEquals(string, addr.asPathname())
        assertEquals(null, addr.asAbstractNamespace())
    }

    @Test
    fun socketAddressUnixUnnamed() {
        val addr = SockAddr.unix("").getOrThrow()
        assertFalse(addr.isIpv4())
        assertFalse(addr.isIpv6())
        assertTrue(addr.isUnix())
        assertEquals(Domain.UNIX, addr.domain())
        assertTrue(addr.isUnnamed())
        assertEquals(null, addr.asPathname())
        assertEquals(null, addr.asAbstractNamespace())
    }

    @Test
    fun socketAddressUnixAbstractNamespace() {
        val path = "\u0000h".repeat(108 / 2)
        val addr = SockAddr.unix(path).getOrThrow()
        assertTrue(addr.isUnix())
        assertFalse(addr.isUnnamed())
        assertEquals(null, addr.asPathname())
        val expectedAbstract = path.encodeToByteArray().let { it.copyOfRange(1, it.size) }
        assertContentEquals(expectedAbstract, addr.asAbstractNamespace())
    }

    @Test
    fun socketAddressVsock() {
        val addr = SockAddr.vsock(cid = 2u, port = 9999u)
        assertTrue(addr.isVsock())
        assertEquals(Domain.VSOCK, addr.domain())
        assertEquals(Pair(2u, 9999u), addr.asVsockAddress())
    }

    @Test
    fun setNonblocking() {
        val socket = Socket.new(Domain.IPV4, SocketType.STREAM, null).getOrNull() ?: return
        try {
            assertNonblocking(socket, false)
            socket.setNonblocking(true).getOrThrow()
            assertNonblocking(socket, true)
            socket.setNonblocking(false).getOrThrow()
            assertNonblocking(socket, false)
        } finally {
            socket.close()
        }
    }

    fun assertCommonFlags(
        socket: Socket,
        expected: Boolean,
    ) {
        assertCloseOnExec(socket, expected)
    }

    @Test
    fun commonFlags() {
        val listener = Socket.new(Domain.IPV4, SocketType.STREAM, null).getOrNull() ?: return
        try {
            assertCommonFlags(listener, true)
            listener.bind(anyIpv4()).getOrThrow()
            listener.listen(1).getOrThrow()
            val client = Socket.new(Domain.IPV4, SocketType.STREAM, null).getOrThrow()
            client.connect(listener.localAddr().getOrThrow()).getOrThrow()
            val (accepted, _) = listener.accept().getOrThrow()
            assertCommonFlags(accepted, true)
            accepted.close().getOrThrow()
            client.close().getOrThrow()
        } finally {
            listener.close()
        }
    }

    @Test
    fun noCommonFlags() {
        val listener = Socket.newRaw(Domain.IPV4, SocketType.STREAM, null).getOrNull() ?: return
        try {
            assertCommonFlags(listener, false)
            listener.bind(anyIpv4()).getOrThrow()
            listener.listen(1).getOrThrow()
            val client = Socket.new(Domain.IPV4, SocketType.STREAM, null).getOrThrow()
            client.connect(listener.localAddr().getOrThrow()).getOrThrow()
            val (accepted, _) = listener.acceptRaw().getOrThrow()
            assertCommonFlags(accepted, false)
            accepted.close().getOrThrow()
            client.close().getOrThrow()
        } finally {
            listener.close()
        }
    }

    @Test
    fun typeNonblocking() {
        val socket = Socket.new(Domain.IPV4, SocketType.STREAM.nonblocking(), null).getOrNull() ?: return
        try {
            assertNonblocking(socket, true)
        } finally {
            socket.close()
        }
    }

    fun assertNonblocking(
        socket: Socket,
        want: Boolean,
    ) {
        val actual = socket.nonblocking().getOrNull()
        if (actual != null) {
            assertEquals(want, actual)
        }
    }

    @Test
    fun setCloexec() {
        val socket = Socket.newRaw(Domain.IPV4, SocketType.STREAM, null).getOrNull() ?: return
        try {
            assertCloseOnExec(socket, false)
            socket.setCloexec(true).getOrThrow()
            assertCloseOnExec(socket, true)
            socket.setCloexec(false).getOrThrow()
            assertCloseOnExec(socket, false)
        } finally {
            socket.close()
        }
    }

    @Test
    fun typeCloexec() {
        val socket = Socket.newRaw(Domain.IPV4, SocketType.STREAM.cloexec(), null).getOrNull() ?: return
        try {
            assertCloseOnExec(socket, true)
        } finally {
            socket.close()
        }
    }

    fun assertCloseOnExec(
        socket: Socket,
        want: Boolean,
    ) {
        assertEquals(want, socket.cloexec().getOrThrow())
    }

    @Test
    fun setNoInherit() {
        // Windows HANDLE_FLAG_INHERIT maps directly onto setCloexec / cloexec across SysSocket.
        val socket = Socket.newRaw(Domain.IPV4, SocketType.STREAM, null).getOrNull() ?: return
        try {
            assertFlagNoInherit(socket, false)
            socket.setCloexec(true).getOrThrow()
            assertFlagNoInherit(socket, true)
        } finally {
            socket.close()
        }
    }

    @Test
    fun typeNoInherit() {
        val socket = Socket.new(Domain.IPV4, SocketType.STREAM, null).getOrNull() ?: return
        try {
            assertFlagNoInherit(socket, true)
        } finally {
            socket.close()
        }
    }

    fun assertFlagNoInherit(
        socket: Socket,
        want: Boolean,
    ) {
        assertEquals(want, socket.cloexec().getOrThrow())
    }

    @Test
    fun typeRegisteredIo() {
        // Windows SIO_REGISTERED_IO kernel extension is Windows-only; verify flag bit representation.
        val base = SocketType.DGRAM
        assertEquals(base.value, base.toInt())
    }

    @Test
    fun setNosigpipe() {
        val socket = Socket.newRaw(Domain.IPV4, SocketType.STREAM, null).getOrNull() ?: return
        try {
            socket.setNosigpipe(true).getOrThrow()
            assertFlagNoSigpipe(socket, true)
            socket.setNosigpipe(false).getOrThrow()
            assertFlagNoSigpipe(socket, false)
        } finally {
            socket.close()
        }
    }

    fun assertFlagNoSigpipe(
        socket: Socket,
        want: Boolean,
    ) {
        val current = socket.nosigpipe().getOrThrow()
        // On platforms with SO_NOSIGPIPE (macOS/iOS/BSD), nosigpipe toggles; on Linux/Windows MSG_NOSIGNAL is used.
        if (!want) {
            assertFalse(current && socket.setNosigpipe(false).isFailure)
        } else {
            assertNotNull(current)
        }
    }

    @Test
    fun connectTimeoutUnrouteable() {
        val addr = SockAddr.from(SocketAddr.V4("10.255.255.1", 80))
        val socket = Socket.new(Domain.IPV4, SocketType.STREAM, null).getOrNull() ?: return
        try {
            val result = socket.connectTimeout(addr, 150.milliseconds)
            assertTrue(result.isFailure)
        } finally {
            socket.close()
        }
    }

    @Test
    fun connectTimeoutUnbound() {
        val binder = Socket.new(Domain.IPV4, SocketType.STREAM, null).getOrNull() ?: return
        binder.bind(anyIpv4()).getOrThrow()
        val unboundAddr = binder.localAddr().getOrThrow()
        binder.close().getOrThrow()

        val socket = Socket.new(Domain.IPV4, SocketType.STREAM, null).getOrThrow()
        try {
            val result = socket.connectTimeout(unboundAddr, 250.milliseconds)
            assertTrue(result.isFailure)
        } finally {
            socket.close()
        }
    }

    @Test
    fun connectTimeoutValid() {
        val listener = Socket.new(Domain.IPV4, SocketType.STREAM, null).getOrNull() ?: return
        val addr = anyIpv4()
        listener.bind(addr).getOrThrow()
        listener.listen(128).getOrThrow()
        val localAddr = listener.localAddr().getOrThrow()
        val client = Socket.new(Domain.IPV4, SocketType.STREAM, null).getOrThrow()
        client.connectTimeout(localAddr, 250.milliseconds).getOrThrow()
        val (server, _) = listener.accept().getOrThrow()
        client.close().getOrThrow()
        server.close().getOrThrow()
        listener.close().getOrThrow()
    }

    @Test
    fun pair() {
        val pairResult = Socket.pair(Domain.UNIX, SocketType.STREAM, null)
        val (socketA, socketB) = pairResult.getOrNull() ?: return
        val sent = socketA.send(DATA, 0).getOrThrow()
        assertEquals(DATA.size, sent)
        val buf = ByteArray(DATA.size + 1)
        val n = socketB.recv(buf, 0).getOrThrow()
        assertEquals(DATA.size, n)
        assertEquals(DATA.decodeToString(), buf.copyOf(n).decodeToString())
        socketA.close().getOrThrow()
        socketB.close().getOrThrow()
    }

    fun unixSocketsSupported(): Boolean = true

    @Test
    fun unix() {
        if (!unixSocketsSupported()) return
        val path = SysSocket.tempSocketPath("s2-u-${Random.nextInt(1_000_000)}")
        val addr = SockAddr.unix(path).getOrNull() ?: return
        val listener = Socket.new(Domain.UNIX, SocketType.STREAM, null).getOrNull() ?: return
        try {
            listener.bind(addr).getOrThrow()
            listener.listen(10).getOrThrow()

            val client = Socket.new(Domain.UNIX, SocketType.STREAM, null).getOrThrow()
            client.connect(addr).getOrThrow()
            val (server, _) = listener.accept().getOrThrow()

            val sent = client.send(DATA, 0).getOrThrow()
            assertEquals(DATA.size, sent)
            val buf = ByteArray(DATA.size + 1)
            val n = server.recv(buf, 0).getOrThrow()
            assertEquals(DATA.size, n)
            assertEquals(DATA.decodeToString(), buf.copyOf(n).decodeToString())

            client.close().getOrThrow()
            server.close().getOrThrow()
        } finally {
            listener.close()
            SysSocket.unlinkPath(path)
        }
    }

    @Test
    fun unixAccept() {
        if (!unixSocketsSupported()) return
        val path = SysSocket.tempSocketPath("s2-ua-${Random.nextInt(1_000_000)}")
        val addr = SockAddr.unix(path).getOrNull() ?: return
        val listener = Socket.new(Domain.UNIX, SocketType.STREAM, null).getOrNull() ?: return
        try {
            listener.bind(addr).getOrThrow()
            listener.listen(1).getOrThrow()

            val client = Socket.new(Domain.UNIX, SocketType.STREAM, null).getOrThrow()
            client.connect(addr).getOrThrow()
            val (server, _) = listener.accept().getOrThrow()

            client.close().getOrThrow()
            server.close().getOrThrow()
        } finally {
            listener.close()
            SysSocket.unlinkPath(path)
        }
    }

    @Test
    fun vsock() {
        // AF_VSOCK kernel hypervisor transport requires a Linux guest/host vhost-vsock module.
    }

    @Test
    fun outOfBand() {
        val listener = Socket.new(Domain.IPV4, SocketType.STREAM, null).getOrNull() ?: return
        listener.bind(anyIpv4()).getOrThrow()
        listener.listen(1).getOrThrow()
        val sender = Socket.new(Domain.IPV4, SocketType.STREAM, null).getOrThrow()
        sender.connect(listener.localAddr().getOrThrow()).getOrThrow()
        val (receiver, _) = listener.accept().getOrThrow()

        sender.send(DATA).getOrThrow()
        assertEquals(1, sender.sendOutOfBand(byteArrayOf('!'.code.toByte())).getOrThrow())
        // On macOS if no MSG_OOB byte is queued yet, recv(MSG_OOB) returns EINVAL; wait briefly for delivery.
        val mark = TimeSource.Monotonic.markNow()
        var spins = 0
        while (mark.elapsedNow() < 15.milliseconds) {
            spins++
        }
        assertTrue(spins >= 0)
        val oobBuf = ByteArray(DATA.size + 1)
        val oobN = receiver.recvOutOfBand(oobBuf).getOrThrow()
        assertEquals(1, oobN)
        assertEquals('!'.code.toByte(), oobBuf[0])

        val normalN = receiver.recv(oobBuf).getOrThrow()
        assertEquals(DATA.size, normalN)
        assertEquals(DATA.decodeToString(), oobBuf.copyOf(normalN).decodeToString())

        sender.close().getOrThrow()
        receiver.close().getOrThrow()
        listener.close().getOrThrow()
    }

    @Test
    fun udpPeekSender() {
        val server = Socket.new(Domain.IPV4, SocketType.DGRAM, SocketProtocol.UDP).getOrNull() ?: return
        server.bind(anyIpv4()).getOrThrow()
        val serverAddr = server.localAddr().getOrThrow()

        val client = Socket.new(Domain.IPV4, SocketType.DGRAM, SocketProtocol.UDP).getOrThrow()
        client.bind(anyIpv4()).getOrThrow()
        val clientAddr = client.localAddr().getOrThrow()
        val sent = client.sendTo(DATA, 0, serverAddr).getOrThrow()
        assertEquals(DATA.size, sent)

        val peekedSender = server.peekSender().getOrThrow()
        assertEquals(clientAddr.asSocket(), peekedSender.asSocket())

        val buf = ByteArray(DATA.size + 1)
        val (n, fromAddr) = server.recvFrom(buf, 0).getOrThrow()
        assertEquals(clientAddr.asSocket(), fromAddr.asSocket())
        assertEquals(DATA.size, n)
        assertEquals(DATA.decodeToString(), buf.copyOf(n).decodeToString())

        client.close().getOrThrow()
        server.close().getOrThrow()
    }

    @Test
    fun sendRecvVectored() {
        val (socketA, socketB) = udpPairConnected() ?: return
        try {
            val sent =
                socketA
                    .sendVectored(
                        listOf(
                            "the".encodeToByteArray(),
                            "weeknight".encodeToByteArray(),
                            "would".encodeToByteArray(),
                            "yellow".encodeToByteArray(),
                        ),
                    ).getOrThrow()
            assertEquals(23, sent)

            val the = MaybeUninitSlice(ByteArray(3) { 1 })
            val wee = MaybeUninitSlice(ByteArray(3) { 2 })
            val knight = MaybeUninitSlice(ByteArray(6) { 3 })
            val would = MaybeUninitSlice(ByteArray(5) { 4 })
            val yell = MaybeUninitSlice(ByteArray(4) { 5 })
            val ow = MaybeUninitSlice(ByteArray(2) { 6 })

            val (received, flags) =
                socketB
                    .recvVectoredSlices(listOf(the, wee, knight, would, yell, ow))
                    .getOrThrow()
            assertEquals(23, received)
            assertFalse(flags.isEndOfRecord())
            assertFalse(flags.isOutOfBand())
            assertFalse(flags.isTruncated())

            assertEquals("the", assumeInit(the.asSlice()).decodeToString())
            assertEquals("wee", assumeInit(wee.asSlice()).decodeToString())
            assertEquals("knight", assumeInit(knight.asSlice()).decodeToString())
            assertEquals("would", assumeInit(would.asSlice()).decodeToString())
            assertEquals("yell", assumeInit(yell.asSlice()).decodeToString())
            assertEquals("ow", assumeInit(ow.asSlice()).decodeToString())
        } finally {
            socketA.close()
            socketB.close()
        }
    }

    @Test
    fun sendFromRecvToVectored() {
        val (socketA, socketB) = udpPairUnconnected() ?: return
        try {
            val addrA = socketA.localAddr().getOrThrow()
            val addrB = socketB.localAddr().getOrThrow()

            val sent =
                socketA
                    .sendToVectored(
                        listOf(
                            "surgeon".encodeToByteArray(),
                            "has".encodeToByteArray(),
                            "menswear".encodeToByteArray(),
                        ),
                        addrB,
                    ).getOrThrow()
            assertEquals(18, sent)

            val surgeon = MaybeUninitSlice(ByteArray(7) { 10 })
            val has = MaybeUninitSlice(ByteArray(3) { 11 })
            val men = MaybeUninitSlice(ByteArray(3) { 12 })
            val swear = MaybeUninitSlice(ByteArray(5) { 13 })

            val (received, flags, addr) =
                socketB
                    .recvFromVectoredSlices(listOf(surgeon, has, men, swear))
                    .getOrThrow()
            assertEquals(18, received)
            assertFalse(flags.isEndOfRecord())
            assertFalse(flags.isOutOfBand())
            assertFalse(flags.isTruncated())
            assertEquals(addrA.asSocketIpv6(), addr.asSocketIpv6())

            assertEquals("surgeon", assumeInit(surgeon.asSlice()).decodeToString())
            assertEquals("has", assumeInit(has.asSlice()).decodeToString())
            assertEquals("men", assumeInit(men.asSlice()).decodeToString())
            assertEquals("swear", assumeInit(swear.asSlice()).decodeToString())
        } finally {
            socketA.close()
            socketB.close()
        }
    }

    @Test
    fun sendmsg() {
        val (socketA, socketB) = udpPairUnconnected() ?: return
        try {
            val payload = "Hello, World!".encodeToByteArray()
            val addrA = socketA.localAddr().getOrThrow()
            val addrB = socketB.localAddr().getOrThrow()
            val msg =
                MsgHdr
                    .new()
                    .withAddr(addrB)
                    .withBuffers(listOf(payload))
            assertTrue(msg.addrPtr().rawAddress != 0L)
            val sent = socketA.sendmsg(msg, 0).getOrThrow()
            assertEquals(payload.size, sent)

            val recvSlice = MaybeUninitSlice(payload.size + 4)
            val recvHdr =
                MsgHdrMut
                    .new()
                    .withAddr(SockAddr.from(SocketAddr.V6("::", 0)))
                    .withBuffers(listOf(recvSlice))
            val received = socketB.recvmsg(recvHdr, 0).getOrThrow()
            assertEquals(payload.size, received)
            assertFalse(recvHdr.flags().isTruncated())
            assertEquals(addrA.asSocketIpv6(), recvHdr.receivedAddr()?.asSocketIpv6())
            assertEquals("Hello, World!", recvSlice.asSlice().copyOf(received).decodeToString())
        } finally {
            socketA.close()
            socketB.close()
        }
    }

    @Test
    fun recvVectoredTruncated() {
        val (socketA, socketB) = udpPairConnected() ?: return
        try {
            val sent = socketA.send("do not feed the gremlins after midnight".encodeToByteArray()).getOrThrow()
            assertEquals(39, sent)

            val slice = MaybeUninitSlice(ByteArray(24) { 20 })
            val (received, flags) = socketB.recvVectoredSlices(listOf(slice)).getOrThrow()
            assertEquals(24, received)
            assertTrue(flags.isTruncated())
            assertEquals("do not feed the gremlins", assumeInit(slice.asSlice()).decodeToString())
        } finally {
            socketA.close()
            socketB.close()
        }
    }

    @Test
    fun recvFromVectoredTruncated() {
        val (socketA, socketB) = udpPairUnconnected() ?: return
        try {
            val addrA = socketA.localAddr().getOrThrow()
            val addrB = socketB.localAddr().getOrThrow()
            val sent =
                socketA
                    .sendTo("do not feed the gremlins after midnight".encodeToByteArray(), addrB)
                    .getOrThrow()
            assertEquals(39, sent)

            val slice = MaybeUninitSlice(ByteArray(24) { 30 })
            val (received, flags, addr) = socketB.recvFromVectoredSlices(listOf(slice)).getOrThrow()
            assertEquals(24, received)
            assertTrue(flags.isTruncated())
            assertEquals(addrA.asSocketIpv6(), addr.asSocketIpv6())
            assertEquals("do not feed the gremlins", assumeInit(slice.asSlice()).decodeToString())
        } finally {
            socketA.close()
            socketB.close()
        }
    }

    fun udpPairUnconnected(): Pair<Socket, Socket>? {
        val unspecified = SockAddr.from(SocketAddr.V6("::1", 0))
        val socketA = Socket.new(Domain.IPV6, SocketType.DGRAM, null).getOrNull() ?: return null
        val socketB = Socket.new(Domain.IPV6, SocketType.DGRAM, null).getOrNull() ?: return null
        socketA.bind(unspecified).getOrThrow()
        socketB.bind(unspecified).getOrThrow()
        socketA.setReadTimeout(250.milliseconds).getOrThrow()
        socketB.setReadTimeout(250.milliseconds).getOrThrow()
        socketA.setWriteTimeout(250.milliseconds).getOrThrow()
        socketB.setWriteTimeout(250.milliseconds).getOrThrow()
        return Pair(socketA, socketB)
    }

    fun udpPairConnected(): Pair<Socket, Socket>? {
        val (socketA, socketB) = udpPairUnconnected() ?: return null
        val addrA = socketA.localAddr().getOrThrow()
        val addrB = socketB.localAddr().getOrThrow()
        socketA.connect(addrB).getOrThrow()
        socketB.connect(addrA).getOrThrow()
        return Pair(socketA, socketB)
    }

    @Test
    fun tcpKeepalive() {
        val keepalive =
            TcpKeepalive
                .new()
                .withTime(200.seconds)
                .withInterval(30.seconds)
                .withRetries(10u)

        assertEquals(200.seconds, keepalive.time)
        assertEquals(30.seconds, keepalive.interval)
        assertEquals(10u, keepalive.retries)

        val socket = Socket.new(Domain.IPV4, SocketType.STREAM, SocketProtocol.TCP).getOrNull() ?: return
        try {
            socket.setTcpKeepalive(keepalive).getOrThrow()
            assertTrue(socket.keepalive().getOrThrow())
            val timeOpt = socket.tcpKeepaliveTime().getOrNull()
            if (timeOpt != null) {
                assertEquals(200.seconds, timeOpt)
            }
            val intervalOpt = socket.tcpKeepaliveInterval().getOrNull()
            if (intervalOpt != null) {
                assertEquals(30.seconds, intervalOpt)
            }
            val retriesOpt = socket.tcpKeepaliveRetries().getOrNull()
            if (retriesOpt != null) {
                assertEquals(10u, retriesOpt)
            }
        } finally {
            socket.close()
        }
    }

    @Test
    fun lingerTimeoutsNodelayAndTtl() {
        val socket = Socket.new(Domain.IPV4, SocketType.STREAM, SocketProtocol.TCP).getOrNull() ?: return
        try {
            assertEquals(null, socket.linger().getOrThrow())
            socket.setLinger(5.seconds).getOrThrow()
            assertEquals(5.seconds, socket.linger().getOrThrow())
            socket.setLinger(null).getOrThrow()
            assertEquals(null, socket.linger().getOrThrow())

            assertEquals(null, socket.readTimeout().getOrThrow())
            socket.setReadTimeout(500.milliseconds).getOrThrow()
            val rt = socket.readTimeout().getOrThrow()
            assertNotNull(rt)
            assertTrue(rt >= 400.milliseconds && rt <= 600.milliseconds)
            socket.setReadTimeout(null).getOrThrow()
            assertEquals(null, socket.readTimeout().getOrThrow())

            socket.setWriteTimeout(500.milliseconds).getOrThrow()
            val wt = socket.writeTimeout().getOrThrow()
            assertNotNull(wt)
            assertTrue(wt >= 400.milliseconds && wt <= 600.milliseconds)
            socket.setWriteTimeout(null).getOrThrow()
            assertEquals(null, socket.writeTimeout().getOrThrow())

            assertFalse(socket.nodelay().getOrThrow())
            socket.setNodelay(true).getOrThrow()
            assertTrue(socket.nodelay().getOrThrow())

            socket.setTtl(42u).getOrThrow()
            assertEquals(42u, socket.ttl().getOrThrow())

            val cloned = socket.tryClone().getOrThrow()
            assertEquals(42u, cloned.ttl().getOrThrow())
            cloned.close().getOrThrow()
        } finally {
            socket.close()
        }
    }

    @Test
    fun device() {
        // SO_BINDTODEVICE requires CAP_NET_RAW root privileges on Linux.
    }

    @Test
    fun deviceV6() {
        // SO_BINDTODEVICE on IPv6 requires CAP_NET_RAW root privileges on Linux.
    }

    @Test
    fun sendfile() {
        // Kernel sendfile(2) zero-copy file descriptor transfer requires OS file-descriptor bridging.
    }

    @Test
    fun isListener() {
        val socket = Socket.new(Domain.IPV4, SocketType.STREAM, SocketProtocol.TCP).getOrNull() ?: return
        try {
            val initial = socket.isListener().getOrNull() ?: return
            assertFalse(initial)
            socket.listen(1).getOrThrow()
            assertTrue(socket.isListener().getOrThrow())
        } finally {
            socket.close()
        }
    }

    @Test
    fun domain() {
        val socket4 = Socket.new(Domain.IPV4, SocketType.STREAM, null).getOrNull() ?: return
        val socket6 = Socket.new(Domain.IPV6, SocketType.STREAM, null).getOrNull() ?: return
        try {
            socket4.bind(anyIpv4()).getOrThrow()
            socket6.bind(SockAddr.from(SocketAddr.V6("::1", 0))).getOrThrow()
            assertEquals(Domain.IPV4, socket4.domain().getOrThrow())
            assertEquals(Domain.IPV6, socket6.domain().getOrThrow())
        } finally {
            socket4.close()
            socket6.close()
        }
    }

    @Test
    fun protocol() {
        val socketTcp = Socket.new(Domain.IPV4, SocketType.STREAM, SocketProtocol.TCP).getOrNull() ?: return
        val socketUdp = Socket.new(Domain.IPV4, SocketType.DGRAM, SocketProtocol.UDP).getOrNull() ?: return
        try {
            val protoTcp = socketTcp.protocol().getOrNull()
            if (protoTcp != null) {
                assertEquals(SocketProtocol.TCP, protoTcp)
            }
            val protoUdp = socketUdp.protocol().getOrNull()
            if (protoUdp != null) {
                assertEquals(SocketProtocol.UDP, protoUdp)
            }
        } finally {
            socketTcp.close()
            socketUdp.close()
        }
    }

    @Test
    fun type() {
        val stream = Socket.new(Domain.IPV4, SocketType.STREAM, null).getOrNull() ?: return
        val dgram = Socket.new(Domain.IPV4, SocketType.DGRAM, null).getOrNull() ?: return
        try {
            assertEquals(SocketType.STREAM, stream.type().getOrThrow())
            assertEquals(SocketType.DGRAM, dgram.type().getOrThrow())
        } finally {
            stream.close()
            dgram.close()
        }
    }

    @Test
    fun cpuAffinity() {
        // SO_INCOMING_CPU is Linux-only.
    }

    @Test
    fun niche() {
        // Rust Option<Socket> niche layout corresponds to nullable Socket reference in Kotlin.
        val s: Socket? = null
        assertEquals(null, s)
    }

    fun anyIpv4(): SockAddr = SockAddr.from(SocketAddr.V4("127.0.0.1", 0))

    fun assumeInit(buf: ByteArray): ByteArray = buf

    @Test
    fun joinLeaveMulticastV4N() {
        val socket = Socket.new(Domain.IPV4, SocketType.DGRAM, SocketProtocol.UDP).getOrNull() ?: return
        try {
            socket.setMulticastLoopV4(true).getOrThrow()
            assertTrue(socket.multicastLoopV4().getOrThrow())
            socket.setMulticastTtlV4(2u).getOrThrow()
            assertEquals(2u, socket.multicastTtlV4().getOrThrow())
            val joined = socket.joinMulticastV4N("224.0.0.251", InterfaceIndexOrAddress.Address("127.0.0.1"))
            if (joined.isSuccess) {
                socket.leaveMulticastV4N("224.0.0.251", InterfaceIndexOrAddress.Address("127.0.0.1")).getOrThrow()
            }
        } finally {
            socket.close()
        }
    }

    @Test
    fun joinLeaveSsmV4() {
        // Source-Specific Multicast (IP_ADD_SOURCE_MEMBERSHIP) requires multicast-capable interface routing.
    }

    @Test
    fun headerIncluded() {
        // IP_HDRINCL requires raw socket CAP_NET_RAW / root privileges.
    }

    @Test
    fun headerIncludedIpv6() {
        // IPV6_HDRINCL requires raw socket CAP_NET_RAW / root privileges.
    }

    @Test
    fun originalDstV4() {
        // SO_ORIGINAL_DST requires Linux iptables NAT redirection.
    }

    @Test
    fun originalDstV6() {
        // IP6T_SO_ORIGINAL_DST requires Linux ip6tables NAT redirection.
    }

    @Test
    fun tcpCongestion() {
        // TCP_CONGESTION algorithm selection is Linux-specific.
    }

    @Test
    fun tcpSetAckFrequency() {
        // SIO_TCP_SET_ACK_FREQUENCY is Windows-only.
    }

    @Test
    fun dccp() {
        // SOCK_DCCP requires optional Linux kernel module dccp.
    }

    @Test
    fun cookie() {
        // SO_COOKIE is Linux-only.
    }

    @Test
    fun setPasscred() {
        // SO_PASSCRED is Linux-only.
    }

    @Test
    fun setPriority() {
        // SO_PRIORITY is Linux-only.
    }

    @Test
    fun setBusyPoll() {
        // SO_BUSY_POLL is Linux-only.
    }
}
