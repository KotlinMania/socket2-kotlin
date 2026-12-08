package io.github.kotlinmania.socket2

import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.fmt.fmt
import io.github.kotlinmania.rustlang.core.io.ioslice.IoSlice
import io.github.kotlinmania.rustlang.core.marker.PhantomData
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.RustMutableReference
import io.github.kotlinmania.rustlang.core.mem.TransparentTypeLayout
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.mem.UnresolvedTypeLayout
import io.github.kotlinmania.rustlang.core.mem.allocateNativeCell
import io.github.kotlinmania.rustlang.core.mem.maybeuninit.MaybeUninit
import io.github.kotlinmania.rustlang.core.mem.zeroed
import io.github.kotlinmania.rustlang.core.net.socketaddr.SocketAddr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.asMutPtr
import io.github.kotlinmania.rustlang.core.slice.asPtr
import io.github.kotlinmania.rustlang.core.time.Duration
import io.github.kotlinmania.socket2.sockaddr.SockAddr
import io.github.kotlinmania.socket2.sys.IPPROTO_DCCP
import io.github.kotlinmania.socket2.sys.IPPROTO_ICMP
import io.github.kotlinmania.socket2.sys.IPPROTO_ICMPV6
import io.github.kotlinmania.socket2.sys.IPPROTO_MPTCP
import io.github.kotlinmania.socket2.sys.IPPROTO_SCTP
import io.github.kotlinmania.socket2.sys.IPPROTO_TCP
import io.github.kotlinmania.socket2.sys.IPPROTO_UDP
import io.github.kotlinmania.socket2.sys.IPPROTO_UDPLITE
import io.github.kotlinmania.socket2.sys.Msghdr
import io.github.kotlinmania.socket2.sys.SOCK_DCCP
import io.github.kotlinmania.socket2.sys.unix.msghdrControlLen
import io.github.kotlinmania.socket2.sys.unix.msghdrFlags
import io.github.kotlinmania.socket2.sys.unix.setMsghdrControl
import io.github.kotlinmania.socket2.sys.unix.setMsghdrFlags
import io.github.kotlinmania.socket2.sys.unix.setMsghdrIov
import io.github.kotlinmania.socket2.sys.unix.setMsghdrName
import io.github.kotlinmania.socket2.sys.windows.AF_INET
import io.github.kotlinmania.socket2.sys.windows.AF_INET6
import io.github.kotlinmania.socket2.sys.windows.AF_UNIX
import io.github.kotlinmania.socket2.sys.windows.CInt
import io.github.kotlinmania.socket2.sys.windows.MSG_TRUNC
import io.github.kotlinmania.socket2.sys.windows.SOCK_DGRAM
import io.github.kotlinmania.socket2.sys.windows.SOCK_RAW
import io.github.kotlinmania.socket2.sys.windows.SOCK_SEQPACKET
import io.github.kotlinmania.socket2.sys.windows.SOCK_STREAM

/**
 * Specification of the communication domain for a socket.
 *
 * This is a newtype wrapper around an integer which provides a nicer API in
 * addition to an injection point for documentation. Convenience constants such
 * as [Domain.Ipv4], [Domain.Ipv6], etc, are provided to avoid reaching
 * into libc for various constants.
 *
 * This type is freely interconvertible with C's `int` type, however, if a raw
 * value needs to be provided.
 */
public open class Domain(
    public var value: CInt,
) {
    public var field0: CInt
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): Domain = Domain(value)

    public companion object {
        public fun typeLayout(): TypeLayout<Domain> =
            object : TypeLayout<Domain> {
                override val alignBytes: Long = 4L
                override val sizeBytes: Long = 4L
                override fun readNative(addr: Long): Domain =
                    Domain(
                        (PrimitiveLayouts.I32).readNative(addr),
                    )
                override fun writeNative(addr: Long, value: Domain) {
                    (PrimitiveLayouts.I32).writeNative(addr, value.value)
                }
                override fun readBytes(buf: ByteArray, offset: Int): Domain =
                    Domain(
                        (PrimitiveLayouts.I32).readBytes(buf, offset),
                    )
                override fun writeBytes(buf: ByteArray, offset: Int, value: Domain) {
                    (PrimitiveLayouts.I32).writeBytes(buf, offset, value.value)
                }
            }

        /**
         * Domain for IPv4 communication, corresponding to `AF_INET`.
         */
        public val IPV4: Domain = Domain(AF_INET)

        /**
         * Domain for IPv6 communication, corresponding to `AF_INET6`.
         */
        public val IPV6: Domain = Domain(AF_INET6)

        /**
         * Domain for Unix socket communication, corresponding to `AF_UNIX`.
         */
        public val UNIX: Domain = Domain(AF_UNIX)

        /**
         * Returns the correct domain for `address`.
         */
        public fun forAddress(address: SocketAddr): Domain =
            when (address) {
                is SocketAddr.V4 -> Domain.IPV4
                is SocketAddr.V6 -> Domain.IPV6
            }

        public fun from(d: CInt): Domain = Domain(d)
    }
}

