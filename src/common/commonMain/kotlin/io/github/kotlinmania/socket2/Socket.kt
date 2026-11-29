// port-lint: source socket.rs
package io.github.kotlinmania.socket2

import io.github.kotlinmania.libc.unix.bsd.apple.MSG_OOB
import io.github.kotlinmania.libc.unix.bsd.apple.MSG_PEEK
import io.github.kotlinmania.socket2.sys.SysSocket
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * An owned wrapper around a system socket.
 *
 * Provides cross-platform access to low-level OS socket syscalls across Native (POSIX and WinSock2),
 * JVM/Android (JNI), and Node.js (N-API).
 */
public class Socket internal constructor(
    private var inner: SysSocket?,
) {
    public companion object {
        /**
         * Creates a new socket and configures standard close-on-exec and signal-suppression flags.
         */
        public fun new(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol? = null,
        ): Result<Socket> = SysSocket.new(domain, type, protocol, setCommonFlags = true).map { Socket(it) }

        /**
         * Creates a new socket without setting common close-on-exec or signal-suppression flags.
         */
        public fun newRaw(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol? = null,
        ): Result<Socket> = SysSocket.new(domain, type, protocol, setCommonFlags = false).map { Socket(it) }

        /**
         * Creates a new socket and throws if socket creation fails (ergonomic entrypoint for Swift callers).
         */
        public fun createSocket(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol? = null,
        ): Socket = new(domain, type, protocol).getOrThrow()

        /**
         * Constructs a socket from a raw descriptor handle.
         */
        public fun fromRaw(raw: Int): Socket = Socket(SysSocket.fromRaw(raw))

        /**
         * Creates a pair of interconnected sockets with common flags applied.
         */
        public fun pair(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol? = null,
        ): Result<Pair<Socket, Socket>> =
            SysSocket.pair(domain, type, protocol, setCommonFlags = true).map { (a, b) ->
                Pair(Socket(a), Socket(b))
            }

        /**
         * Creates a pair of interconnected sockets without setting common flags.
         */
        public fun pairRaw(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol? = null,
        ): Result<Pair<Socket, Socket>> =
            SysSocket.pair(domain, type, protocol, setCommonFlags = false).map { (a, b) ->
                Pair(Socket(a), Socket(b))
            }
    }

    private fun inner(): SysSocket {
        val current = inner
        return current ?: throw IllegalStateException("Socket is closed")
    }

    public fun asRaw(): Int = inner().raw

    public fun intoRaw(): Int {
        val s = inner()
        val raw = s.raw
        inner = null
        return raw
    }

    public fun bind(address: SockAddr): Result<Unit> = inner().bind(address)

    public fun bindAddress(address: SockAddr) {
        bind(address).getOrThrow()
    }

    public fun connect(address: SockAddr): Result<Unit> = inner().connect(address)

    public fun connectAddress(address: SockAddr) {
        connect(address).getOrThrow()
    }

    public fun connectTimeout(
        address: SockAddr,
        timeout: Duration,
    ): Result<Unit> = inner().connectTimeout(address, timeout)

    public fun listen(backlog: Int): Result<Unit> = inner().listen(backlog)

    public fun listenBacklog(backlog: Int) {
        listen(backlog).getOrThrow()
    }

    public fun accept(): Result<Pair<Socket, SockAddr>> =
        inner().accept(setCommonFlags = true).map { (client, addr) ->
            Pair(Socket(client), addr)
        }

    public fun acceptRaw(): Result<Pair<Socket, SockAddr>> =
        inner().accept(setCommonFlags = false).map { (client, addr) ->
            Pair(Socket(client), addr)
        }

    public fun acceptSocket(): Socket = accept().getOrThrow().first

    public fun localAddr(): Result<SockAddr> = inner().localAddr()

    public fun localAddress(): SockAddr = localAddr().getOrThrow()

    public fun peerAddr(): Result<SockAddr> = inner().peerAddr()

    public fun peerAddress(): SockAddr = peerAddr().getOrThrow()

    public fun domain(): Result<Domain> = inner().domain()

    public fun protocol(): Result<SocketProtocol?> = inner().protocol()

    public fun type(): Result<SocketType> = inner().type()

    public fun isListener(): Result<Boolean> = inner().isListener()

    public fun tryClone(): Result<Socket> = inner().tryClone().map { Socket(it) }

    public fun setNonblocking(nonblocking: Boolean): Result<Unit> = inner().setNonblocking(nonblocking)

    public fun nonblocking(): Result<Boolean> = inner().nonblocking()

    public fun setCloexec(cloexec: Boolean): Result<Unit> = inner().setCloexec(cloexec)

    public fun cloexec(): Result<Boolean> = inner().cloexec()

    public fun setNosigpipe(nosigpipe: Boolean): Result<Unit> = inner().setNosigpipe(nosigpipe)

    public fun nosigpipe(): Result<Boolean> = inner().nosigpipe()

    public fun shutdown(how: Shutdown): Result<Unit> = inner().shutdown(how)

    public fun recv(
        buffer: ByteArray,
        flags: Int = 0,
    ): Result<Int> = inner().recv(buffer, flags)

    public fun recvBytes(
        buffer: ByteArray,
        flags: Int = 0,
    ): Int = recv(buffer, flags).getOrThrow()

    public fun recvOutOfBand(buffer: ByteArray): Result<Int> = recvWithFlags(buffer, MSG_OOB)

    public fun recvWithFlags(
        buffer: ByteArray,
        flags: Int,
    ): Result<Int> = inner().recv(buffer, flags)

    public fun recvVectored(buffers: List<ByteArray>): Result<Int> =
        recvVectoredWithFlags(buffers, 0).map { it.first }

    public fun recvVectoredWithFlags(
        buffers: List<ByteArray>,
        flags: Int,
    ): Result<Pair<Int, RecvFlags>> {
        val totalCap = buffers.sumOf { it.size }
        val flat = ByteArray(totalCap)
        return inner()
            .recvmsg(flat, wantAddress = false, controlOut = null, flags = flags)
            .map { outcome ->
                scatterIntoBuffers(flat, minOf(outcome.bytesRead, totalCap), buffers)
                Pair(outcome.bytesRead, RecvFlags(outcome.msgFlags))
            }
    }

    public fun recvVectoredSlices(
        buffers: List<MaybeUninitSlice>,
        flags: Int = 0,
    ): Result<Pair<Int, RecvFlags>> = recvVectoredWithFlags(buffers.map { it.buffer }, flags)

    public fun peek(buffer: ByteArray): Result<Int> = recvWithFlags(buffer, MSG_PEEK)

    public fun recvFrom(
        buffer: ByteArray,
        flags: Int = 0,
    ): Result<Pair<Int, SockAddr>> = inner().recvFrom(buffer, flags)

    public fun recvBytesFrom(
        buffer: ByteArray,
        flags: Int = 0,
    ): Pair<Int, SockAddr> = recvFrom(buffer, flags).getOrThrow()

    public fun recvFromWithFlags(
        buffer: ByteArray,
        flags: Int,
    ): Result<Pair<Int, SockAddr>> = inner().recvFrom(buffer, flags)

    public fun recvFromVectored(buffers: List<ByteArray>): Result<Pair<Int, SockAddr>> =
        recvFromVectoredWithFlags(buffers, 0).map { outcome ->
            Pair(outcome.first, outcome.third)
        }

    public fun recvFromVectoredWithFlags(
        buffers: List<ByteArray>,
        flags: Int,
    ): Result<Triple<Int, RecvFlags, SockAddr>> {
        val totalCap = buffers.sumOf { it.size }
        val flat = ByteArray(totalCap)
        return inner()
            .recvmsg(flat, wantAddress = true, controlOut = null, flags = flags)
            .map { outcome ->
                scatterIntoBuffers(flat, minOf(outcome.bytesRead, totalCap), buffers)
                val sender = outcome.address ?: SockAddr.new(SockAddrStorage.zeroed(), 0u)
                Triple(outcome.bytesRead, RecvFlags(outcome.msgFlags), sender)
            }
    }

    public fun recvFromVectoredSlices(
        buffers: List<MaybeUninitSlice>,
        flags: Int = 0,
    ): Result<Triple<Int, RecvFlags, SockAddr>> = recvFromVectoredWithFlags(buffers.map { it.buffer }, flags)

    public fun peekFrom(buffer: ByteArray): Result<Pair<Int, SockAddr>> =
        recvFromWithFlags(buffer, MSG_PEEK)

    public fun peekSender(): Result<SockAddr> =
        recvFromVectoredWithFlags(listOf(ByteArray(8)), MSG_PEEK).map { it.third }

    public fun recvmsg(
        msg: MsgHdrMut,
        flags: Int = 0,
    ): Result<Int> {
        val slices = msg.peekBuffers()
        val totalCap = slices.sumOf { it.size }
        val flat = ByteArray(totalCap)
        val wantAddr = msg.wantsAddress()
        val ctrlBuf = msg.peekControl()
        return inner()
            .recvmsg(flat, wantAddress = wantAddr, controlOut = ctrlBuf, flags = flags)
            .map { outcome ->
                scatterIntoBuffers(flat, minOf(outcome.bytesRead, totalCap), slices.map { it.buffer })
                msg.recordReceiveOutcome(outcome.address, outcome.msgFlags, outcome.controlLen)
                outcome.bytesRead
            }
    }

    public fun send(
        buffer: ByteArray,
        flags: Int = 0,
    ): Result<Int> = inner().send(buffer, flags)

    public fun sendBytes(
        buffer: ByteArray,
        flags: Int = 0,
    ): Int = send(buffer, flags).getOrThrow()

    public fun sendWithFlags(
        buffer: ByteArray,
        flags: Int,
    ): Result<Int> = inner().send(buffer, flags)

    public fun sendVectored(buffers: List<ByteArray>): Result<Int> = sendVectoredWithFlags(buffers, 0)

    public fun sendVectoredWithFlags(
        buffers: List<ByteArray>,
        flags: Int,
    ): Result<Int> = inner().sendmsg(gatherBuffers(buffers), address = null, control = null, flags = flags)

    public fun sendOutOfBand(buffer: ByteArray): Result<Int> = sendWithFlags(buffer, MSG_OOB)

    public fun sendTo(
        buffer: ByteArray,
        address: SockAddr,
    ): Result<Int> = inner().sendTo(buffer, 0, address)

    public fun sendBytesTo(
        buffer: ByteArray,
        address: SockAddr,
    ): Int = sendTo(buffer, address).getOrThrow()

    public fun sendTo(
        buffer: ByteArray,
        flags: Int,
        address: SockAddr,
    ): Result<Int> = inner().sendTo(buffer, flags, address)

    public fun sendToWithFlags(
        buffer: ByteArray,
        flags: Int,
        addr: SockAddr,
    ): Result<Int> = inner().sendTo(buffer, flags, addr)

    public fun sendToVectored(
        buffers: List<ByteArray>,
        addr: SockAddr,
    ): Result<Int> = sendToVectoredWithFlags(buffers, 0, addr)

    public fun sendToVectoredWithFlags(
        buffers: List<ByteArray>,
        flags: Int,
        addr: SockAddr,
    ): Result<Int> = inner().sendmsg(gatherBuffers(buffers), address = addr, control = null, flags = flags)

    public fun sendmsg(
        msg: MsgHdr,
        flags: Int = 0,
    ): Result<Int> {
        val payload = gatherBuffers(msg.peekBuffers())
        val effectiveFlags = flags or msg.peekFlags()
        return inner().sendmsg(payload, address = msg.peekAddress(), control = msg.peekControl(), flags = effectiveFlags)
    }

    public fun close(): Result<Unit> {
        val s = inner
        if (s == null) {
            return Result.failure(IllegalStateException("Socket already closed"))
        }
        inner = null
        return s.close()
    }

    public fun closeSocket() {
        close().getOrThrow()
    }

    public fun takeError(): Result<Int?> = inner().takeError()

    public fun reuseAddress(): Result<Boolean> = inner().reuseAddress()

    public fun setReuseAddress(reuse: Boolean): Result<Unit> = inner().setReuseAddress(reuse)

    public fun reusePort(): Result<Boolean> = inner().reusePort()

    public fun setReusePort(reuse: Boolean): Result<Unit> = inner().setReusePort(reuse)

    public fun broadcast(): Result<Boolean> = inner().broadcast()

    public fun setBroadcast(broadcast: Boolean): Result<Unit> = inner().setBroadcast(broadcast)

    public fun keepalive(): Result<Boolean> = inner().keepalive()

    public fun setKeepalive(keepalive: Boolean): Result<Unit> = inner().setKeepalive(keepalive)

    public fun linger(): Result<Duration?> = inner().linger()

    public fun setLinger(linger: Duration?): Result<Unit> = inner().setLinger(linger)

    public fun outOfBandInline(): Result<Boolean> = inner().outOfBandInline()

    public fun setOutOfBandInline(oobInline: Boolean): Result<Unit> = inner().setOutOfBandInline(oobInline)

    public fun passcred(): Result<Boolean> {
        inner()
        return Result.failure(UnsupportedOperationException("SO_PASSCRED is Linux-only"))
    }

    public fun setPasscred(passcred: Boolean): Result<Unit> {
        inner()
        return Result.failure(UnsupportedOperationException("SO_PASSCRED($passcred) is Linux-only"))
    }

    public fun priority(): Result<UInt> {
        inner()
        return Result.failure(UnsupportedOperationException("SO_PRIORITY is Linux-only"))
    }

    public fun setPriority(priority: UInt): Result<Unit> {
        inner()
        return Result.failure(UnsupportedOperationException("SO_PRIORITY($priority) is Linux-only"))
    }

    public fun sendBufferSize(): Result<Int> = inner().sendBufferSize()

    public fun setSendBufferSize(size: Int): Result<Unit> = inner().setSendBufferSize(size)

    public fun recvBufferSize(): Result<Int> = inner().recvBufferSize()

    public fun setRecvBufferSize(size: Int): Result<Unit> = inner().setRecvBufferSize(size)

    public fun readTimeout(): Result<Duration?> = inner().readTimeout()

    public fun setReadTimeout(duration: Duration?): Result<Unit> = inner().setReadTimeout(duration)

    public fun writeTimeout(): Result<Duration?> = inner().writeTimeout()

    public fun setWriteTimeout(duration: Duration?): Result<Unit> = inner().setWriteTimeout(duration)

    public fun nodelay(): Result<Boolean> = inner().nodelay()

    public fun setNodelay(nodelay: Boolean): Result<Unit> = inner().setNodelay(nodelay)

    public fun ttl(): Result<UInt> = inner().ttl()

    public fun setTtl(ttl: UInt): Result<Unit> = inner().setTtl(ttl)

    public fun headerIncludedV4(): Result<Boolean> = inner().headerIncludedV4()

    public fun setHeaderIncludedV4(included: Boolean): Result<Unit> = inner().setHeaderIncludedV4(included)

    public fun ipTransparentV4(): Result<Boolean> {
        inner()
        return Result.failure(UnsupportedOperationException("IP_TRANSPARENT is Linux-only"))
    }

    public fun setIpTransparentV4(transparent: Boolean): Result<Unit> {
        inner()
        return Result.failure(UnsupportedOperationException("IP_TRANSPARENT($transparent) is Linux-only"))
    }

    public fun joinMulticastV4(
        multiaddr: String,
        iface: String,
    ): Result<Unit> = inner().joinMulticastV4(multiaddr, InterfaceIndexOrAddress.Address(iface))

    public fun leaveMulticastV4(
        multiaddr: String,
        iface: String,
    ): Result<Unit> = inner().leaveMulticastV4(multiaddr, InterfaceIndexOrAddress.Address(iface))

    public fun joinMulticastV4N(
        multiaddr: String,
        iface: InterfaceIndexOrAddress,
    ): Result<Unit> = inner().joinMulticastV4(multiaddr, iface)

    public fun leaveMulticastV4N(
        multiaddr: String,
        iface: InterfaceIndexOrAddress,
    ): Result<Unit> = inner().leaveMulticastV4(multiaddr, iface)

    public fun joinSsmV4(
        source: String,
        group: String,
        iface: String,
    ): Result<Unit> {
        inner()
        return Result.failure(
            UnsupportedOperationException("IP_ADD_SOURCE_MEMBERSHIP($source, $group, $iface) not supported on host"),
        )
    }

    public fun leaveSsmV4(
        source: String,
        group: String,
        iface: String,
    ): Result<Unit> {
        inner()
        return Result.failure(
            UnsupportedOperationException("IP_DROP_SOURCE_MEMBERSHIP($source, $group, $iface) not supported on host"),
        )
    }

    public fun multicastAllV4(): Result<Boolean> {
        inner()
        return Result.failure(UnsupportedOperationException("IP_MULTICAST_ALL is Linux-only"))
    }

    public fun setMulticastAllV4(all: Boolean): Result<Unit> {
        inner()
        return Result.failure(UnsupportedOperationException("IP_MULTICAST_ALL($all) is Linux-only"))
    }

    public fun multicastIfV4(): Result<String> {
        inner()
        return Result.failure(UnsupportedOperationException("IP_MULTICAST_IF address query not supported"))
    }

    public fun setMulticastIfV4(iface: String): Result<Unit> {
        inner()
        return Result.failure(UnsupportedOperationException("IP_MULTICAST_IF($iface) not supported"))
    }

    public fun multicastLoopV4(): Result<Boolean> = inner().multicastLoopV4()

    public fun setMulticastLoopV4(loopV4: Boolean): Result<Unit> = inner().setMulticastLoopV4(loopV4)

    public fun multicastTtlV4(): Result<UInt> = inner().multicastTtlV4()

    public fun setMulticastTtlV4(ttl: UInt): Result<Unit> = inner().setMulticastTtlV4(ttl)

    public fun ttlV4(): Result<UInt> = ttl()

    public fun setTtlV4(ttl: UInt): Result<Unit> = setTtl(ttl)

    public fun setTosV4(tos: UInt): Result<Unit> = inner().setTosV4(tos)

    public fun tosV4(): Result<UInt> = inner().tosV4()

    public fun setRecvTosV4(recvTos: Boolean): Result<Unit> {
        inner()
        return Result.failure(UnsupportedOperationException("IP_RECVTOS($recvTos) not supported"))
    }

    public fun recvTosV4(): Result<Boolean> {
        inner()
        return Result.failure(UnsupportedOperationException("IP_RECVTOS not supported"))
    }

    public fun originalDstV4(): Result<SockAddr> {
        inner()
        return Result.failure(UnsupportedOperationException("SO_ORIGINAL_DST requires Linux netfilter"))
    }

    public fun headerIncludedV6(): Result<Boolean> = inner().headerIncludedV6()

    public fun setHeaderIncludedV6(included: Boolean): Result<Unit> = inner().setHeaderIncludedV6(included)

    public fun joinMulticastV6(
        multiaddr: String,
        iface: UInt,
    ): Result<Unit> = inner().joinMulticastV6(multiaddr, iface)

    public fun leaveMulticastV6(
        multiaddr: String,
        iface: UInt,
    ): Result<Unit> = inner().leaveMulticastV6(multiaddr, iface)

    public fun multicastHopsV6(): Result<UInt> = inner().multicastHopsV6()

    public fun setMulticastHopsV6(hops: UInt): Result<Unit> = inner().setMulticastHopsV6(hops)

    public fun multicastAllV6(): Result<Boolean> {
        inner()
        return Result.failure(UnsupportedOperationException("IPV6_MULTICAST_ALL is Linux-only"))
    }

    public fun setMulticastAllV6(all: Boolean): Result<Unit> {
        inner()
        return Result.failure(UnsupportedOperationException("IPV6_MULTICAST_ALL($all) is Linux-only"))
    }

    public fun multicastIfV6(): Result<UInt> {
        inner()
        return Result.failure(UnsupportedOperationException("IPV6_MULTICAST_IF query not supported"))
    }

    public fun setMulticastIfV6(iface: UInt): Result<Unit> {
        inner()
        return Result.failure(UnsupportedOperationException("IPV6_MULTICAST_IF($iface) not supported"))
    }

    public fun multicastLoopV6(): Result<Boolean> = inner().multicastLoopV6()

    public fun setMulticastLoopV6(loopV6: Boolean): Result<Unit> = inner().setMulticastLoopV6(loopV6)

    public fun unicastHopsV6(): Result<UInt> = inner().unicastHopsV6()

    public fun setUnicastHopsV6(hops: UInt): Result<Unit> = inner().setUnicastHopsV6(hops)

    public fun onlyV6(): Result<Boolean> = inner().onlyV6()

    public fun setOnlyV6(onlyV6: Boolean): Result<Unit> = inner().setOnlyV6(onlyV6)

    public fun recvTclassV6(): Result<Boolean> {
        inner()
        return Result.failure(UnsupportedOperationException("IPV6_RECVTCLASS not supported"))
    }

    public fun setRecvTclassV6(recvTclass: Boolean): Result<Unit> {
        inner()
        return Result.failure(UnsupportedOperationException("IPV6_RECVTCLASS($recvTclass) not supported"))
    }

    public fun recvHoplimitV6(): Result<Boolean> {
        inner()
        return Result.failure(UnsupportedOperationException("IPV6_RECVHOPLIMIT not supported"))
    }

    public fun setRecvHoplimitV6(recvHoplimit: Boolean): Result<Unit> {
        inner()
        return Result.failure(UnsupportedOperationException("IPV6_RECVHOPLIMIT($recvHoplimit) not supported"))
    }

    public fun originalDstV6(): Result<SockAddr> {
        inner()
        return Result.failure(UnsupportedOperationException("IP6T_SO_ORIGINAL_DST requires Linux ip6tables"))
    }

    public fun tcpKeepaliveTime(): Result<Duration> = inner().tcpKeepaliveTime()

    public fun tcpKeepaliveInterval(): Result<Duration> = inner().tcpKeepaliveInterval()

    public fun tcpKeepaliveRetries(): Result<UInt> = inner().tcpKeepaliveRetries()

    public fun setTcpKeepalive(params: TcpKeepalive): Result<Unit> = inner().setTcpKeepalive(params)

    public fun tcpNodelay(): Result<Boolean> = nodelay()

    public fun setTcpNodelay(nodelay: Boolean): Result<Unit> = setNodelay(nodelay)

    public fun read(buffer: ByteArray): Result<Int> = recv(buffer)

    public fun readVectored(buffers: List<ByteArray>): Result<Int> = recvVectored(buffers)

    public fun write(buffer: ByteArray): Result<Int> = send(buffer)

    public fun writeVectored(buffers: List<ByteArray>): Result<Int> = sendVectored(buffers)

    public fun flush(): Result<Unit> {
        inner()
        return Result.success(Unit)
    }

    public fun fmt(): String = toString()

    override fun toString(): String = "Socket(inner=$inner)"
}

