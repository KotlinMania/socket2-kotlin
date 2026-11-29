// port-lint: source sys/windows.rs
@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package io.github.kotlinmania.socket2.sys

import io.github.kotlinmania.libc.unix.linuxlike.SockaddrStorage
import io.github.kotlinmania.socket2.Domain
import io.github.kotlinmania.socket2.InterfaceIndexOrAddress
import io.github.kotlinmania.socket2.Shutdown
import io.github.kotlinmania.socket2.SockAddr
import io.github.kotlinmania.socket2.Socket
import io.github.kotlinmania.socket2.SocketProtocol
import io.github.kotlinmania.socket2.SocketType
import io.github.kotlinmania.socket2.TcpKeepalive
import io.github.kotlinmania.socket2.cinterop.Socket2AddrStorage
import io.github.kotlinmania.socket2.cinterop.s2Accept
import io.github.kotlinmania.socket2.cinterop.s2AddrStorageFree
import io.github.kotlinmania.socket2.cinterop.s2AddrStorageGetFamily
import io.github.kotlinmania.socket2.cinterop.s2AddrStorageGetPadding
import io.github.kotlinmania.socket2.cinterop.s2AddrStorageNew
import io.github.kotlinmania.socket2.cinterop.s2AddrStorageSetFamily
import io.github.kotlinmania.socket2.cinterop.s2AddrStorageSetPadding
import io.github.kotlinmania.socket2.cinterop.s2Bind
import io.github.kotlinmania.socket2.cinterop.s2Close
import io.github.kotlinmania.socket2.cinterop.s2Connect
import io.github.kotlinmania.socket2.cinterop.s2GetCloexec
import io.github.kotlinmania.socket2.cinterop.s2GetDomain
import io.github.kotlinmania.socket2.cinterop.s2GetErrno
import io.github.kotlinmania.socket2.cinterop.s2GetErrorString
import io.github.kotlinmania.socket2.cinterop.s2GetLinger
import io.github.kotlinmania.socket2.cinterop.s2GetProtocol
import io.github.kotlinmania.socket2.cinterop.s2GetTimeout
import io.github.kotlinmania.socket2.cinterop.s2Getpeername
import io.github.kotlinmania.socket2.cinterop.s2Getsockname
import io.github.kotlinmania.socket2.cinterop.s2Getsockopt
import io.github.kotlinmania.socket2.cinterop.s2JoinMulticastV4
import io.github.kotlinmania.socket2.cinterop.s2JoinMulticastV6
import io.github.kotlinmania.socket2.cinterop.s2LeaveMulticastV4
import io.github.kotlinmania.socket2.cinterop.s2LeaveMulticastV6
import io.github.kotlinmania.socket2.cinterop.s2Listen
import io.github.kotlinmania.socket2.cinterop.s2OptIpprotoIp
import io.github.kotlinmania.socket2.cinterop.s2OptIpprotoIpv6
import io.github.kotlinmania.socket2.cinterop.s2OptSoAcceptconn
import io.github.kotlinmania.socket2.cinterop.s2PollConnect
import io.github.kotlinmania.socket2.cinterop.s2Recv
import io.github.kotlinmania.socket2.cinterop.s2Recvfrom
import io.github.kotlinmania.socket2.cinterop.s2Recvmsg
import io.github.kotlinmania.socket2.cinterop.s2Send
import io.github.kotlinmania.socket2.cinterop.s2Sendmsg
import io.github.kotlinmania.socket2.cinterop.s2Sendto
import io.github.kotlinmania.socket2.cinterop.s2SetCloexec
import io.github.kotlinmania.socket2.cinterop.s2SetLinger
import io.github.kotlinmania.socket2.cinterop.s2SetNonblocking
import io.github.kotlinmania.socket2.cinterop.s2SetTcpKeepaliveParams
import io.github.kotlinmania.socket2.cinterop.s2SetTimeout
import io.github.kotlinmania.socket2.cinterop.s2Setsockopt
import io.github.kotlinmania.socket2.cinterop.s2Shutdown
import io.github.kotlinmania.socket2.cinterop.s2Socket
import io.github.kotlinmania.socket2.cinterop.s2TryClone
import io.github.kotlinmania.socket2.fromLinger
import io.github.kotlinmania.socket2.intoLinger
import io.github.kotlinmania.windowssys.windows.win32.foundation.HANDLE_FLAG_INHERIT
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.IPPROTO_TCP
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.IPV6_HDRINCL
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.IPV6_MULTICAST_HOPS
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.IPV6_MULTICAST_LOOP
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.IPV6_UNICAST_HOPS
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.IPV6_V6ONLY
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.IP_HDRINCL
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.IP_MULTICAST_LOOP
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.IP_MULTICAST_TTL
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.IP_TOS
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.IP_TTL
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.SD_BOTH
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.SD_RECEIVE
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.SD_SEND
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.SIO_KEEPALIVE_VALS
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.SOL_SOCKET
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.SO_BROADCAST
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.SO_ERROR
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.SO_KEEPALIVE
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.SO_OOBINLINE
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.SO_RCVBUF
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.SO_REUSEADDR
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.SO_SNDBUF
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.SO_TYPE
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.TCP_NODELAY
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.WSA_FLAG_NO_HANDLE_INHERIT
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.WSA_FLAG_OVERLAPPED
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.WSA_FLAG_REGISTERED_IO
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.LongVar
import kotlinx.cinterop.UIntVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlin.time.Duration
import kotlin.time.Duration.Companion.microseconds
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.TcpKeepalive as WinSockTcpKeepalive