/**
 * Specification of communication semantics on a socket.
 *
 * This is a newtype wrapper around an integer which provides a nicer API in
 * addition to an injection point for documentation. Convenience constants such
 * as [Type.Stream], [Type.Dgram], etc, are provided to avoid reaching
 * into libc for various constants.
 *
 * This type is freely interconvertible with C's `int` type, however, if a raw
 * value needs to be provided.
 */
public open class Type(
    public var value: CInt,
) {
    public var field0: CInt
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): Type = Type(value)

    public companion object {
        public fun typeLayout(): TypeLayout<Type> =
            object : TypeLayout<Type> {
                override val alignBytes: Long = 4L
                override val sizeBytes: Long = 4L
                override fun readNative(addr: Long): Type =
                    Type(
                        (PrimitiveLayouts.I32).readNative(addr),
                    )
                override fun writeNative(addr: Long, value: Type) {
                    (PrimitiveLayouts.I32).writeNative(addr, value.value)
                }
                override fun readBytes(buf: ByteArray, offset: Int): Type =
                    Type(
                        (PrimitiveLayouts.I32).readBytes(buf, offset),
                    )
                override fun writeBytes(buf: ByteArray, offset: Int, value: Type) {
                    (PrimitiveLayouts.I32).writeBytes(buf, offset, value.value)
                }
            }

        /**
         * Type corresponding to `SOCK_STREAM`.
         *
         * Used for protocols such as TCP.
         */
        public val STREAM: Type = Type(SOCK_STREAM)

        /**
         * Type corresponding to `SOCK_DGRAM`.
         *
         * Used for protocols such as UDP.
         */
        public val DGRAM: Type = Type(SOCK_DGRAM)

        /**
         * Type corresponding to `SOCK_DCCP`.
         *
         * Used for the DCCP protocol.
         */
        public val DCCP: Type = Type(SOCK_DCCP)

        /**
         * Type corresponding to `SOCK_SEQPACKET`.
         */
        public val SEQPACKET: Type = Type(SOCK_SEQPACKET)

        /**
         * Type corresponding to `SOCK_RAW`.
         */
        public val RAW: Type = Type(SOCK_RAW)

        public fun from(t: CInt): Type = Type(t)
    }
}

/**
 * Protocol specification used for creating sockets via `Socket.new`.
 *
 * This is a newtype wrapper around an integer which provides a nicer API in
 * addition to an injection point for documentation.
 *
 * This type is freely interconvertible with C's `int` type, however, if a raw
 * value needs to be provided.
 */
public open class Protocol(
    public var value: CInt,
) {
    public var field0: CInt
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): Protocol = Protocol(value)

    public companion object {
        public fun typeLayout(): TypeLayout<Protocol> =
            object : TypeLayout<Protocol> {
                override val alignBytes: Long = 4L
                override val sizeBytes: Long = 4L
                override fun readNative(addr: Long): Protocol =
                    Protocol(
                        (PrimitiveLayouts.I32).readNative(addr),
                    )
                override fun writeNative(addr: Long, value: Protocol) {
                    (PrimitiveLayouts.I32).writeNative(addr, value.value)
                }
                override fun readBytes(buf: ByteArray, offset: Int): Protocol =
                    Protocol(
                        (PrimitiveLayouts.I32).readBytes(buf, offset),
                    )
                override fun writeBytes(buf: ByteArray, offset: Int, value: Protocol) {
                    (PrimitiveLayouts.I32).writeBytes(buf, offset, value.value)
                }
            }

        /**
         * Protocol corresponding to `ICMPv4`.
         */
        public val ICMPV4: Protocol = Protocol(IPPROTO_ICMP)

        /**
         * Protocol corresponding to `ICMPv6`.
         */
        public val ICMPV6: Protocol = Protocol(IPPROTO_ICMPV6)

        /**
         * Protocol corresponding to `TCP`.
         */
        public val TCP: Protocol = Protocol(IPPROTO_TCP)

        /**
         * Protocol corresponding to `UDP`.
         */
        public val UDP: Protocol = Protocol(IPPROTO_UDP)

        /**
         * Protocol corresponding to `MPTCP`.
         */
        public val MPTCP: Protocol = Protocol(IPPROTO_MPTCP)

        /**
         * Protocol corresponding to `DCCP`.
         */
        public val DCCP: Protocol = Protocol(IPPROTO_DCCP)

        /**
         * Protocol corresponding to `SCTP`.
         */
        public val SCTP: Protocol = Protocol(IPPROTO_SCTP)

        /**
         * Protocol corresponding to `UDPLITE`.
         */
        public val UDPLITE: Protocol = Protocol(IPPROTO_UDPLITE)

        public fun from(p: CInt): Protocol = Protocol(p)
    }
}