private fun gatherBuffers(buffers: List<ByteArray>): ByteArray {
    val totalLen = buffers.sumOf { it.size }
    val combined = ByteArray(totalLen)
    var offset = 0
    for (buf in buffers) {
        if (buf.isNotEmpty()) {
            buf.copyInto(combined, destinationOffset = offset)
            offset += buf.size
        }
    }
    return combined
}

private fun scatterIntoBuffers(
    source: ByteArray,
    count: Int,
    buffers: List<ByteArray>,
) {
    var remaining = count.coerceIn(0, source.size)
    var srcOffset = 0
    for (buf in buffers) {
        if (remaining <= 0) break
        val chunk = minOf(remaining, buf.size)
        if (chunk > 0) {
            source.copyInto(buf, destinationOffset = 0, startIndex = srcOffset, endIndex = srcOffset + chunk)
            srcOffset += chunk
            remaining -= chunk
        }
    }
}

/**
 * Local interface specified by its index or an IPv4 address assigned to it.
 */
public sealed class InterfaceIndexOrAddress {
    public data class Index(
        val index: UInt,
    ) : InterfaceIndexOrAddress()

    public data class Address(
        val address: String,
    ) : InterfaceIndexOrAddress()
}

public fun setCommonType(type: SocketType): SocketType = type.cloexec()

public fun setCommonFlags(socket: Socket): Result<Socket> =
    socket.setCloexec(true).map {
        socket.setNosigpipe(true)
        socket
    }

public fun setCommonAcceptFlags(socket: Socket): Result<Socket> = setCommonFlags(socket)

public fun fromLinger(
    onoff: Int,
    lingerSecs: Int,
): Duration? =
    if (onoff == 0) {
        null
    } else {
        lingerSecs.toLong().seconds
    }

public fun intoLinger(duration: Duration?): Pair<Int, Int> =
    if (duration != null) {
        Pair(1, duration.inWholeSeconds.toInt())
    } else {
        Pair(0, 0)
    }
