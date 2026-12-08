// port-lint: source sockaddr.rs
package io.github.kotlinmania.socket2.sockaddr

import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.mem.AddressableLocal
import io.github.kotlinmania.rustlang.core.mem.RustMutableReference
import io.github.kotlinmania.rustlang.core.mem.TransparentTypeLayout
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.mem.UnresolvedTypeLayout
import io.github.kotlinmania.rustlang.core.mem.addrOf
import io.github.kotlinmania.rustlang.core.mem.addrOfMut
import io.github.kotlinmania.rustlang.core.mem.allocateNativeCell
import io.github.kotlinmania.rustlang.core.mem.constPtrFromRustCast
import io.github.kotlinmania.rustlang.core.mem.linearSliceView
import io.github.kotlinmania.rustlang.core.mem.rustDerefPtr
import io.github.kotlinmania.rustlang.core.mem.sizeOf
import io.github.kotlinmania.rustlang.core.mem.zeroed
import io.github.kotlinmania.rustlang.core.net.socketaddr.SocketAddr
import io.github.kotlinmania.rustlang.core.net.socketaddr.SocketAddrV4
import io.github.kotlinmania.rustlang.core.net.socketaddr.SocketAddrV6
import io.github.kotlinmania.rustlang.core.num.fromBeUShort
import io.github.kotlinmania.rustlang.core.num.toBe
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.ptr.constptr.cast
import io.github.kotlinmania.rustlang.core.ptr.mutptr.cast
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.asMutPtr
import io.github.kotlinmania.rustlang.core.slice.asPtr
import io.github.kotlinmania.rustlang.std.path.Path
import io.github.kotlinmania.socket2.Domain
import io.github.kotlinmania.socket2.sys.SockaddrIn
import io.github.kotlinmania.socket2.sys.SockaddrIn6
import io.github.kotlinmania.socket2.sys.SockaddrStorage
import io.github.kotlinmania.socket2.sys.unix.fromIn6Addr
import io.github.kotlinmania.socket2.sys.unix.fromInAddr
import io.github.kotlinmania.socket2.sys.unix.toIn6Addr
import io.github.kotlinmania.socket2.sys.unix.toInAddr
import io.github.kotlinmania.socket2.sys.unix.unixSockaddr
import io.github.kotlinmania.socket2.sys.windows.AF_INET
import io.github.kotlinmania.socket2.sys.windows.AF_INET6
import io.github.kotlinmania.socket2.sys.windows.AF_UNIX
import io.github.kotlinmania.windowssys.windows.win32.networking.winsock.SockaddrIn60

/**
 * The integer type used with `getsockname` on this platform.
 */
public typealias SocklenT = io.github.kotlinmania.socket2.sys.windows.SocklenT

/**
 * The integer type for the `ssFamily` field on this platform.
 */
public typealias SaFamilyT = io.github.kotlinmania.socket2.sys.windows.SaFamilyT

/**
 * Rust version of the [sockaddrStorage] type.
 *
 * This type is intended to be used with with direct calls to the `getsockname` syscall. See the
 * documentation of [SockAddr.new] for examples.
 *
 * This crate defines its own `sockaddrStorage` type to avoid semver concerns with upgrading
 * `windows - sys`.
 */