/**
 * Flags for incoming messages.
 *
 * Flags provide additional information about incoming messages.
 */
public open class RecvFlags(
    public var value: CInt,
) {
    public var field0: CInt
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): RecvFlags = RecvFlags(value)

    /**
     * Check if the message contains a truncated datagram.
     *
     * This flag is only used for datagram-based sockets,
     * not for stream sockets.
     *
     * On Unix this corresponds to the `MSG_TRUNC` flag.
     * On Windows this corresponds to the `WSAEMSGSIZE` error code.
     */
    public open fun isTruncated(): Boolean = this.value and MSG_TRUNC != 0

    public companion object {
        public fun typeLayout(): TypeLayout<RecvFlags> =
            object : TypeLayout<RecvFlags> {
                override val alignBytes: Long = 4L
                override val sizeBytes: Long = 4L
                override fun readNative(addr: Long): RecvFlags =
                    RecvFlags(
                        (PrimitiveLayouts.I32).readNative(addr),
                    )
                override fun writeNative(addr: Long, value: RecvFlags) {
                    (PrimitiveLayouts.I32).writeNative(addr, value.value)
                }
                override fun readBytes(buf: ByteArray, offset: Int): RecvFlags =
                    RecvFlags(
                        (PrimitiveLayouts.I32).readBytes(buf, offset),
                    )
                override fun writeBytes(buf: ByteArray, offset: Int, value: RecvFlags) {
                    (PrimitiveLayouts.I32).writeBytes(buf, offset, value.value)
                }
            }
    }
}

/**
 * A version of [IoSliceMut] that allows the buffer to be uninitialised.
 */
public open class MaybeUninitSlice internal constructor(
    public val fieldStorage: MutPtr,
    public val fieldLayout: TypeLayout<io.github.kotlinmania.socket2.sys.unix.MaybeUninitSlice> = UnresolvedTypeLayout(),
) {
    public var field0: io.github.kotlinmania.socket2.sys.unix.MaybeUninitSlice
        get() = value
        set(v) {
            value = v
        }

    public var value: io.github.kotlinmania.socket2.sys.unix.MaybeUninitSlice
        get() = fieldLayout.readNative(fieldStorage.rawAddress)
        set(value) { fieldLayout.writeNative(fieldStorage.rawAddress, value) }

    internal constructor(value: io.github.kotlinmania.socket2.sys.unix.MaybeUninitSlice, fieldLayout: TypeLayout<io.github.kotlinmania.socket2.sys.unix.MaybeUninitSlice> = UnresolvedTypeLayout()) : this(allocateNativeCell(value, fieldLayout), fieldLayout)

    public fun pointerLayout(): TypeLayout<MaybeUninitSlice> = TransparentTypeLayout(fieldLayout, { ptr, layout -> MaybeUninitSlice(ptr, layout) }, { it.value })

    public open fun fmt(fmt: StringBuilder): Result<Unit, Error> = run { fmt.append((this.value.asSlice()).toString()); Result.Ok<Unit, Error>(Unit) }

    public open fun deref(): List<MaybeUninit<UByte>> = this.value.asSlice()

    public open fun derefMut(): MutableList<MaybeUninit<UByte>> = this.value.asMutSlice()

    public companion object {
        public operator fun invoke(value: io.github.kotlinmania.socket2.sys.unix.MaybeUninitSlice, fieldLayout: TypeLayout<io.github.kotlinmania.socket2.sys.unix.MaybeUninitSlice> = UnresolvedTypeLayout()): MaybeUninitSlice = MaybeUninitSlice(value, fieldLayout)

        public fun fromFieldStorage(fieldStorage: MutPtr, fieldLayout: TypeLayout<io.github.kotlinmania.socket2.sys.unix.MaybeUninitSlice> = UnresolvedTypeLayout()): MaybeUninitSlice = MaybeUninitSlice(fieldStorage, fieldLayout)

        /**
         * Creates a new `MaybeUninitSlice` wrapping a byte slice.
         *
         * # Panics
         *
         * Panics on Windows if the slice is larger than 4GB.
         */
        public fun new(buf: MutableList<MaybeUninit<UByte>>, fieldLayout: TypeLayout<io.github.kotlinmania.socket2.sys.unix.MaybeUninitSlice> = UnresolvedTypeLayout()): MaybeUninitSlice = MaybeUninitSlice(io.github.kotlinmania.socket2.sys.unix.MaybeUninitSlice.new(buf), fieldLayout = fieldLayout)
    }
}