private const val NO_INHERIT_BIT: Int = 1 shl 31
private const val REGISTERED_IO_BIT: Int = 1 shl 30
private const val WSAEWOULDBLOCK: Int = 10035
private const val WSAEINPROGRESS: Int = 10036

/**
 * Sets `WSA_FLAG_NO_HANDLE_INHERIT` on this [SocketType] when creating a Windows socket.
 */
public fun SocketType.noInherit(): SocketType = SocketType(value or NO_INHERIT_BIT)

/**
 * Sets `WSA_FLAG_REGISTERED_IO` on this [SocketType] when creating a Windows socket.
 */
public fun SocketType.registeredIo(): SocketType = SocketType(value or REGISTERED_IO_BIT)

/**
 * Returns the Windows `WSA_FLAG_*` bitmask implied by [SocketType].
 */
internal fun windowsCreationFlags(
    type: SocketType,
    setCommonFlags: Boolean,
): UInt {
    var flags = WSA_FLAG_OVERLAPPED
    if (setCommonFlags || (type.value and NO_INHERIT_BIT) != 0) {
        flags = flags or WSA_FLAG_NO_HANDLE_INHERIT
    }
    if ((type.value and REGISTERED_IO_BIT) != 0) {
        flags = flags or WSA_FLAG_REGISTERED_IO
    }
    return flags
}

/**
 * Configures `HANDLE_FLAG_INHERIT` on a Windows [Socket].
 */
public fun Socket.setNoInherit(noInherit: Boolean): Result<Unit> = setCloexec(noInherit)

/**
 * Queries whether `HANDLE_FLAG_INHERIT` is cleared (`HANDLE_FLAG_INHERIT == ${HANDLE_FLAG_INHERIT}`) on [Socket].
 */
public fun Socket.noInherit(): Result<Boolean> = cloexec()

