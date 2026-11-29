package io.github.kotlinmania.socket2.sys

import io.github.kotlinmania.libc.unix.linuxlike.SockaddrStorage
import io.github.kotlinmania.socket2.Domain
import io.github.kotlinmania.socket2.InterfaceIndexOrAddress
import io.github.kotlinmania.socket2.Shutdown
import io.github.kotlinmania.socket2.SockAddr
import io.github.kotlinmania.socket2.SocketProtocol
import io.github.kotlinmania.socket2.SocketType
import io.github.kotlinmania.socket2.TcpKeepalive
import io.github.kotlinmania.socket2.fromLinger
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

internal external interface Socket2NativeBindings {
    fun socket(
        domain: Int,
        type: Int,
        protocol: Int,
        setCommonFlags: Int,
    ): Int

    fun socketpair(
        domain: Int,
        type: Int,
        protocol: Int,
        setCommonFlags: Int,
    ): dynamic

    fun bind(
        fd: Int,
        address: dynamic,
    )

    fun connect(
        fd: Int,
        address: dynamic,
    )

    fun pollConnect(
        fd: Int,
        timeoutMs: Int,
    )

    fun listen(
        fd: Int,
        backlog: Int,
    )

    fun accept(
        fd: Int,
        setCommonFlags: Int,
    ): dynamic

    fun getsockname(fd: Int): dynamic

    fun getpeername(fd: Int): dynamic

    fun tryClone(fd: Int): Int

    fun setNonblocking(
        fd: Int,
        nonblocking: Int,
    )

    fun getNonblocking(fd: Int): Boolean

    fun setCloexec(
        fd: Int,
        cloexec: Int,
    )

    fun getCloexec(fd: Int): Boolean

    fun setNosigpipe(
        fd: Int,
        nosigpipe: Int,
    )

    fun getNosigpipe(fd: Int): Boolean

    fun getDomain(fd: Int): Int

    fun getProtocol(fd: Int): Int

    fun getsockoptInt(
        fd: Int,
        level: Int,
        optname: Int,
    ): Int

    fun setsockoptInt(
        fd: Int,
        level: Int,
        optname: Int,
        value: Int,
    )

    fun getLinger(fd: Int): dynamic

    fun setLinger(
        fd: Int,
        hasLinger: Int,
        secs: Int,
    )

    fun getTimeout(
        fd: Int,
        isWrite: Int,
    ): Double

    fun setTimeout(
        fd: Int,
        isWrite: Int,
        micros: Double,
    )

    fun setTcpKeepaliveParams(
        fd: Int,
        timeMs: Double,
        intervalMs: Double,
        retries: Int,
    )

    fun getTcpKeepaliveInfo(
        fd: Int,
        which: Int,
    ): Int

    fun multicastV4(
        fd: Int,
        join: Int,
        multiaddr: String,
        ifaceAddr: String?,
        ifaceIndex: Int,
        useIndex: Int,
    )

    fun multicastV6(
        fd: Int,
        join: Int,
        multiaddr: String,
        ifaceIndex: Int,
    )

    fun shutdown(
        fd: Int,
        how: Int,
    )

    fun close(fd: Int)

    fun recv(
        fd: Int,
        len: Int,
        flags: Int,
    ): dynamic

    fun recvfrom(
        fd: Int,
        len: Int,
        flags: Int,
    ): dynamic

    fun send(
        fd: Int,
        buffer: dynamic,
        flags: Int,
    ): Int

    fun sendto(
        fd: Int,
        buffer: dynamic,
        flags: Int,
        address: dynamic,
    ): Int

    fun sendmsg(
        fd: Int,
        buffer: dynamic,
        address: dynamic,
        control: dynamic,
        flags: Int,
    ): Int

    fun recvmsg(
        fd: Int,
        len: Int,
        wantAddr: Boolean,
        controlLen: Int,
        flags: Int,
    ): dynamic

    fun optConst(id: Int): Int
}