/**
 * Configures a socket's TCP keepalive parameters.
 *
 * See [Socket.setTcpKeepalive].
 */
public open class TcpKeepalive(
    public var time: Duration?,
    public var interval: Duration?,
    public var retries: UInt?,
) {
    public open fun clone(): TcpKeepalive = TcpKeepalive(time, interval, retries)

    /**
     * Set the amount of time after which TCP keepalive probes will be sent on
     * idle connections.
     *
     * This will set `TCP_KEEPALIVE` on macOS and iOS, and
     * `TCP_KEEPIDLE` on all other Unix operating systems, except
     * OpenBSD and Haiku which don't support any way to set this
     * option. On Windows, this sets the value of the `tcpKeepalive`
     * struct's `keepalivetime` field.
     *
     * Some platforms specify this value in seconds, so sub-second
     * specifications may be omitted.
     */
    public open fun withTime(time: Duration): TcpKeepalive = this.let { structBase0 -> TcpKeepalive(time = time, interval = structBase0.interval, retries = structBase0.retries) }

    /**
     * Set the value of the `TCP_KEEPINTVL` option. On Windows, this sets the
     * value of the `tcpKeepalive` struct's `keepaliveinterval` field.
     *
     * Sets the time interval between TCP keepalive probes.
     *
     * Some platforms specify this value in seconds, so sub-second
     * specifications may be omitted.
     */
    public open fun withInterval(interval: Duration): TcpKeepalive = this.let { structBase1 -> TcpKeepalive(time = structBase1.time, interval = interval, retries = structBase1.retries) }

    /**
     * Set the value of the `TCP_KEEPCNT` option.
     *
     * Set the maximum number of TCP keepalive probes that will be sent before
     * dropping a connection, if TCP keepalive is enabled on this socket.
     */
    public open fun withRetries(retries: UInt): TcpKeepalive = this.let { structBase2 -> TcpKeepalive(time = structBase2.time, interval = structBase2.interval, retries = retries) }

    public companion object {
        /**
         * Returns a new, empty set of TCP keepalive parameters.
         */
        public fun new(): TcpKeepalive = TcpKeepalive(time = null, interval = null, retries = null)
    }
}

/**
 * Configuration of a `sendmsg(2)` system call.
 *
 * This wraps `msghdr` on Unix and `WSAMSG` on Windows. Also see [MsgHdrMut]
 * for the variant used by `recvmsg(2)`.
 */
