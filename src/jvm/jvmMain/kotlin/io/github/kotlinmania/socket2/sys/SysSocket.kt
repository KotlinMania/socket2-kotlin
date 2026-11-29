package io.github.kotlinmania.socket2.sys

import io.github.kotlinmania.libc.fuchsia.EINPROGRESS
import io.github.kotlinmania.libc.unix.linuxlike.SockaddrStorage
import io.github.kotlinmania.socket2.Domain
import io.github.kotlinmania.socket2.InterfaceIndexOrAddress
import io.github.kotlinmania.socket2.Shutdown
import io.github.kotlinmania.socket2.SockAddr
import io.github.kotlinmania.socket2.SocketProtocol
import io.github.kotlinmania.socket2.SocketType
import io.github.kotlinmania.socket2.TcpKeepalive
import io.github.kotlinmania.socket2.fromLinger
import io.github.kotlinmania.socket2.internal.Socket2Jni
import io.github.kotlinmania.socket2.intoLinger
import kotlin.time.Duration
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Duration.Companion.seconds

private const val OPT_SOL_SOCKET: Int = 0
private const val OPT_SO_REUSEADDR: Int = 1
private const val OPT_SO_REUSEPORT: Int = 2
private const val OPT_SO_BROADCAST: Int = 3
private const val OPT_SO_KEEPALIVE: Int = 4
private const val OPT_SO_SNDBUF: Int = 5
private const val OPT_SO_RCVBUF: Int = 6
private const val OPT_SO_ERROR: Int = 7
private const val OPT_SO_TYPE: Int = 8
private const val OPT_SO_ACCEPTCONN: Int = 9
private const val OPT_SO_OOBINLINE: Int = 10
private const val OPT_IPPROTO_IP: Int = 11
private const val OPT_IPPROTO_IPV6: Int = 12
private const val OPT_IPPROTO_TCP: Int = 13
private const val OPT_TCP_NODELAY: Int = 14
private const val OPT_IP_TTL: Int = 15
private const val OPT_IP_TOS: Int = 16
private const val OPT_IP_HDRINCL: Int = 17
private const val OPT_IP_MULTICAST_LOOP: Int = 18
private const val OPT_IP_MULTICAST_TTL: Int = 19
private const val OPT_IPV6_V6ONLY: Int = 20
private const val OPT_IPV6_MULTICAST_LOOP: Int = 21
private const val OPT_IPV6_MULTICAST_HOPS: Int = 22
private const val OPT_IPV6_UNICAST_HOPS: Int = 23
private const val OPT_IPV6_HDRINCL: Int = 24

private const val WSAEWOULDBLOCK: Int = 10035
private const val POSIX_EAGAIN: Int = 11
private const val DARWIN_EAGAIN: Int = 35
private const val DARWIN_EINPROGRESS: Int = 36