public open class SockAddrStorage internal constructor(
    public val fieldStorage: MutPtr,
    public val fieldLayout: TypeLayout<SockaddrStorage> = UnresolvedTypeLayout(),
) {
    public var storage: SockaddrStorage
        get() = fieldLayout.readNative(fieldStorage.rawAddress)
        set(value) { fieldLayout.writeNative(fieldStorage.rawAddress, value) }

    internal constructor(storage: SockaddrStorage, fieldLayout: TypeLayout<SockaddrStorage> = UnresolvedTypeLayout()) : this(allocateNativeCell(storage, fieldLayout), fieldLayout)

    public fun pointerLayout(): TypeLayout<SockAddrStorage> = TransparentTypeLayout(fieldLayout, { ptr, layout -> SockAddrStorage(ptr, layout) }, { it.storage })

    /**
     * Returns the size of this storage.
     */
    public open fun sizeOf(): SocklenT = sizeOf<SockAddrStorage>(typeLayoutT = TransparentTypeLayout(this.fieldLayout, { ptr, layout -> SockAddrStorage(ptr, layout) }, { it.storage })).toUInt()

    /**
     * View this type as another type.
     *
     * # Safety
     *
     * The type `T` must be one of the `sockaddr_ *` types defined by this platform.
     *
     * # Examples
     * ```kotlin
     * import io.github.kotlinmania.libc.SockaddrStorage
     * import socket2.SockAddr
     * import socket2.SockAddrStorage
     * import socket2.SocklenT
     *
     * fun fromSockaddrStorage(recvAddress: SockaddrStorage): SockAddr {
     *     var storage = SockAddrStorage.zeroed()
     *     var libcAddress = storage.viewAs<SockaddrStorage>()
     *     libcAddress = recvAddress
     *     return SockAddr.new(storage, sizeOf<SockaddrStorage>(typeLayoutT = UnresolvedTypeLayout<SockaddrStorage>()).toUInt())
     * }
     * ```
     */
    public open fun <T> viewAs(typeLayoutT: TypeLayout<T> = UnresolvedTypeLayout()): T {
        check(sizeOf<T>(typeLayoutT = typeLayoutT) <= sizeOf<SockAddrStorage>(typeLayoutT = TransparentTypeLayout(this.fieldLayout, { ptr, layout -> SockAddrStorage(ptr, layout) }, { it.storage })))
        // SAFETY: This type is repr(transparent) over `sockaddrStorage` and `T` is one of the
        // `sockaddr_ *` types defined by this platform.
        return (typeLayoutT).readNative((((MutPtr(this.fieldStorage.rawAddress)).let { ptrSrc -> MutPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress)
    }

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "sockaddr_storage").field("ss_family", this.storage.ssFamily).finishNonExhaustive(); Result.Ok<Unit, Error>(Unit) }

    public companion object {
        public operator fun invoke(storage: SockaddrStorage, fieldLayout: TypeLayout<SockaddrStorage> = UnresolvedTypeLayout()): SockAddrStorage = SockAddrStorage(storage, fieldLayout)

        public fun fromFieldStorage(fieldStorage: MutPtr, fieldLayout: TypeLayout<SockaddrStorage> = UnresolvedTypeLayout()): SockAddrStorage = SockAddrStorage(fieldStorage, fieldLayout)

        /**
         * Construct a new storage containing all zeros.
         */
        public fun zeroed(): SockAddrStorage {
            // SAFETY: All zeros is valid for this type.
            return SockAddrStorage()
        }
    }
}

/**
 * The address of a socket.
 *
 * `SockAddr`s may be constructed directly to and from the standard library
 * [SocketAddr], [SocketAddrV4], and [SocketAddrV6] types.
 */
public open class SockAddr(
    public var storage: SockaddrStorage,
    internal var len: SocklenT,
) {
    public open fun clone(): SockAddr = SockAddr(storage, len)

    /**
     * Set the length of the address.
     *
     * # Safety
     *
     * Caller must ensure that the address up to `length` bytes are properly
     * initialised.
     */
    public open fun setLength(length: SocklenT) {
        this.len = length
    }

    /**
     * Returns this address's family.
     */
    public open fun family(): SaFamilyT = this.storage.ssFamily

    /**
     * Returns this address's `Domain`.
     */
    public open fun domain(): Domain = Domain(this.storage.ssFamily.toInt())

    /**
     * Returns the size of this address in bytes.
     */
    public open fun len(): SocklenT = this.len

    /**
     * Returns a raw pointer to the address.
     */
    public open fun asPtr(): ConstPtr = (constPtrFromRustCast(this.storage)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }

    /**
     * Returns the address as the storage.
     */
    public open fun asStorage(): SockAddrStorage = SockAddrStorage(storage = this.storage, fieldLayout = UnresolvedTypeLayout<SockaddrStorage>())

    /**
     * Returns true if this address is in the `AF_INET` (IPv4) family, false otherwise.
     */
    public open fun isIpv4(): Boolean = this.storage.ssFamily == AF_INET.toUShort()

    /**
     * Returns true if this address is in the `AF_INET6` (IPv6) family, false
     * otherwise.
     */
    public open fun isIpv6(): Boolean = this.storage.ssFamily == AF_INET6.toUShort()

    /**
     * Returns true if this address is of a unix socket (for local interprocess communication),
     * i.e. it is from the `AF_UNIX` family, false otherwise.
     */
    public open fun isUnix(): Boolean = this.storage.ssFamily == AF_UNIX.toUShort()

    /**
     * Returns this address as a `SocketAddr` if it is in the `AF_INET` (IPv4)
     * or `AF_INET6` (IPv6) family, otherwise returns `None`.
     */
    public open fun asSocket(): SocketAddr? =
        if (this.storage.ssFamily == AF_INET.toUShort()) {
            // SAFETY: if the `ssFamily` field is `AF_INET` then storage must
            // be a `sockaddrIn`.
            val addr = rustDerefPtr<SockaddrIn>((addrOf(this.storage).cast()))
            val ip = fromInAddr(addr.sinAddr)
            val port = fromBeUShort(addr.sinPort)
            SocketAddr.v4(SocketAddrV4.new(ip, port))
        } else if (this.storage.ssFamily == AF_INET6.toUShort()) {
            // SAFETY: if the `ssFamily` field is `AF_INET6` then storage must
            // be a `sockaddrIn6`.
            val addr1 = rustDerefPtr<SockaddrIn6>((addrOf(this.storage).cast()))
            val ip1 = fromIn6Addr(addr1.sin6Addr)
            val port1 = fromBeUShort(addr1.sin6Port)
            SocketAddr.v6(SocketAddrV6.new(ip1, port1, addr1.sin6Flowinfo, addr1.sin6ScopeId, addr1.anonymous.sin6ScopeId))
        } else {
            null
        }

    /**
     * Returns this address as a [SocketAddrV4] if it is in the `AF_INET`
     * family.
     */
    public open fun asSocketIpv4(): SocketAddrV4? =
        when (val matchVal = this.asSocket()) {
            is SocketAddr.V4 -> {
                val (addr) = matchVal as SocketAddr.V4
                addr
            }
            else -> null
        }

    /**
     * Returns this address as a [SocketAddrV6] if it is in the `AF_INET6`
     * family.
     */
    public open fun asSocketIpv6(): SocketAddrV6? =
        when (val matchVal = this.asSocket()) {
            is SocketAddr.V6 -> {
                val (addr) = matchVal as SocketAddr.V6
                addr
            }
            else -> null
        }

    /**
     * Returns the initialised storage bytes.
     */
    public open fun asBytes(): List<UByte> {
        // SAFETY: `self.storage` is a C struct which can always be treated a
        // slice of bytes. Furthermore, we ensure we don't read any uninitialised
        // bytes by using `self.len`.
        return linearSliceView(this.asPtr().cast(), this.len.toInt(), UnresolvedTypeLayout<SockAddrStorage>())
    }

    public open fun fmt(fmt: StringBuilder): Result<Unit, Error> {
        val f = DebugStruct(fmt, "SockAddr")
        f.field("ss_len", this.storage.ssLen)
        return f.field("ss_family", this.storage.ssFamily).field("len", this.len).finish()
    }

    public open fun eq(other: SockAddr): Boolean = this.asBytes() == other.asBytes()

    public override fun hashCode(): Int {
        var state = 0
        state = 31 * state + (this.asBytes()).hashCode()
        return state
    }

    public companion object {
        /**
         * Create a `SockAddr` from the underlying storage and its length.
         *
         * # Safety
         *
         * Caller must ensure that the address family and length match the type of
         * storage address. For example if `storage.ssFamily` is set to `AF_INET`
         * the `storage` must be initialised as `sockaddrIn`, setting the content
         * and length appropriately.
         *
         * # Examples
         *
         * ```kotlin
         * import io.github.kotlinmania.libc.getsockname
         * import io.github.kotlinmania.rustlang.core.io.error.Error
         * import io.github.kotlinmania.rustlang.core.result.Result
         * import io.github.kotlinmania.rustlang.std.os.fd.AsRawFd
         * import socket2.Domain
         * import socket2.SockAddr
         * import socket2.SockAddrStorage
         * import socket2.Socket
         * import socket2.Type
         *
         * val socket = when (val tryResult = Socket.new(Domain.IPV4, Type.STREAM, null)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err(tryResult.errValue()) }
         * // Initialise a `SocketAddr` by calling `getsockname(2)`.
         * var addrStorage = SockAddrStorage.zeroed()
         * var len = addrStorage.sizeOf()
         * // The `getsockname(2)` system call will initialize `storage` for
         * // us, setting `len` to the correct length.
         * val res = getsockname(socket.asRawFd(), addrStorage.viewAs(), len)
         * if (res == -1) {
         *     return Result.Err(Error.lastOsError())
         * }
         * val address = SockAddr.new(addrStorage, len)
         * return Result.Ok<Unit, Error>(Unit)
         * ```
         */
        public fun new(storage: SockAddrStorage, len: SocklenT): SockAddr = SockAddr(storage = storage.storage, len = len)

        /**
         * Initialise a `SockAddr` by calling the function `init`.
         *
         * The type of the address storage and length passed to the function `init`
         * is OS/architecture specific.
         *
         * The address is zeroed before `init` is called and is thus valid to
         * dereference and read from. The length initialised to the maximum length
         * of the storage.
         *
         * # Safety
         *
         * Caller must ensure that the address family and length match the type of
         * storage address. For example if `storage.ssFamily` is set to `AF_INET`
         * the `storage` must be initialised as `sockaddrIn`, setting the content
         * and length appropriately.
         *
         * # Examples
         *
         * ```kotlin
         * import io.github.kotlinmania.libc.getsockname
         * import io.github.kotlinmania.rustlang.core.io.error.Error
         * import io.github.kotlinmania.rustlang.core.result.Result
         * import io.github.kotlinmania.rustlang.std.os.fd.AsRawFd
         * import socket2.Domain
         * import socket2.SockAddr
         * import socket2.Socket
         * import socket2.Type
         *
         * val socket = when (val tryResult = Socket.new(Domain.IPV4, Type.STREAM, null)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err(tryResult.errValue()) }
         * // Initialise a `SocketAddr` by calling `getsockname(2)`.
         * val (_, address) = when (val tryResult = SockAddr.tryInit({ addrStorage, len ->
         *     // The `getsockname(2)` system call will initialize `storage` for
         *     // us, setting `len` to the correct length.
         *     if (getsockname(socket.asRawFd(), addrStorage.cast(), len) == -1) {
         *         Result.Err(Error.lastOsError())
         *     } else {
         *         Result.Ok(Unit)
         *     }
         * })) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Unit, Error>(tryResult.errValue()) }
         * return Result.Ok<Unit, Error>(Unit)
         * ```
         */
        public fun <T> tryInit(init: (MutPtr, MutPtr) -> Result<T, io.github.kotlinmania.rustlang.core.io.error.Error>): Result<Pair<T, SockAddr>, io.github.kotlinmania.rustlang.core.io.error.Error> {
            val STORAGE_SIZE: SocklenT = sizeOf<SockaddrStorage>(typeLayoutT = UnresolvedTypeLayout<SockaddrStorage>()).toUInt()
            // NOTE: `SockAddr.unix` depends on the storage being zeroed before
            // calling `init`.
            // NOTE: calling `recvfrom` with an empty buffer also depends on the
            // storage being zeroed before calling `init` as the OS might not
            // initialise it.
            val localStorageL204C8 = AddressableLocal(SockAddrStorage.zeroed(), UnresolvedTypeLayout<SockAddrStorage>())
            val storage by localStorageL204C8
            val len = STORAGE_SIZE
            return init(RustMutableReference(localStorageL204C8.asMutPtr(), localStorageL204C8.layout), len).map({ res ->
                check(len <= STORAGE_SIZE) { "overflown address storage" }
                Pair(res, SockAddr.new(storage, len))
            })
        }

        /**
         * Constructs a `SockAddr` with the family `AF_UNIX` and the provided path.
         *
         * Returns an error if the path is longer than `SUN_LEN`.
         */
        public fun unix(path: Path): Result<SockAddr, io.github.kotlinmania.rustlang.core.io.error.Error> = unixSockaddr(path)

        public fun from(addr: SocketAddr): SockAddr =
            when (addr) {
                is SocketAddr.V4 -> {
                    val (addr1) = addr
                    addr1.into()
                }
                is SocketAddr.V6 -> {
                    val (addr2) = addr
                    addr2.into()
                }
            }

        public fun from(addr: SocketAddrV4): SockAddr {
            // SAFETY: a `sockaddrStorage` of all zeros is valid.
            var storage = SockAddr()
            val len = run {
                val storage1 = rustDerefPtr<SockaddrIn>(addrOfMut(storage).cast())
                storage1.sinFamily = AF_INET.toUShort()
                storage1.sinPort = addr.port().toBe()
                storage1.sinAddr = toInAddr(addr.ip())
                storage1.sinZero = SockAddr.default()
                sizeOf<SockaddrIn>(typeLayoutT = UnresolvedTypeLayout<SockaddrIn>()).toUInt()
            }
            run {
                storage.ssLen = len.toUByte()
            }
            return SockAddr(storage = storage, len = len)
        }

        public fun from(addr: SocketAddrV6): SockAddr {
            // SAFETY: a `sockaddrStorage` of all zeros is valid.
            var storage = SockAddr()
            val len = run {
                val storage1 = rustDerefPtr<SockaddrIn6>(addrOfMut(storage).cast())
                storage1.sin6Family = AF_INET6.toUShort()
                storage1.sin6Port = addr.port().toBe()
                storage1.sin6Addr = toIn6Addr(addr.ip())
                storage1.sin6Flowinfo = addr.flowinfo()
                run {
                    storage1.sin6ScopeId = addr.scopeId()
                }
                run {
                    storage1.anonymous = SockaddrIn60(sin6ScopeId = addr.scopeId())
                }
                sizeOf<SockaddrIn6>(typeLayoutT = UnresolvedTypeLayout<SockaddrIn6>()).toUInt()
            }
            run {
                storage.ssLen = len.toUByte()
            }
            return SockAddr(storage = storage, len = len)
        }
    }
}