public open class MsgHdr internal constructor(
    public var inner: Msghdr,
    lifetimesCtorArg: PhantomData<Triple<SockAddr, IoSlice, List<UByte>>>,
) {
    public var lifetimes: PhantomData<Triple<SockAddr, IoSlice, List<UByte>>> = lifetimesCtorArg
        internal set

    /**
     * Set the address (name) of the message.
     *
     * Corresponds to setting `msgName` and `msgNamelen` on Unix and `name`
     * and `namelen` on Windows.
     */
    public open fun withAddr(addr: SockAddr): MsgHdr {
        setMsghdrName(this.inner, addr)
        return this
    }

    /**
     * Set the buffer(s) of the message.
     *
     * Corresponds to setting `msgIov` and `msgIovlen` on Unix and `lpBuffers`
     * and `dwBufferCount` on Windows.
     */
    public open fun withBuffers(bufs: List<IoSlice>): MsgHdr {
        val ptr = (bufs.asPtr()).let { ptrSrc -> MutPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }
        setMsghdrIov(this.inner, ptr, bufs.size)
        return this
    }

    /**
     * Set the control buffer of the message.
     *
     * Corresponds to setting `msgControl` and `msgControllen` on Unix and
     * `Control` on Windows.
     */
    public open fun withControl(buf: List<UByte>): MsgHdr {
        val ptr = (buf.asPtr()).let { ptrSrc -> MutPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }
        setMsghdrControl(this.inner, ptr, buf.size)
        return this
    }

    /**
     * Set the flags of the message.
     *
     * Corresponds to setting `msgFlags` on Unix and `dwFlags` on Windows.
     */
    public open fun withFlags(flags: CInt): MsgHdr {
        setMsghdrFlags(this.inner, flags)
        return this
    }

    public open fun fmt(fmt: StringBuilder): Result<Unit, Error> = run { fmt.append("MsgHdr"); Result.Ok<Unit, Error>(Unit) }

    public companion object {
        public operator fun invoke(
            inner: Msghdr,
            lifetimes: PhantomData<Triple<SockAddr, IoSlice, List<UByte>>>,
        ): MsgHdr = MsgHdr(
            inner = inner,
            lifetimesCtorArg = lifetimes,
        )

        /**
         * Create a new `MsgHdr` with all empty/zero fields.
         */
        public fun new(): MsgHdr {
            // SAFETY: all zero is valid for `msghdr` and `WSAMSG`.
            return MsgHdr(inner = MaybeUninit.zeroed(UnresolvedTypeLayout<Msghdr>()).assumeInit(), lifetimes = PhantomData())
        }
    }
}

/**
 * Configuration of a `recvmsg(2)` system call.
 *
 * This wraps `msghdr` on Unix and `WSAMSG` on Windows. Also see [MsgHdr] for
 * the variant used by `sendmsg(2)`.
 */
public open class MsgHdrMut internal constructor(
    public var inner: Msghdr,
    lifetimesCtorArg: PhantomData<Triple<SockAddr, RustMutableReference<MaybeUninitSlice>, MutableList<UByte>>>,
) {
    public var lifetimes: PhantomData<Triple<SockAddr, RustMutableReference<MaybeUninitSlice>, MutableList<UByte>>> = lifetimesCtorArg
        internal set

    /**
     * Set the mutable address (name) of the message.
     *
     * Corresponds to setting `msgName` and `msgNamelen` on Unix and `name`
     * and `namelen` on Windows.
     */
    public open fun withAddr(addr: SockAddr): MsgHdrMut {
        setMsghdrName(this.inner, addr)
        return this
    }

    /**
     * Set the mutable buffer(s) of the message.
     *
     * Corresponds to setting `msgIov` and `msgIovlen` on Unix and `lpBuffers`
     * and `dwBufferCount` on Windows.
     */
    public open fun withBuffers(bufs: MutableList<MaybeUninitSlice>): MsgHdrMut {
        setMsghdrIov(this.inner, bufs.asMutPtr(), bufs.size)
        return this
    }

    /**
     * Set the mutable control buffer of the message.
     *
     * Corresponds to setting `msgControl` and `msgControllen` on Unix and
     * `Control` on Windows.
     */
    public open fun withControl(buf: MutableList<MaybeUninit<UByte>>): MsgHdrMut {
        setMsghdrControl(this.inner, buf.asMutPtr(), buf.size)
        return this
    }

    /**
     * Returns the flags of the message.
     */
    public open fun flags(): RecvFlags = msghdrFlags(this.inner)

    /**
     * Gets the length of the control buffer.
     *
     * Can be used to determine how much, if any, of the control buffer was filled by `recvmsg`.
     *
     * Corresponds to `msgControllen` on Unix and `Control.len` on Windows.
     */
    public open fun controlLen(): ULong = msghdrControlLen(this.inner).toULong()

    public open fun fmt(fmt: StringBuilder): Result<Unit, Error> = run { fmt.append("MsgHdrMut"); Result.Ok<Unit, Error>(Unit) }

    public companion object {
        public operator fun invoke(
            inner: Msghdr,
            lifetimes: PhantomData<Triple<SockAddr, RustMutableReference<MaybeUninitSlice>, MutableList<UByte>>>,
        ): MsgHdrMut = MsgHdrMut(
            inner = inner,
            lifetimesCtorArg = lifetimes,
        )

        /**
         * Create a new `MsgHdrMut` with all empty/zero fields.
         */
        public fun new(): MsgHdrMut {
            // SAFETY: all zero is valid for `msghdr` and `WSAMSG`.
            return MsgHdrMut(inner = MaybeUninit.zeroed(UnresolvedTypeLayout<Msghdr>()).assumeInit(), lifetimes = PhantomData())
        }
    }
}