internal actual class SysSocket internal constructor(
    private var fd: Int?,
) {
    actual val raw: Int
        get() {
            val current = fd
            return current ?: throw IllegalStateException("Socket is closed")
        }

    private fun lastOsError(operation: String): Throwable {
        val err = Socket2Jni.getErrno()
        val detail = Socket2Jni.strerror(err)
        return RuntimeException("$operation failed (errno=$err): $detail")
    }

    private fun decodeAddr(
        meta: IntArray,
        pad: ByteArray,
    ): SockAddr =
        SockAddr(
            SockaddrStorage(
                ssFamily = meta[0].toUShort(),
                ssPad2 = pad,
            ),
            meta[1].coerceAtLeast(0).toUInt(),
        )

    private fun getIntOpt(
        levelId: Int,
        optId: Int,
        label: String,
    ): Result<Int> {
        val level = Socket2Jni.optConst(levelId)
        val opt = Socket2Jni.optConst(optId)
        if (level < 0 || opt < 0) {
            return Result.failure(UnsupportedOperationException("$label not supported on host"))
        }
        val out = IntArray(1)
        val rc = Socket2Jni.getsockoptInt(raw, level, opt, out)
        return if (rc == 0) Result.success(out[0]) else Result.failure(lastOsError(label))
    }

    private fun setIntOpt(
        levelId: Int,
        optId: Int,
        value: Int,
        label: String,
    ): Result<Unit> {
        val level = Socket2Jni.optConst(levelId)
        val opt = Socket2Jni.optConst(optId)
        if (level < 0 || opt < 0) {
            return Result.failure(UnsupportedOperationException("$label not supported on host"))
        }
        val rc = Socket2Jni.setsockoptInt(raw, level, opt, value)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError(label))
    }

    actual fun bind(address: SockAddr): Result<Unit> {
        val rc =
            Socket2Jni.bind(
                raw,
                address.storage.ssFamily.toInt(),
                address.storage.ssPad2,
                address.len().toInt(),
            )
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("bind"))
    }

    actual fun connect(address: SockAddr): Result<Unit> {
        val rc =
            Socket2Jni.connect(
                raw,
                address.storage.ssFamily.toInt(),
                address.storage.ssPad2,
                address.len().toInt(),
            )
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("connect"))
    }

    actual fun connectTimeout(
        address: SockAddr,
        timeout: Duration,
    ): Result<Unit> {
        if (timeout <= Duration.ZERO) {
            return Result.failure(IllegalArgumentException("connectTimeout duration must be positive"))
        }
        val wasNonblocking = nonblocking().getOrDefault(false)
        if (!wasNonblocking) {
            setNonblocking(true).getOrElse { return Result.failure(it) }
        }
        val rc =
            Socket2Jni.connect(
                raw,
                address.storage.ssFamily.toInt(),
                address.storage.ssPad2,
                address.len().toInt(),
            )
        if (rc == 0) {
            if (!wasNonblocking) setNonblocking(false)
            return Result.success(Unit)
        }
        val err = Socket2Jni.getErrno()
        val inProgress =
            err == EINPROGRESS ||
                err == DARWIN_EINPROGRESS ||
                err == POSIX_EAGAIN ||
                err == DARWIN_EAGAIN ||
                err == WSAEWOULDBLOCK
        if (!inProgress) {
            if (!wasNonblocking) setNonblocking(false)
            return Result.failure(lastOsError("connect"))
        }
        val timeoutMs = timeout.inWholeMilliseconds.coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
        val pollRc = Socket2Jni.pollConnect(raw, timeoutMs)
        if (!wasNonblocking) {
            setNonblocking(false)
        }
        return when {
            pollRc > 0 -> Result.success(Unit)
            pollRc == 0 -> Result.failure(RuntimeException("connectTimeout timed out after $timeout"))
            else -> Result.failure(lastOsError("connectTimeout"))
        }
    }

    actual fun listen(backlog: Int): Result<Unit> {
        val rc = Socket2Jni.listen(raw, backlog)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("listen"))
    }

    actual fun accept(setCommonFlags: Boolean): Result<Pair<SysSocket, SockAddr>> {
        val meta = IntArray(2)
        val pad = ByteArray(118)
        val nfd = Socket2Jni.accept(raw, meta, pad, if (setCommonFlags) 1 else 0)
        return if (nfd >= 0) {
            Result.success(Pair(SysSocket(nfd), decodeAddr(meta, pad)))
        } else {
            Result.failure(lastOsError("accept"))
        }
    }

    actual fun localAddr(): Result<SockAddr> {
        val meta = IntArray(2)
        val pad = ByteArray(118)
        val rc = Socket2Jni.getsockname(raw, meta, pad)
        return if (rc == 0) Result.success(decodeAddr(meta, pad)) else Result.failure(lastOsError("getsockname"))
    }

    actual fun peerAddr(): Result<SockAddr> {
        val meta = IntArray(2)
        val pad = ByteArray(118)
        val rc = Socket2Jni.getpeername(raw, meta, pad)
        return if (rc == 0) Result.success(decodeAddr(meta, pad)) else Result.failure(lastOsError("getpeername"))
    }

    actual fun domain(): Result<Domain> {
        val d = Socket2Jni.getDomain(raw)
        return if (d >= 0) Result.success(Domain(d)) else Result.failure(lastOsError("domain"))
    }

    actual fun protocol(): Result<SocketProtocol?> {
        val p = Socket2Jni.getProtocol(raw)
        return when {
            p < 0 -> Result.failure(lastOsError("protocol"))
            p == 0 -> Result.success(null)
            else -> Result.success(SocketProtocol(p))
        }
    }

    actual fun type(): Result<SocketType> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_TYPE, "SO_TYPE").map { SocketType(it) }

    actual fun isListener(): Result<Boolean> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_ACCEPTCONN, "SO_ACCEPTCONN").map { it != 0 }

    actual fun tryClone(): Result<SysSocket> {
        val cloned = Socket2Jni.tryClone(raw)
        return if (cloned >= 0) Result.success(SysSocket(cloned)) else Result.failure(lastOsError("tryClone"))
    }

    actual fun setNonblocking(nonblocking: Boolean): Result<Unit> {
        val rc = Socket2Jni.setNonblocking(raw, if (nonblocking) 1 else 0)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("setNonblocking"))
    }

    actual fun nonblocking(): Result<Boolean> {
        val rc = Socket2Jni.getNonblocking(raw)
        return if (rc >= 0) Result.success(rc != 0) else Result.failure(lastOsError("nonblocking"))
    }

    actual fun setCloexec(cloexec: Boolean): Result<Unit> {
        val rc = Socket2Jni.setCloexec(raw, if (cloexec) 1 else 0)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("setCloexec"))
    }

    actual fun cloexec(): Result<Boolean> {
        val rc = Socket2Jni.getCloexec(raw)
        return if (rc >= 0) Result.success(rc != 0) else Result.failure(lastOsError("cloexec"))
    }

    actual fun setNosigpipe(nosigpipe: Boolean): Result<Unit> {
        val rc = Socket2Jni.setNosigpipe(raw, if (nosigpipe) 1 else 0)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("setNosigpipe"))
    }

    actual fun nosigpipe(): Result<Boolean> {
        val rc = Socket2Jni.getNosigpipe(raw)
        return if (rc >= 0) Result.success(rc != 0) else Result.failure(lastOsError("nosigpipe"))
    }

    actual fun shutdown(how: Shutdown): Result<Unit> {
        val which =
            when (how) {
                Shutdown.Read -> 0
                Shutdown.Write -> 1
                Shutdown.Both -> 2
            }
        val rc = Socket2Jni.shutdown(raw, which)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("shutdown"))
    }

    actual fun recv(
        buffer: ByteArray,
        flags: Int,
    ): Result<Int> {
        val n = Socket2Jni.recv(raw, buffer, flags)
        return if (n >= 0) Result.success(n) else Result.failure(lastOsError("recv"))
    }

    actual fun recvFrom(
        buffer: ByteArray,
        flags: Int,
    ): Result<Pair<Int, SockAddr>> {
        val meta = IntArray(2)
        val pad = ByteArray(118)
        val n = Socket2Jni.recvfrom(raw, buffer, flags, meta, pad)
        return if (n >= 0) {
            Result.success(Pair(n, decodeAddr(meta, pad)))
        } else {
            Result.failure(lastOsError("recvFrom"))
        }
    }

    actual fun recvmsg(
        buffer: ByteArray,
        wantAddress: Boolean,
        controlOut: ByteArray?,
        flags: Int,
    ): Result<RecvMsgOutcome> {
        val meta = IntArray(4)
        val pad = if (wantAddress) ByteArray(118) else null
        val n = Socket2Jni.recvmsg(raw, buffer, if (wantAddress) 1 else 0, meta, pad, controlOut, flags)
        if (n < 0) {
            return Result.failure(lastOsError("recvmsg"))
        }
        val addr = if (wantAddress && pad != null) decodeAddr(meta, pad) else null
        return Result.success(
            RecvMsgOutcome(
                bytesRead = n,
                msgFlags = meta[2],
                controlLen = meta[3],
                address = addr,
            ),
        )
    }

    actual fun send(
        buffer: ByteArray,
        flags: Int,
    ): Result<Int> {
        val n = Socket2Jni.send(raw, buffer, flags)
        return if (n >= 0) Result.success(n) else Result.failure(lastOsError("send"))
    }

    actual fun sendTo(
        buffer: ByteArray,
        flags: Int,
        address: SockAddr,
    ): Result<Int> {
        val n =
            Socket2Jni.sendto(
                raw,
                buffer,
                flags,
                address.storage.ssFamily.toInt(),
                address.storage.ssPad2,
                address.len().toInt(),
            )
        return if (n >= 0) Result.success(n) else Result.failure(lastOsError("sendTo"))
    }

    actual fun sendmsg(
        buffer: ByteArray,
        address: SockAddr?,
        control: ByteArray?,
        flags: Int,
    ): Result<Int> {
        val n =
            Socket2Jni.sendmsg(
                raw,
                buffer,
                if (address != null) 1 else 0,
                address?.storage?.ssFamily?.toInt() ?: 0,
                address?.storage?.ssPad2,
                address?.len()?.toInt() ?: 0,
                control,
                flags,
            )
        return if (n >= 0) Result.success(n) else Result.failure(lastOsError("sendmsg"))
    }

    actual fun close(): Result<Unit> {
        val current = fd
        if (current == null) {
            return Result.failure(IllegalStateException("Socket already closed"))
        }
        fd = null
        val rc = Socket2Jni.close(current)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("close"))
    }

    actual fun takeError(): Result<Int?> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_ERROR, "SO_ERROR").map { if (it == 0) null else it }

    actual fun reuseAddress(): Result<Boolean> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_REUSEADDR, "SO_REUSEADDR").map { it != 0 }

    actual fun setReuseAddress(reuse: Boolean): Result<Unit> =
        setIntOpt(OPT_SOL_SOCKET, OPT_SO_REUSEADDR, if (reuse) 1 else 0, "SO_REUSEADDR")

    actual fun reusePort(): Result<Boolean> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_REUSEPORT, "SO_REUSEPORT").map { it != 0 }

    actual fun setReusePort(reuse: Boolean): Result<Unit> =
        setIntOpt(OPT_SOL_SOCKET, OPT_SO_REUSEPORT, if (reuse) 1 else 0, "SO_REUSEPORT")

    actual fun broadcast(): Result<Boolean> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_BROADCAST, "SO_BROADCAST").map { it != 0 }

    actual fun setBroadcast(broadcast: Boolean): Result<Unit> =
        setIntOpt(OPT_SOL_SOCKET, OPT_SO_BROADCAST, if (broadcast) 1 else 0, "SO_BROADCAST")

    actual fun keepalive(): Result<Boolean> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_KEEPALIVE, "SO_KEEPALIVE").map { it != 0 }

    actual fun setKeepalive(keepalive: Boolean): Result<Unit> =
        setIntOpt(OPT_SOL_SOCKET, OPT_SO_KEEPALIVE, if (keepalive) 1 else 0, "SO_KEEPALIVE")

    actual fun linger(): Result<Duration?> {
        val pair = IntArray(2)
        val rc = Socket2Jni.getLinger(raw, pair)
        return if (rc == 0) Result.success(fromLinger(pair[0], pair[1])) else Result.failure(lastOsError("linger"))
    }

    actual fun setLinger(linger: Duration?): Result<Unit> {
        val (onoff, secs) = intoLinger(linger)
        val rc = Socket2Jni.setLinger(raw, onoff, secs)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("setLinger"))
    }

    actual fun outOfBandInline(): Result<Boolean> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_OOBINLINE, "SO_OOBINLINE").map { it != 0 }

    actual fun setOutOfBandInline(oobInline: Boolean): Result<Unit> =
        setIntOpt(OPT_SOL_SOCKET, OPT_SO_OOBINLINE, if (oobInline) 1 else 0, "SO_OOBINLINE")

    actual fun sendBufferSize(): Result<Int> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_SNDBUF, "SO_SNDBUF")

    actual fun setSendBufferSize(size: Int): Result<Unit> =
        setIntOpt(OPT_SOL_SOCKET, OPT_SO_SNDBUF, size, "SO_SNDBUF")

    actual fun recvBufferSize(): Result<Int> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_RCVBUF, "SO_RCVBUF")

    actual fun setRecvBufferSize(size: Int): Result<Unit> =
        setIntOpt(OPT_SOL_SOCKET, OPT_SO_RCVBUF, size, "SO_RCVBUF")

    actual fun readTimeout(): Result<Duration?> {
        val out = LongArray(1)
        val rc = Socket2Jni.getTimeout(raw, 0, out)
        return if (rc == 0) {
            Result.success(if (out[0] <= 0L) null else out[0].microseconds)
        } else {
            Result.failure(lastOsError("readTimeout"))
        }
    }

    actual fun setReadTimeout(duration: Duration?): Result<Unit> {
        if (duration != null && duration == Duration.ZERO) {
            return Result.failure(IllegalArgumentException("readTimeout cannot be zero"))
        }
        val micros = duration?.inWholeMicroseconds?.coerceAtLeast(1L) ?: 0L
        val rc = Socket2Jni.setTimeout(raw, 0, micros)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("setReadTimeout"))
    }

    actual fun writeTimeout(): Result<Duration?> {
        val out = LongArray(1)
        val rc = Socket2Jni.getTimeout(raw, 1, out)
        return if (rc == 0) {
            Result.success(if (out[0] <= 0L) null else out[0].microseconds)
        } else {
            Result.failure(lastOsError("writeTimeout"))
        }
    }

    actual fun setWriteTimeout(duration: Duration?): Result<Unit> {
        if (duration != null && duration == Duration.ZERO) {
            return Result.failure(IllegalArgumentException("writeTimeout cannot be zero"))
        }
        val micros = duration?.inWholeMicroseconds?.coerceAtLeast(1L) ?: 0L
        val rc = Socket2Jni.setTimeout(raw, 1, micros)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("setWriteTimeout"))
    }

    actual fun nodelay(): Result<Boolean> =
        getIntOpt(OPT_IPPROTO_TCP, OPT_TCP_NODELAY, "TCP_NODELAY").map { it != 0 }

    actual fun setNodelay(nodelay: Boolean): Result<Unit> =
        setIntOpt(OPT_IPPROTO_TCP, OPT_TCP_NODELAY, if (nodelay) 1 else 0, "TCP_NODELAY")

    actual fun ttl(): Result<UInt> =
        getIntOpt(OPT_IPPROTO_IP, OPT_IP_TTL, "IP_TTL").map { it.toUInt() }

    actual fun setTtl(ttl: UInt): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IP, OPT_IP_TTL, ttl.toInt(), "IP_TTL")

    actual fun tosV4(): Result<UInt> =
        getIntOpt(OPT_IPPROTO_IP, OPT_IP_TOS, "IP_TOS").map { it.toUInt() }

    actual fun setTosV4(tos: UInt): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IP, OPT_IP_TOS, tos.toInt(), "IP_TOS")

    actual fun headerIncludedV4(): Result<Boolean> =
        getIntOpt(OPT_IPPROTO_IP, OPT_IP_HDRINCL, "IP_HDRINCL").map { it != 0 }

    actual fun setHeaderIncludedV4(included: Boolean): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IP, OPT_IP_HDRINCL, if (included) 1 else 0, "IP_HDRINCL")

    actual fun multicastLoopV4(): Result<Boolean> =
        getIntOpt(OPT_IPPROTO_IP, OPT_IP_MULTICAST_LOOP, "IP_MULTICAST_LOOP").map { it != 0 }

    actual fun setMulticastLoopV4(loopV4: Boolean): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IP, OPT_IP_MULTICAST_LOOP, if (loopV4) 1 else 0, "IP_MULTICAST_LOOP")

    actual fun multicastTtlV4(): Result<UInt> =
        getIntOpt(OPT_IPPROTO_IP, OPT_IP_MULTICAST_TTL, "IP_MULTICAST_TTL").map { it.toUInt() }

    actual fun setMulticastTtlV4(ttl: UInt): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IP, OPT_IP_MULTICAST_TTL, ttl.toInt(), "IP_MULTICAST_TTL")

    actual fun joinMulticastV4(
        multiaddr: String,
        iface: InterfaceIndexOrAddress,
    ): Result<Unit> {
        val rc =
            when (iface) {
                is InterfaceIndexOrAddress.Address ->
                    Socket2Jni.multicastV4(raw, 1, multiaddr, iface.address, 0, 0)
                is InterfaceIndexOrAddress.Index ->
                    Socket2Jni.multicastV4(raw, 1, multiaddr, null, iface.index.toInt(), 1)
            }
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("joinMulticastV4"))
    }

    actual fun leaveMulticastV4(
        multiaddr: String,
        iface: InterfaceIndexOrAddress,
    ): Result<Unit> {
        val rc =
            when (iface) {
                is InterfaceIndexOrAddress.Address ->
                    Socket2Jni.multicastV4(raw, 0, multiaddr, iface.address, 0, 0)
                is InterfaceIndexOrAddress.Index ->
                    Socket2Jni.multicastV4(raw, 0, multiaddr, null, iface.index.toInt(), 1)
            }
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("leaveMulticastV4"))
    }

    actual fun onlyV6(): Result<Boolean> =
        getIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_V6ONLY, "IPV6_V6ONLY").map { it != 0 }

    actual fun setOnlyV6(onlyV6: Boolean): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_V6ONLY, if (onlyV6) 1 else 0, "IPV6_V6ONLY")

    actual fun headerIncludedV6(): Result<Boolean> =
        getIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_HDRINCL, "IPV6_HDRINCL").map { it != 0 }

    actual fun setHeaderIncludedV6(included: Boolean): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_HDRINCL, if (included) 1 else 0, "IPV6_HDRINCL")

    actual fun multicastLoopV6(): Result<Boolean> =
        getIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_MULTICAST_LOOP, "IPV6_MULTICAST_LOOP").map { it != 0 }

    actual fun setMulticastLoopV6(loopV6: Boolean): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_MULTICAST_LOOP, if (loopV6) 1 else 0, "IPV6_MULTICAST_LOOP")

    actual fun multicastHopsV6(): Result<UInt> =
        getIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_MULTICAST_HOPS, "IPV6_MULTICAST_HOPS").map { it.toUInt() }

    actual fun setMulticastHopsV6(hops: UInt): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_MULTICAST_HOPS, hops.toInt(), "IPV6_MULTICAST_HOPS")

    actual fun unicastHopsV6(): Result<UInt> =
        getIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_UNICAST_HOPS, "IPV6_UNICAST_HOPS").map { it.toUInt() }

    actual fun setUnicastHopsV6(hops: UInt): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_UNICAST_HOPS, hops.toInt(), "IPV6_UNICAST_HOPS")

    actual fun joinMulticastV6(
        multiaddr: String,
        iface: UInt,
    ): Result<Unit> {
        val rc = Socket2Jni.multicastV6(raw, 1, multiaddr, iface.toInt())
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("joinMulticastV6"))
    }

    actual fun leaveMulticastV6(
        multiaddr: String,
        iface: UInt,
    ): Result<Unit> {
        val rc = Socket2Jni.multicastV6(raw, 0, multiaddr, iface.toInt())
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("leaveMulticastV6"))
    }

    actual fun tcpKeepaliveTime(): Result<Duration> {
        val v = Socket2Jni.getTcpKeepaliveInfo(raw, 0)
        return if (v >= 0) Result.success(v.toLong().seconds) else Result.failure(lastOsError("tcpKeepaliveTime"))
    }

    actual fun tcpKeepaliveInterval(): Result<Duration> {
        val v = Socket2Jni.getTcpKeepaliveInfo(raw, 1)
        return if (v >= 0) Result.success(v.toLong().seconds) else Result.failure(lastOsError("tcpKeepaliveInterval"))
    }

    actual fun tcpKeepaliveRetries(): Result<UInt> {
        val v = Socket2Jni.getTcpKeepaliveInfo(raw, 2)
        return if (v >= 0) Result.success(v.toUInt()) else Result.failure(lastOsError("tcpKeepaliveRetries"))
    }

    actual fun setTcpKeepalive(params: TcpKeepalive): Result<Unit> {
        val timeMs = params.time?.inWholeMilliseconds ?: -1L
        val intervalMs = params.interval?.inWholeMilliseconds ?: -1L
        val retries = params.retries?.toInt() ?: -1
        val rc = Socket2Jni.setTcpKeepaliveParams(raw, timeMs, intervalMs, retries)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("setTcpKeepalive"))
    }

    actual companion object {
        actual fun fromRaw(raw: Int): SysSocket = SysSocket(raw)

        actual fun new(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol?,
            setCommonFlags: Boolean,
        ): Result<SysSocket> {
            val created =
                Socket2Jni.socket(
                    domain.value,
                    type.value,
                    protocol?.value ?: 0,
                    if (setCommonFlags) 1 else 0,
                )
            return if (created >= 0) {
                Result.success(SysSocket(created))
            } else {
                val err = Socket2Jni.getErrno()
                Result.failure(RuntimeException("socket failed (errno=$err): ${Socket2Jni.strerror(err)}"))
            }
        }

        actual fun pair(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol?,
            setCommonFlags: Boolean,
        ): Result<Pair<SysSocket, SysSocket>> {
            val outPair = IntArray(2)
            val rc =
                Socket2Jni.socketpair(
                    domain.value,
                    type.value,
                    protocol?.value ?: 0,
                    outPair,
                    if (setCommonFlags) 1 else 0,
                )
            return if (rc == 0) {
                Result.success(Pair(SysSocket(outPair[0]), SysSocket(outPair[1])))
            } else {
                val err = Socket2Jni.getErrno()
                Result.failure(RuntimeException("socketpair failed (errno=$err): ${Socket2Jni.strerror(err)}"))
            }
        }

        actual fun tempSocketPath(fileName: String): String {
            val os = System.getProperty("os.name", "").lowercase()
            if (os.contains("linux") && !os.contains("android")) {
                return "\u0000$fileName"
            }
            val dir = System.getProperty("java.io.tmpdir")?.trimEnd('/', '\\') ?: "."
            return "$dir/$fileName"
        }

        actual fun unlinkPath(path: String) {
            if (path.isNotEmpty() && path[0] != '\u0000') {
                Socket2Jni.unlink(path)
            }
        }
    }
}