private fun loadSocket2Native(): Socket2NativeBindings =
    js(
        """
        (function() {
            if (globalThis.__kotlinmania_socket2_native) return globalThis.__kotlinmania_socket2_native;
            var proc = globalThis.process;
            if (!proc || typeof proc.getBuiltinModule !== "function") {
                throw new Error("socket2 N-API bindings require a Node.js runtime (browser JS cannot open raw OS sockets)");
            }
            var modMod = proc.getBuiltinModule("module");
            var path = proc.getBuiltinModule("path");
            var req = modMod.createRequire(path.join(proc.cwd(), "__socket2_loader__.cjs"));
            var candidates = [
                "@kotlinmania/socket2-native-bindings",
                path.resolve(proc.cwd(), "src/js/node-socket2/dist"),
                path.resolve(proc.cwd(), "build/js/node_modules/@kotlinmania/socket2-native-bindings")
            ];
            var lastErr = null;
            for (var i = 0; i < candidates.length; i++) {
                try {
                    var loaded = req(candidates[i]);
                    globalThis.__kotlinmania_socket2_native = loaded;
                    return loaded;
                } catch (e) {
                    lastErr = e;
                }
            }
            throw lastErr || new Error("Failed to load @kotlinmania/socket2-native-bindings");
        })()
        """,
    ).unsafeCast<Socket2NativeBindings>()

internal val Socket2Native: Socket2NativeBindings by lazy { loadSocket2Native() }

private fun byteArrayToJsUint8(bytes: ByteArray): dynamic {
    val u8: dynamic = js("new Uint8Array(bytes.length)")
    for (i in bytes.indices) {
        u8[i] = bytes[i].toInt() and 0xFF
    }
    return u8
}

private fun copyJsUint8Into(
    jsBuf: dynamic,
    dest: ByteArray,
): Int {
    val available = (jsBuf.length as Number).toInt()
    val count = minOf(available, dest.size)
    for (i in 0 until count) {
        dest[i] = (jsBuf[i] as Number).toInt().toByte()
    }
    return count
}