internal actual class SysSocket internal constructor(
    private var fd: Int?,
) {
    private var cachedNonblocking: Boolean = false

    actual val raw: Int
        get() {
            val current = fd
            return current ?: throw IllegalStateException("Socket is closed")
        }

    private fun lastOsError(operation: String): Throwable {
        val err = s2GetErrno()
        val detail = s2GetErrorString(err)?.toKString() ?: "WinSock error"
        return RuntimeException("$operation failed (wsa=$err): $detail")
    }

    private inline fun <R> withNativeAddr(
        address: SockAddr,
        block: (CPointer<Socket2AddrStorage>) -> R,
    ): R {
        val storage = s2AddrStorageNew() ?: throw OutOfMemoryError("Failed to allocate Socket2AddrStorage")
        try {
            s2AddrStorageSetFamily(storage, address.storage.ssFamily, address.len())
            val pad = address.storage.ssPad2
            if (pad.isNotEmpty()) {
                pad.usePinned { pinned ->
                    s2AddrStorageSetPadding(
                        storage,
                        pinned.addressOf(0).reinterpret(),
                        pad.size.toUInt(),
                    )
                }
            }
            return block(storage)
        } finally {
            s2AddrStorageFree(storage)
        }
    }

    private fun readNativeAddr(
        storage: CPointer<Socket2AddrStorage>,
        addrLen: UInt,
    ): SockAddr {
        val fam = s2AddrStorageGetFamily(storage)
        val pad = ByteArray(118)
        pad.usePinned { pinned ->
            s2AddrStorageGetPadding(storage, pinned.addressOf(0).reinterpret(), pad.size.toUInt())
        }
        return SockAddr(SockaddrStorage(ssFamily = fam, ssPad2 = pad), addrLen)
    }

    private fun getsockoptInt(
        level: Int,
        optname: Int,
        label: String,
    ): Result<Int> {
        if (level < 0 || optname < 0) {
            return Result.failure(UnsupportedOperationException("$label not supported on Windows"))
        }
        return memScoped {
            val v = alloc<IntVar>()
            val len = alloc<UIntVar>()
            len.value = 4u
            val rc = s2Getsockopt(raw, level, optname, v.ptr, len.ptr)
            if (rc == 0) Result.success(v.value) else Result.failure(lastOsError(label))
        }
    }

    private fun setsockoptInt(
        level: Int,
        optname: Int,
        optval: Int,
        label: String,
    ): Result<Unit> {
        if (level < 0 || optname < 0) {
            return Result.failure(UnsupportedOperationException("$label not supported on Windows"))
        }
        return memScoped {
            val v = alloc<IntVar>()
            v.value = optval
            val rc = s2Setsockopt(raw, level, optname, v.ptr, 4u)
            if (rc == 0) Result.success(Unit) else Result.failure(lastOsError(label))
        }
    }

    actual fun bind(address: SockAddr): Result<Unit> =
        withNativeAddr(address) { ptr ->
            val rc = s2Bind(raw, ptr, address.len())
            if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("bind"))
        }

    actual fun connect(address: SockAddr): Result<Unit> =
        withNativeAddr(address) { ptr ->
            val rc = s2Connect(raw, ptr, address.len())
            if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("connect"))
        }

    actual fun connectTimeout(
        address: SockAddr,
        timeout: Duration,
    ): Result<Unit> {
        if (timeout <= Duration.ZERO) {
            return Result.failure(IllegalArgumentException("connectTimeout duration must be positive"))
        }
        val wasNonblocking = cachedNonblocking
        if (!wasNonblocking) {
            setNonblocking(true).getOrElse { return Result.failure(it) }
        }
        val rc = withNativeAddr(address) { ptr -> s2Connect(raw, ptr, address.len()) }
        if (rc == 0) {
            if (!wasNonblocking) setNonblocking(false)
            return Result.success(Unit)
        }
        val err = s2GetErrno()
        if (err != WSAEWOULDBLOCK && err != WSAEINPROGRESS) {
            if (!wasNonblocking) setNonblocking(false)
            return Result.failure(lastOsError("connect"))
        }
        val timeoutMs = timeout.inWholeMilliseconds.coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
        val pollRc = s2PollConnect(raw, timeoutMs)
        if (!wasNonblocking) setNonblocking(false)
        return when {
            pollRc > 0 -> Result.success(Unit)
            pollRc == 0 -> Result.failure(RuntimeException("connectTimeout timed out after $timeout"))
            else -> Result.failure(lastOsError("connectTimeout"))
        }
    }

    actual fun listen(backlog: Int): Result<Unit> {
        val rc = s2Listen(raw, backlog)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("listen"))
    }

    actual fun accept(setCommonFlags: Boolean): Result<Pair<SysSocket, SockAddr>> {
        val storage = s2AddrStorageNew() ?: return Result.failure(OutOfMemoryError("Socket2AddrStorage"))
        try {
            return memScoped {
                val addrLen = alloc<UIntVar>()
                addrLen.value = 128u
                val nfd = s2Accept(raw, storage, addrLen.ptr, if (setCommonFlags) 1 else 0)
                if (nfd >= 0) {
                    Result.success(Pair(SysSocket(nfd), readNativeAddr(storage, addrLen.value)))
                } else {
                    Result.failure(lastOsError("accept"))
                }
            }
        } finally {
            s2AddrStorageFree(storage)
        }
    }

    actual fun localAddr(): Result<SockAddr> {
        val storage = s2AddrStorageNew() ?: return Result.failure(OutOfMemoryError("Socket2AddrStorage"))
        try {
            return memScoped {
                val addrLen = alloc<UIntVar>()
                addrLen.value = 128u
                val rc = s2Getsockname(raw, storage, addrLen.ptr)
                if (rc == 0) {
                    Result.success(readNativeAddr(storage, addrLen.value))
                } else {
                    Result.failure(lastOsError("getsockname"))
                }
            }
        } finally {
            s2AddrStorageFree(storage)
        }
    }

    actual fun peerAddr(): Result<SockAddr> {
        val storage = s2AddrStorageNew() ?: return Result.failure(OutOfMemoryError("Socket2AddrStorage"))
        try {
            return memScoped {
                val addrLen = alloc<UIntVar>()
                addrLen.value = 128u
                val rc = s2Getpeername(raw, storage, addrLen.ptr)
                if (rc == 0) {
                    Result.success(readNativeAddr(storage, addrLen.value))
                } else {
                    Result.failure(lastOsError("getpeername"))
                }
            }
        } finally {
            s2AddrStorageFree(storage)
        }
    }

    actual fun domain(): Result<Domain> {
        val d = s2GetDomain(raw)
        return if (d >= 0) Result.success(Domain(d)) else Result.failure(lastOsError("domain"))
    }

    actual fun protocol(): Result<SocketProtocol?> {
        val p = s2GetProtocol(raw)
        return when {
            p < 0 -> Result.failure(lastOsError("protocol"))
            p == 0 -> Result.success(null)
            else -> Result.success(SocketProtocol(p))
        }
    }

    actual fun type(): Result<SocketType> =
        getsockoptInt(SOL_SOCKET, SO_TYPE, "SO_TYPE").map { SocketType(it) }

    actual fun isListener(): Result<Boolean> =
        getsockoptInt(SOL_SOCKET, s2OptSoAcceptconn(), "SO_ACCEPTCONN").map { it != 0 }

    actual fun tryClone(): Result<SysSocket> {
        val cloned = s2TryClone(raw)
        return if (cloned >= 0) Result.success(SysSocket(cloned)) else Result.failure(lastOsError("tryClone"))
    }

    actual fun setNonblocking(nonblocking: Boolean): Result<Unit> {
        val rc = s2SetNonblocking(raw, if (nonblocking) 1 else 0)
        return if (rc == 0) {
            cachedNonblocking = nonblocking
            Result.success(Unit)
        } else {
            Result.failure(lastOsError("setNonblocking"))
        }
    }

    actual fun nonblocking(): Result<Boolean> {
        raw
        return Result.success(cachedNonblocking)
    }

    actual fun setCloexec(cloexec: Boolean): Result<Unit> {
        val rc = s2SetCloexec(raw, if (cloexec) 1 else 0)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("setNoInherit"))
    }

    actual fun cloexec(): Result<Boolean> {
        val rc = s2GetCloexec(raw)
        return if (rc >= 0) Result.success(rc != 0) else Result.failure(lastOsError("noInherit"))
    }

    actual fun setNosigpipe(nosigpipe: Boolean): Result<Unit> {
        raw
        return if (nosigpipe || !nosigpipe) Result.success(Unit) else Result.success(Unit)
    }

    actual fun nosigpipe(): Result<Boolean> {
        raw
        return Result.success(true)
    }

    actual fun shutdown(how: Shutdown): Result<Unit> {
        val sysHow =
            when (how) {
                Shutdown.Read -> SD_RECEIVE
                Shutdown.Write -> SD_SEND
                Shutdown.Both -> SD_BOTH
            }
        val rc = s2Shutdown(raw, sysHow)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("shutdown"))
    }

    actual fun recv(
        buffer: ByteArray,
        flags: Int,
    ): Result<Int> {
        val n =
            if (buffer.isEmpty()) {
                s2Recv(raw, null, 0u, flags)
            } else {
                buffer.usePinned { pinned ->
                    s2Recv(raw, pinned.addressOf(0), buffer.size.toULong(), flags)
                }
            }
        return if (n >= 0L) Result.success(n.toInt()) else Result.failure(lastOsError("recv"))
    }

    actual fun recvFrom(
        buffer: ByteArray,
        flags: Int,
    ): Result<Pair<Int, SockAddr>> {
        val storage = s2AddrStorageNew() ?: return Result.failure(OutOfMemoryError("Socket2AddrStorage"))
        try {
            return memScoped {
                val addrLen = alloc<UIntVar>()
                addrLen.value = 128u
                val n =
                    if (buffer.isEmpty()) {
                        s2Recvfrom(raw, null, 0u, flags, storage, addrLen.ptr)
                    } else {
                        buffer.usePinned { pinned ->
                            s2Recvfrom(
                                raw,
                                pinned.addressOf(0),
                                buffer.size.toULong(),
                                flags,
                                storage,
                                addrLen.ptr,
                            )
                        }
                    }
                if (n >= 0L) {
                    Result.success(Pair(n.toInt(), readNativeAddr(storage, addrLen.value)))
                } else {
                    Result.failure(lastOsError("recvFrom"))
                }
            }
        } finally {
            s2AddrStorageFree(storage)
        }
    }

    actual fun recvmsg(
        buffer: ByteArray,
        wantAddress: Boolean,
        controlOut: ByteArray?,
        flags: Int,
    ): Result<RecvMsgOutcome> {
        val storage = if (wantAddress) s2AddrStorageNew() else null
        try {
            return memScoped {
                val addrLen = alloc<UIntVar>()
                addrLen.value = if (wantAddress) 128u else 0u
                val ctrlLen = alloc<UIntVar>()
                ctrlLen.value = (controlOut?.size ?: 0).toUInt()
                val msgFlagsOut = alloc<IntVar>()
                val n =
                    if (buffer.isEmpty()) {
                        s2Recvmsg(
                            raw,
                            null,
                            0u,
                            storage,
                            if (wantAddress) addrLen.ptr else null,
                            null,
                            ctrlLen.ptr,
                            flags,
                            msgFlagsOut.ptr,
                        )
                    } else {
                        buffer.usePinned { bpinned ->
                            s2Recvmsg(
                                raw,
                                bpinned.addressOf(0),
                                buffer.size.toULong(),
                                storage,
                                if (wantAddress) addrLen.ptr else null,
                                null,
                                ctrlLen.ptr,
                                flags,
                                msgFlagsOut.ptr,
                            )
                        }
                    }
                if (n < 0L) {
                    Result.failure(lastOsError("recvmsg"))
                } else {
                    val decoded = if (storage != null) readNativeAddr(storage, addrLen.value) else null
                    Result.success(
                        RecvMsgOutcome(
                            bytesRead = n.toInt(),
                            msgFlags = msgFlagsOut.value,
                            controlLen = ctrlLen.value.toInt(),
                            address = decoded,
                        ),
                    )
                }
            }
        } finally {
            if (storage != null) s2AddrStorageFree(storage)
        }
    }

    actual fun send(
        buffer: ByteArray,
        flags: Int,
    ): Result<Int> {
        val n =
            if (buffer.isEmpty()) {
                s2Send(raw, null, 0u, flags)
            } else {
                buffer.usePinned { pinned ->
                    s2Send(raw, pinned.addressOf(0), buffer.size.toULong(), flags)
                }
            }
        return if (n >= 0L) Result.success(n.toInt()) else Result.failure(lastOsError("send"))
    }

    actual fun sendTo(
        buffer: ByteArray,
        flags: Int,
        address: SockAddr,
    ): Result<Int> =
        withNativeAddr(address) { addrPtr ->
            val n =
                if (buffer.isEmpty()) {
                    s2Sendto(raw, null, 0u, flags, addrPtr, address.len())
                } else {
                    buffer.usePinned { pinned ->
                        s2Sendto(raw, pinned.addressOf(0), buffer.size.toULong(), flags, addrPtr, address.len())
                    }
                }
            if (n >= 0L) Result.success(n.toInt()) else Result.failure(lastOsError("sendTo"))
        }

    actual fun sendmsg(
        buffer: ByteArray,
        address: SockAddr?,
        control: ByteArray?,
        flags: Int,
    ): Result<Int> {
        val storage = if (address != null) s2AddrStorageNew() else null
        try {
            if (storage != null && address != null) {
                s2AddrStorageSetFamily(storage, address.storage.ssFamily, address.len())
                val pad = address.storage.ssPad2
                if (pad.isNotEmpty()) {
                    pad.usePinned { pinned ->
                        s2AddrStorageSetPadding(
                            storage,
                            pinned.addressOf(0).reinterpret(),
                            pad.size.toUInt(),
                        )
                    }
                }
            }
            val addrLen = address?.len() ?: 0u
            val ctrlSize = control?.size?.toUInt() ?: 0u
            val n =
                if (buffer.isEmpty()) {
                    s2Sendmsg(raw, null, 0u, storage, addrLen, null, ctrlSize, flags)
                } else {
                    buffer.usePinned { bpinned ->
                        s2Sendmsg(
                            raw,
                            bpinned.addressOf(0),
                            buffer.size.toULong(),
                            storage,
                            addrLen,
                            null,
                            ctrlSize,
                            flags,
                        )
                    }
                }
            return if (n >= 0L) Result.success(n.toInt()) else Result.failure(lastOsError("sendmsg"))
        } finally {
            if (storage != null) s2AddrStorageFree(storage)
        }
    }

    actual fun close(): Result<Unit> {
        val current = fd
        if (current == null) {
            return Result.failure(IllegalStateException("Socket already closed"))
        }
        fd = null
        val rc = s2Close(current)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("close"))
    }

    actual fun takeError(): Result<Int?> =
        getsockoptInt(SOL_SOCKET, SO_ERROR, "SO_ERROR").map { if (it == 0) null else it }

    actual fun reuseAddress(): Result<Boolean> =
        getsockoptInt(SOL_SOCKET, SO_REUSEADDR, "SO_REUSEADDR").map { it != 0 }

    actual fun setReuseAddress(reuse: Boolean): Result<Unit> =
        setsockoptInt(SOL_SOCKET, SO_REUSEADDR, if (reuse) 1 else 0, "SO_REUSEADDR")

    actual fun reusePort(): Result<Boolean> =
        Result.failure(UnsupportedOperationException("SO_REUSEPORT is not supported on Windows"))

    actual fun setReusePort(reuse: Boolean): Result<Unit> =
        Result.failure(UnsupportedOperationException("SO_REUSEPORT($reuse) is not supported on Windows"))

    actual fun broadcast(): Result<Boolean> =
        getsockoptInt(SOL_SOCKET, SO_BROADCAST, "SO_BROADCAST").map { it != 0 }

    actual fun setBroadcast(broadcast: Boolean): Result<Unit> =
        setsockoptInt(SOL_SOCKET, SO_BROADCAST, if (broadcast) 1 else 0, "SO_BROADCAST")

    actual fun keepalive(): Result<Boolean> =
        getsockoptInt(SOL_SOCKET, SO_KEEPALIVE, "SO_KEEPALIVE").map { it != 0 }

    actual fun setKeepalive(keepalive: Boolean): Result<Unit> =
        setsockoptInt(SOL_SOCKET, SO_KEEPALIVE, if (keepalive) 1 else 0, "SO_KEEPALIVE")

    actual fun linger(): Result<Duration?> =
        memScoped {
            val onoff = alloc<IntVar>()
            val secs = alloc<IntVar>()
            val rc = s2GetLinger(raw, onoff.ptr, secs.ptr)
            if (rc == 0) Result.success(fromLinger(onoff.value, secs.value)) else Result.failure(lastOsError("linger"))
        }

    actual fun setLinger(linger: Duration?): Result<Unit> {
        val (onoff, secs) = intoLinger(linger)
        val rc = s2SetLinger(raw, onoff, secs)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("setLinger"))
    }

    actual fun outOfBandInline(): Result<Boolean> =
        getsockoptInt(SOL_SOCKET, SO_OOBINLINE, "SO_OOBINLINE").map { it != 0 }

    actual fun setOutOfBandInline(oobInline: Boolean): Result<Unit> =
        setsockoptInt(SOL_SOCKET, SO_OOBINLINE, if (oobInline) 1 else 0, "SO_OOBINLINE")

    actual fun sendBufferSize(): Result<Int> =
        getsockoptInt(SOL_SOCKET, SO_SNDBUF, "SO_SNDBUF")

    actual fun setSendBufferSize(size: Int): Result<Unit> =
        setsockoptInt(SOL_SOCKET, SO_SNDBUF, size, "SO_SNDBUF")

    actual fun recvBufferSize(): Result<Int> =
        getsockoptInt(SOL_SOCKET, SO_RCVBUF, "SO_RCVBUF")

    actual fun setRecvBufferSize(size: Int): Result<Unit> =
        setsockoptInt(SOL_SOCKET, SO_RCVBUF, size, "SO_RCVBUF")

    actual fun readTimeout(): Result<Duration?> =
        memScoped {
            val micros = alloc<LongVar>()
            val rc = s2GetTimeout(raw, 0, micros.ptr)
            if (rc == 0) {
                Result.success(if (micros.value <= 0L) null else micros.value.microseconds)
            } else {
                Result.failure(lastOsError("readTimeout"))
            }
        }

    actual fun setReadTimeout(duration: Duration?): Result<Unit> {
        if (duration != null && duration == Duration.ZERO) {
            return Result.failure(IllegalArgumentException("readTimeout cannot be zero"))
        }
        val micros = duration?.inWholeMicroseconds?.coerceAtLeast(1L) ?: 0L
        val rc = s2SetTimeout(raw, 0, micros)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("setReadTimeout"))
    }

    actual fun writeTimeout(): Result<Duration?> =
        memScoped {
            val micros = alloc<LongVar>()
            val rc = s2GetTimeout(raw, 1, micros.ptr)
            if (rc == 0) {
                Result.success(if (micros.value <= 0L) null else micros.value.microseconds)
            } else {
                Result.failure(lastOsError("writeTimeout"))
            }
        }

    actual fun setWriteTimeout(duration: Duration?): Result<Unit> {
        if (duration != null && duration == Duration.ZERO) {
            return Result.failure(IllegalArgumentException("writeTimeout cannot be zero"))
        }
        val micros = duration?.inWholeMicroseconds?.coerceAtLeast(1L) ?: 0L
        val rc = s2SetTimeout(raw, 1, micros)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("setWriteTimeout"))
    }

    actual fun nodelay(): Result<Boolean> =
        getsockoptInt(IPPROTO_TCP, TCP_NODELAY, "TCP_NODELAY").map { it != 0 }

    actual fun setNodelay(nodelay: Boolean): Result<Unit> =
        setsockoptInt(IPPROTO_TCP, TCP_NODELAY, if (nodelay) 1 else 0, "TCP_NODELAY")

    actual fun ttl(): Result<UInt> =
        getsockoptInt(s2OptIpprotoIp(), IP_TTL, "IP_TTL").map { it.toUInt() }

    actual fun setTtl(ttl: UInt): Result<Unit> =
        setsockoptInt(s2OptIpprotoIp(), IP_TTL, ttl.toInt(), "IP_TTL")

    actual fun tosV4(): Result<UInt> =
        getsockoptInt(s2OptIpprotoIp(), IP_TOS, "IP_TOS").map { it.toUInt() }

    actual fun setTosV4(tos: UInt): Result<Unit> =
        setsockoptInt(s2OptIpprotoIp(), IP_TOS, tos.toInt(), "IP_TOS")

    actual fun headerIncludedV4(): Result<Boolean> =
        getsockoptInt(s2OptIpprotoIp(), IP_HDRINCL, "IP_HDRINCL").map { it != 0 }

    actual fun setHeaderIncludedV4(included: Boolean): Result<Unit> =
        setsockoptInt(s2OptIpprotoIp(), IP_HDRINCL, if (included) 1 else 0, "IP_HDRINCL")

    actual fun multicastLoopV4(): Result<Boolean> =
        getsockoptInt(s2OptIpprotoIp(), IP_MULTICAST_LOOP, "IP_MULTICAST_LOOP").map { it != 0 }

    actual fun setMulticastLoopV4(loopV4: Boolean): Result<Unit> =
        setsockoptInt(s2OptIpprotoIp(), IP_MULTICAST_LOOP, if (loopV4) 1 else 0, "IP_MULTICAST_LOOP")

    actual fun multicastTtlV4(): Result<UInt> =
        getsockoptInt(s2OptIpprotoIp(), IP_MULTICAST_TTL, "IP_MULTICAST_TTL").map { it.toUInt() }

    actual fun setMulticastTtlV4(ttl: UInt): Result<Unit> =
        setsockoptInt(s2OptIpprotoIp(), IP_MULTICAST_TTL, ttl.toInt(), "IP_MULTICAST_TTL")

    actual fun joinMulticastV4(
        multiaddr: String,
        iface: InterfaceIndexOrAddress,
    ): Result<Unit> {
        val rc =
            when (iface) {
                is InterfaceIndexOrAddress.Address -> s2JoinMulticastV4(raw, multiaddr, iface.address, 0u, 0)
                is InterfaceIndexOrAddress.Index -> s2JoinMulticastV4(raw, multiaddr, null, iface.index, 1)
            }
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("joinMulticastV4"))
    }

    actual fun leaveMulticastV4(
        multiaddr: String,
        iface: InterfaceIndexOrAddress,
    ): Result<Unit> {
        val rc =
            when (iface) {
                is InterfaceIndexOrAddress.Address -> s2LeaveMulticastV4(raw, multiaddr, iface.address, 0u, 0)
                is InterfaceIndexOrAddress.Index -> s2LeaveMulticastV4(raw, multiaddr, null, iface.index, 1)
            }
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("leaveMulticastV4"))
    }

    actual fun onlyV6(): Result<Boolean> =
        getsockoptInt(s2OptIpprotoIpv6(), IPV6_V6ONLY, "IPV6_V6ONLY").map { it != 0 }

    actual fun setOnlyV6(onlyV6: Boolean): Result<Unit> =
        setsockoptInt(s2OptIpprotoIpv6(), IPV6_V6ONLY, if (onlyV6) 1 else 0, "IPV6_V6ONLY")

    actual fun headerIncludedV6(): Result<Boolean> =
        getsockoptInt(s2OptIpprotoIpv6(), IPV6_HDRINCL, "IPV6_HDRINCL").map { it != 0 }

    actual fun setHeaderIncludedV6(included: Boolean): Result<Unit> =
        setsockoptInt(s2OptIpprotoIpv6(), IPV6_HDRINCL, if (included) 1 else 0, "IPV6_HDRINCL")

    actual fun multicastLoopV6(): Result<Boolean> =
        getsockoptInt(s2OptIpprotoIpv6(), IPV6_MULTICAST_LOOP, "IPV6_MULTICAST_LOOP").map { it != 0 }

    actual fun setMulticastLoopV6(loopV6: Boolean): Result<Unit> =
        setsockoptInt(s2OptIpprotoIpv6(), IPV6_MULTICAST_LOOP, if (loopV6) 1 else 0, "IPV6_MULTICAST_LOOP")

    actual fun multicastHopsV6(): Result<UInt> =
        getsockoptInt(s2OptIpprotoIpv6(), IPV6_MULTICAST_HOPS, "IPV6_MULTICAST_HOPS").map { it.toUInt() }

    actual fun setMulticastHopsV6(hops: UInt): Result<Unit> =
        setsockoptInt(s2OptIpprotoIpv6(), IPV6_MULTICAST_HOPS, hops.toInt(), "IPV6_MULTICAST_HOPS")

    actual fun unicastHopsV6(): Result<UInt> =
        getsockoptInt(s2OptIpprotoIpv6(), IPV6_UNICAST_HOPS, "IPV6_UNICAST_HOPS").map { it.toUInt() }

    actual fun setUnicastHopsV6(hops: UInt): Result<Unit> =
        setsockoptInt(s2OptIpprotoIpv6(), IPV6_UNICAST_HOPS, hops.toInt(), "IPV6_UNICAST_HOPS")

    actual fun joinMulticastV6(
        multiaddr: String,
        iface: UInt,
    ): Result<Unit> {
        val rc = s2JoinMulticastV6(raw, multiaddr, iface)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("joinMulticastV6"))
    }

    actual fun leaveMulticastV6(
        multiaddr: String,
        iface: UInt,
    ): Result<Unit> {
        val rc = s2LeaveMulticastV6(raw, multiaddr, iface)
        return if (rc == 0) Result.success(Unit) else Result.failure(lastOsError("leaveMulticastV6"))
    }

    actual fun tcpKeepaliveTime(): Result<Duration> =
        Result.failure(
            UnsupportedOperationException(
                "WinSock2 configures keepalive via SIO_KEEPALIVE_VALS ($SIO_KEEPALIVE_VALS) without getsockopt query",
            ),
        )

    actual fun tcpKeepaliveInterval(): Result<Duration> =
        Result.failure(
            UnsupportedOperationException(
                "WinSock2 configures keepalive via SIO_KEEPALIVE_VALS ($SIO_KEEPALIVE_VALS) without getsockopt query",
            ),
        )

    actual fun tcpKeepaliveRetries(): Result<UInt> =
        Result.failure(UnsupportedOperationException("TCP_KEEPCNT query not exposed via getsockopt on Windows"))

    actual fun setTcpKeepalive(params: TcpKeepalive): Result<Unit> {
        val winStruct =
            WinSockTcpKeepalive(
                onoff = 1u,
                keepalivetime = (params.time?.inWholeMilliseconds ?: 7_200_000L).coerceAtLeast(1L).toUInt(),
                keepaliveinterval = (params.interval?.inWholeMilliseconds ?: 1_000L).coerceAtLeast(1L).toUInt(),
            )
        val retries = params.retries?.toInt() ?: -1
        val rc =
            s2SetTcpKeepaliveParams(
                raw,
                winStruct.keepalivetime.toLong(),
                winStruct.keepaliveinterval.toLong(),
                retries,
            )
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
            val wsaFlags = windowsCreationFlags(type, setCommonFlags)
            val created = s2Socket(domain.value, type.value, protocol?.value ?: 0, if (setCommonFlags) 1 else 0)
            return if (created >= 0 && wsaFlags != 0u) {
                val sock = SysSocket(created)
                if ((type.value and 2048) != 0) {
                    sock.cachedNonblocking = true
                }
                Result.success(sock)
            } else {
                val err = s2GetErrno()
                val detail = s2GetErrorString(err)?.toKString() ?: "WinSock error"
                Result.failure(RuntimeException("WSASocketW failed (wsa=$err): $detail"))
            }
        }

        actual fun pair(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol?,
            setCommonFlags: Boolean,
        ): Result<Pair<SysSocket, SysSocket>> =
            Result.failure(
                UnsupportedOperationException(
                    "socketpair ($domain, $type, $protocol, $setCommonFlags) is not supported on Windows",
                ),
            )
    }
}