internal actual class SysSocket internal constructor(
    private var fd: Int?,
) {
    actual val raw: Int
        get() {
            val current = fd
            return current ?: throw IllegalStateException("Socket is closed")
        }

    private fun encodeAddr(address: SockAddr): dynamic {
        val obj: dynamic = js("({})")
        obj.family = address.storage.ssFamily.toInt()
        obj.len = address.len().toInt()
        obj.pad = byteArrayToJsUint8(address.storage.ssPad2)
        return obj
    }

    private fun decodeAddr(jsAddr: dynamic): SockAddr {
        val fam = (jsAddr.family as Number).toInt().toUShort()
        val addrLen = (jsAddr.len as Number).toInt().coerceAtLeast(0).toUInt()
        val pad = ByteArray(118)
        if (jsAddr.pad != null) {
            copyJsUint8Into(jsAddr.pad, pad)
        }
        return SockAddr(SockaddrStorage(ssFamily = fam, ssPad2 = pad), addrLen)
    }

    private fun getIntOpt(
        levelId: Int,
        optId: Int,
    ): Result<Int> =
        runCatching {
            val level = Socket2Native.optConst(levelId)
            val opt = Socket2Native.optConst(optId)
            Socket2Native.getsockoptInt(raw, level, opt)
        }

    private fun setIntOpt(
        levelId: Int,
        optId: Int,
        value: Int,
    ): Result<Unit> =
        runCatching {
            val level = Socket2Native.optConst(levelId)
            val opt = Socket2Native.optConst(optId)
            Socket2Native.setsockoptInt(raw, level, opt, value)
        }

    actual fun bind(address: SockAddr): Result<Unit> =
        runCatching { Socket2Native.bind(raw, encodeAddr(address)) }

    actual fun connect(address: SockAddr): Result<Unit> =
        runCatching { Socket2Native.connect(raw, encodeAddr(address)) }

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
        val immediate = runCatching { Socket2Native.connect(raw, encodeAddr(address)) }
        if (immediate.isSuccess) {
            if (!wasNonblocking) setNonblocking(false)
            return Result.success(Unit)
        }
        val timeoutMs = timeout.inWholeMilliseconds.coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
        val polled = runCatching { Socket2Native.pollConnect(raw, timeoutMs) }
        if (!wasNonblocking) setNonblocking(false)
        return polled
    }

    actual fun listen(backlog: Int): Result<Unit> =
        runCatching { Socket2Native.listen(raw, backlog) }

    actual fun accept(setCommonFlags: Boolean): Result<Pair<SysSocket, SockAddr>> =
        runCatching {
            val res = Socket2Native.accept(raw, if (setCommonFlags) 1 else 0)
            Pair(SysSocket((res.fd as Number).toInt()), decodeAddr(res.address))
        }

    actual fun localAddr(): Result<SockAddr> =
        runCatching { decodeAddr(Socket2Native.getsockname(raw)) }

    actual fun peerAddr(): Result<SockAddr> =
        runCatching { decodeAddr(Socket2Native.getpeername(raw)) }

    actual fun domain(): Result<Domain> =
        runCatching { Domain(Socket2Native.getDomain(raw)) }

    actual fun protocol(): Result<SocketProtocol?> =
        runCatching {
            val p = Socket2Native.getProtocol(raw)
            if (p == 0) null else SocketProtocol(p)
        }

    actual fun type(): Result<SocketType> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_TYPE).map { SocketType(it) }

    actual fun isListener(): Result<Boolean> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_ACCEPTCONN).map { it != 0 }

    actual fun tryClone(): Result<SysSocket> =
        runCatching { SysSocket(Socket2Native.tryClone(raw)) }

    actual fun setNonblocking(nonblocking: Boolean): Result<Unit> =
        runCatching { Socket2Native.setNonblocking(raw, if (nonblocking) 1 else 0) }

    actual fun nonblocking(): Result<Boolean> =
        runCatching { Socket2Native.getNonblocking(raw) }

    actual fun setCloexec(cloexec: Boolean): Result<Unit> =
        runCatching { Socket2Native.setCloexec(raw, if (cloexec) 1 else 0) }

    actual fun cloexec(): Result<Boolean> =
        runCatching { Socket2Native.getCloexec(raw) }

    actual fun setNosigpipe(nosigpipe: Boolean): Result<Unit> =
        runCatching { Socket2Native.setNosigpipe(raw, if (nosigpipe) 1 else 0) }

    actual fun nosigpipe(): Result<Boolean> =
        runCatching { Socket2Native.getNosigpipe(raw) }

    actual fun shutdown(how: Shutdown): Result<Unit> =
        runCatching {
            val howIdx =
                when (how) {
                    Shutdown.Read -> 0
                    Shutdown.Write -> 1
                    Shutdown.Both -> 2
                }
            Socket2Native.shutdown(raw, howIdx)
        }

    actual fun recv(
        buffer: ByteArray,
        flags: Int,
    ): Result<Int> =
        runCatching {
            val out = Socket2Native.recv(raw, buffer.size, flags)
            copyJsUint8Into(out, buffer)
        }

    actual fun recvFrom(
        buffer: ByteArray,
        flags: Int,
    ): Result<Pair<Int, SockAddr>> =
        runCatching {
            val res = Socket2Native.recvfrom(raw, buffer.size, flags)
            val count = copyJsUint8Into(res.data, buffer)
            Pair(count, decodeAddr(res.address))
        }

    actual fun recvmsg(
        buffer: ByteArray,
        wantAddress: Boolean,
        controlOut: ByteArray?,
        flags: Int,
    ): Result<RecvMsgOutcome> =
        runCatching {
            val res = Socket2Native.recvmsg(raw, buffer.size, wantAddress, controlOut?.size ?: 0, flags)
            copyJsUint8Into(res.data, buffer)
            if (controlOut != null && res.control != null) {
                copyJsUint8Into(res.control, controlOut)
            }
            val addr = if (wantAddress && res.address != null) decodeAddr(res.address) else null
            RecvMsgOutcome(
                bytesRead = (res.bytesRead as Number).toInt(),
                msgFlags = (res.msgFlags as Number).toInt(),
                controlLen = (res.controlLen as Number).toInt(),
                address = addr,
            )
        }

    actual fun send(
        buffer: ByteArray,
        flags: Int,
    ): Result<Int> =
        runCatching { Socket2Native.send(raw, byteArrayToJsUint8(buffer), flags) }

    actual fun sendTo(
        buffer: ByteArray,
        flags: Int,
        address: SockAddr,
    ): Result<Int> =
        runCatching { Socket2Native.sendto(raw, byteArrayToJsUint8(buffer), flags, encodeAddr(address)) }

    actual fun sendmsg(
        buffer: ByteArray,
        address: SockAddr?,
        control: ByteArray?,
        flags: Int,
    ): Result<Int> =
        runCatching {
            val jsAddr = if (address != null) encodeAddr(address) else null
            val jsCtrl = if (control != null) byteArrayToJsUint8(control) else null
            Socket2Native.sendmsg(raw, byteArrayToJsUint8(buffer), jsAddr, jsCtrl, flags)
        }

    actual fun close(): Result<Unit> {
        val current = fd
        if (current == null) {
            return Result.failure(IllegalStateException("Socket already closed"))
        }
        fd = null
        return runCatching { Socket2Native.close(current) }
    }

    actual fun takeError(): Result<Int?> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_ERROR).map { if (it == 0) null else it }

    actual fun reuseAddress(): Result<Boolean> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_REUSEADDR).map { it != 0 }

    actual fun setReuseAddress(reuse: Boolean): Result<Unit> =
        setIntOpt(OPT_SOL_SOCKET, OPT_SO_REUSEADDR, if (reuse) 1 else 0)

    actual fun reusePort(): Result<Boolean> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_REUSEPORT).map { it != 0 }

    actual fun setReusePort(reuse: Boolean): Result<Unit> =
        setIntOpt(OPT_SOL_SOCKET, OPT_SO_REUSEPORT, if (reuse) 1 else 0)

    actual fun broadcast(): Result<Boolean> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_BROADCAST).map { it != 0 }

    actual fun setBroadcast(broadcast: Boolean): Result<Unit> =
        setIntOpt(OPT_SOL_SOCKET, OPT_SO_BROADCAST, if (broadcast) 1 else 0)

    actual fun keepalive(): Result<Boolean> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_KEEPALIVE).map { it != 0 }

    actual fun setKeepalive(keepalive: Boolean): Result<Unit> =
        setIntOpt(OPT_SOL_SOCKET, OPT_SO_KEEPALIVE, if (keepalive) 1 else 0)

    actual fun linger(): Result<Duration?> =
        runCatching {
            val pair = Socket2Native.getLinger(raw)
            fromLinger((pair[0] as Number).toInt(), (pair[1] as Number).toInt())
        }

    actual fun setLinger(linger: Duration?): Result<Unit> =
        runCatching {
            val (onoff, secs) = intoLinger(linger)
            Socket2Native.setLinger(raw, onoff, secs)
        }

    actual fun outOfBandInline(): Result<Boolean> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_OOBINLINE).map { it != 0 }

    actual fun setOutOfBandInline(oobInline: Boolean): Result<Unit> =
        setIntOpt(OPT_SOL_SOCKET, OPT_SO_OOBINLINE, if (oobInline) 1 else 0)

    actual fun sendBufferSize(): Result<Int> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_SNDBUF)

    actual fun setSendBufferSize(size: Int): Result<Unit> =
        setIntOpt(OPT_SOL_SOCKET, OPT_SO_SNDBUF, size)

    actual fun recvBufferSize(): Result<Int> =
        getIntOpt(OPT_SOL_SOCKET, OPT_SO_RCVBUF)

    actual fun setRecvBufferSize(size: Int): Result<Unit> =
        setIntOpt(OPT_SOL_SOCKET, OPT_SO_RCVBUF, size)

    actual fun readTimeout(): Result<Duration?> =
        runCatching {
            val us = Socket2Native.getTimeout(raw, 0).toLong()
            if (us <= 0L) null else us.microseconds
        }

    actual fun setReadTimeout(duration: Duration?): Result<Unit> {
        if (duration != null && duration == Duration.ZERO) {
            return Result.failure(IllegalArgumentException("readTimeout cannot be zero"))
        }
        val us = duration?.inWholeMicroseconds?.coerceAtLeast(1L) ?: 0L
        return runCatching { Socket2Native.setTimeout(raw, 0, us.toDouble()) }
    }

    actual fun writeTimeout(): Result<Duration?> =
        runCatching {
            val us = Socket2Native.getTimeout(raw, 1).toLong()
            if (us <= 0L) null else us.microseconds
        }

    actual fun setWriteTimeout(duration: Duration?): Result<Unit> {
        if (duration != null && duration == Duration.ZERO) {
            return Result.failure(IllegalArgumentException("writeTimeout cannot be zero"))
        }
        val us = duration?.inWholeMicroseconds?.coerceAtLeast(1L) ?: 0L
        return runCatching { Socket2Native.setTimeout(raw, 1, us.toDouble()) }
    }

    actual fun nodelay(): Result<Boolean> =
        getIntOpt(OPT_IPPROTO_TCP, OPT_TCP_NODELAY).map { it != 0 }

    actual fun setNodelay(nodelay: Boolean): Result<Unit> =
        setIntOpt(OPT_IPPROTO_TCP, OPT_TCP_NODELAY, if (nodelay) 1 else 0)

    actual fun ttl(): Result<UInt> =
        getIntOpt(OPT_IPPROTO_IP, OPT_IP_TTL).map { it.toUInt() }

    actual fun setTtl(ttl: UInt): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IP, OPT_IP_TTL, ttl.toInt())

    actual fun tosV4(): Result<UInt> =
        getIntOpt(OPT_IPPROTO_IP, OPT_IP_TOS).map { it.toUInt() }

    actual fun setTosV4(tos: UInt): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IP, OPT_IP_TOS, tos.toInt())

    actual fun headerIncludedV4(): Result<Boolean> =
        getIntOpt(OPT_IPPROTO_IP, OPT_IP_HDRINCL).map { it != 0 }

    actual fun setHeaderIncludedV4(included: Boolean): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IP, OPT_IP_HDRINCL, if (included) 1 else 0)

    actual fun multicastLoopV4(): Result<Boolean> =
        getIntOpt(OPT_IPPROTO_IP, OPT_IP_MULTICAST_LOOP).map { it != 0 }

    actual fun setMulticastLoopV4(loopV4: Boolean): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IP, OPT_IP_MULTICAST_LOOP, if (loopV4) 1 else 0)

    actual fun multicastTtlV4(): Result<UInt> =
        getIntOpt(OPT_IPPROTO_IP, OPT_IP_MULTICAST_TTL).map { it.toUInt() }

    actual fun setMulticastTtlV4(ttl: UInt): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IP, OPT_IP_MULTICAST_TTL, ttl.toInt())

    actual fun joinMulticastV4(
        multiaddr: String,
        iface: InterfaceIndexOrAddress,
    ): Result<Unit> =
        runCatching {
            when (iface) {
                is InterfaceIndexOrAddress.Address -> Socket2Native.multicastV4(raw, 1, multiaddr, iface.address, 0, 0)
                is InterfaceIndexOrAddress.Index -> Socket2Native.multicastV4(raw, 1, multiaddr, null, iface.index.toInt(), 1)
            }
        }

    actual fun leaveMulticastV4(
        multiaddr: String,
        iface: InterfaceIndexOrAddress,
    ): Result<Unit> =
        runCatching {
            when (iface) {
                is InterfaceIndexOrAddress.Address -> Socket2Native.multicastV4(raw, 0, multiaddr, iface.address, 0, 0)
                is InterfaceIndexOrAddress.Index -> Socket2Native.multicastV4(raw, 0, multiaddr, null, iface.index.toInt(), 1)
            }
        }

    actual fun onlyV6(): Result<Boolean> =
        getIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_V6ONLY).map { it != 0 }

    actual fun setOnlyV6(onlyV6: Boolean): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_V6ONLY, if (onlyV6) 1 else 0)

    actual fun headerIncludedV6(): Result<Boolean> =
        getIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_HDRINCL).map { it != 0 }

    actual fun setHeaderIncludedV6(included: Boolean): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_HDRINCL, if (included) 1 else 0)

    actual fun multicastLoopV6(): Result<Boolean> =
        getIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_MULTICAST_LOOP).map { it != 0 }

    actual fun setMulticastLoopV6(loopV6: Boolean): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_MULTICAST_LOOP, if (loopV6) 1 else 0)

    actual fun multicastHopsV6(): Result<UInt> =
        getIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_MULTICAST_HOPS).map { it.toUInt() }

    actual fun setMulticastHopsV6(hops: UInt): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_MULTICAST_HOPS, hops.toInt())

    actual fun unicastHopsV6(): Result<UInt> =
        getIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_UNICAST_HOPS).map { it.toUInt() }

    actual fun setUnicastHopsV6(hops: UInt): Result<Unit> =
        setIntOpt(OPT_IPPROTO_IPV6, OPT_IPV6_UNICAST_HOPS, hops.toInt())

    actual fun joinMulticastV6(
        multiaddr: String,
        iface: UInt,
    ): Result<Unit> =
        runCatching { Socket2Native.multicastV6(raw, 1, multiaddr, iface.toInt()) }

    actual fun leaveMulticastV6(
        multiaddr: String,
        iface: UInt,
    ): Result<Unit> =
        runCatching { Socket2Native.multicastV6(raw, 0, multiaddr, iface.toInt()) }

    actual fun tcpKeepaliveTime(): Result<Duration> =
        runCatching { Socket2Native.getTcpKeepaliveInfo(raw, 0).toLong().seconds }

    actual fun tcpKeepaliveInterval(): Result<Duration> =
        runCatching { Socket2Native.getTcpKeepaliveInfo(raw, 1).toLong().seconds }

    actual fun tcpKeepaliveRetries(): Result<UInt> =
        runCatching { Socket2Native.getTcpKeepaliveInfo(raw, 2).toUInt() }

    actual fun setTcpKeepalive(params: TcpKeepalive): Result<Unit> =
        runCatching {
            val timeMs = (params.time?.inWholeMilliseconds ?: -1L).toDouble()
            val intervalMs = (params.interval?.inWholeMilliseconds ?: -1L).toDouble()
            val retries = params.retries?.toInt() ?: -1
            Socket2Native.setTcpKeepaliveParams(raw, timeMs, intervalMs, retries)
        }

    actual companion object {
        actual fun fromRaw(raw: Int): SysSocket = SysSocket(raw)

        actual fun new(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol?,
            setCommonFlags: Boolean,
        ): Result<SysSocket> =
            runCatching {
                val created =
                    Socket2Native.socket(
                        domain.value,
                        type.value,
                        protocol?.value ?: 0,
                        if (setCommonFlags) 1 else 0,
                    )
                SysSocket(created)
            }

        actual fun pair(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol?,
            setCommonFlags: Boolean,
        ): Result<Pair<SysSocket, SysSocket>> =
            runCatching {
                val arr =
                    Socket2Native.socketpair(
                        domain.value,
                        type.value,
                        protocol?.value ?: 0,
                        if (setCommonFlags) 1 else 0,
                    )
                Pair(SysSocket((arr[0] as Number).toInt()), SysSocket((arr[1] as Number).toInt()))
            }

        // Hide Node 'os' / 'fs' modules behind Function constructor per AGENTS.md §10 so webpack browser builds remain clean.
        actual fun tempSocketPath(fileName: String): String =
            (
                js(
                    "(function(n){ try { var rq = (new Function('return typeof require === \"function\" ? require : null'))(); if (!rq) return n; if (typeof process !== 'undefined' && process && process.platform === 'linux') return '\\x00' + n; var d = rq('os').tmpdir(); return d.replace(/[\\\\/]+$/, '') + '/' + n; } catch (e) { return n; } })(fileName)",
                ) as String
            )

        actual fun unlinkPath(path: String) {
            js(
                "(function(p){ try { if (!p || p.charCodeAt(0) === 0) return; var rq = (new Function('return typeof require === \"function\" ? require : null'))(); if (rq) rq('fs').unlinkSync(p); } catch (e) {} })(path)",
            )
        }
    }
}
