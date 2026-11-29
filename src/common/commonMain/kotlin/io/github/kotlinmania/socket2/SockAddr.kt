// port-lint: source sockaddr.rs
package io.github.kotlinmania.socket2

import io.github.kotlinmania.libc.unix.bsd.apple.AF_INET
import io.github.kotlinmania.libc.unix.bsd.apple.AF_INET6
import io.github.kotlinmania.libc.unix.bsd.apple.AF_UNIX
import io.github.kotlinmania.libc.unix.bsd.apple.AF_VSOCK
import io.github.kotlinmania.libc.unix.linuxlike.SockaddrStorage
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.mem.asMutPtr
import io.github.kotlinmania.rustlang.core.mem.asPtr
import io.github.kotlinmania.rustlang.core.mem.kmBytesLoadU32Le
import io.github.kotlinmania.rustlang.core.mem.kmBytesStoreU32Le
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr

/**
 * Callback interface for initializing a [SockAddrStorage] and returning the initialized byte length.
 */
public fun interface SockAddrInitializer {
    public fun initialize(storage: SockAddrStorage): UInt
}

/**
 * Raw socket address storage container corresponding to OS [SockaddrStorage].
 *
 * Intended for direct calls to low-level socket address syscalls; see [SockAddr.new] and [SockAddr.tryInit].
 */
public data class SockAddrStorage(
    internal val storage: SockaddrStorage,
) {
    public companion object {
        /**
         * Construct a new storage containing all zeros.
         */
        public fun zeroed(): SockAddrStorage =
            SockAddrStorage(
                SockaddrStorage(
                    ssFamily = 0u,
                    ssPad2 = ByteArray(118),
                ),
            )
    }

    /**
     * Returns the total byte capacity of this storage (128 bytes).
     */
    public fun sizeOf(): UInt = 128u

    /**
     * Serializes this 128-byte storage into a contiguous native-layout byte array.
     */
    public fun asStorageBytes(): ByteArray {
        val out = ByteArray(128)
        val fam = storage.ssFamily.toInt()
        out[0] = (fam and 0xFF).toByte()
        out[1] = ((fam ushr 8) and 0xFF).toByte()
        val copyLen = minOf(storage.ssPad2.size, 126)
        storage.ssPad2.copyInto(out, destinationOffset = 2, startIndex = 0, endIndex = copyLen)
        return out
    }

    /**
     * Returns a read-only [ConstPtr] over a 128-byte storage representation.
     */
    public fun asStoragePtr(): ConstPtr = asStorageBytes().asPtr()

    /**
     * Returns a mutable [MutPtr] over a 128-byte storage representation.
     */
    public fun asStorageMutPtr(): MutPtr = asStorageBytes().asMutPtr()

    @PublishedApi
    internal fun storageCandidate(): Any = storage

    /**
     * Views this storage buffer as a reified address representation [T].
     */
    public inline fun <reified T> viewAs(): T =
        when (val candidate = storageCandidate()) {
            is T -> candidate
            else -> throw ClassCastException("Cannot view SockAddrStorage as requested type")
        }

    /**
     * Decodes a typed value from this storage using an explicit [TypeLayout].
     */
    public inline fun <reified T> viewAsLayout(layout: TypeLayout<T>): T = layout.readBytes(asStorageBytes(), 0)

    /**
     * Formats this storage for debugging.
     */
    public fun fmt(): String = toString()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as SockAddrStorage
        if (storage.ssFamily != other.storage.ssFamily) return false
        if (!storage.ssPad2.contentEquals(other.storage.ssPad2)) return false
        return true
    }

    override fun hashCode(): Int {
        var result = storage.ssFamily.hashCode()
        result = 31 * result + storage.ssPad2.contentHashCode()
        return result
    }
}

/**
 * The address of a socket.
 *
 * [SockAddr] converts to and from [SocketAddr] ([SocketAddr.V4] and [SocketAddr.V6]),
 * Unix domain paths, and VSOCK addresses.
 */
@ConsistentCopyVisibility
public data class SockAddr internal constructor(
    internal val storage: SockaddrStorage,
    private val length: UInt,
) {
    public companion object {
        /**
         * Create a [SockAddr] from the underlying storage and its byte length.
         */
        public fun new(
            storage: SockAddrStorage,
            len: UInt,
        ): SockAddr = SockAddr(storage.storage, len)

        /**
         * Constructs a [SockAddr] in the Unix domain (`AF_UNIX`) for [path].
         */
        public fun unix(path: String): Result<SockAddr> = sockAddrUnix(path)

        /**
         * Constructs a [SockAddr] in the VSOCK domain (`AF_VSOCK`) for [cid] and [port].
         */
        public fun vsock(
            cid: UInt,
            port: UInt,
        ): SockAddr {
            val padding = ByteArray(118)
            // VSOCK address layout after 2-byte family header: u16 reserved1 (0..1), u32 port (2..5), u32 cid (6..9)
            kmBytesStoreU32Le(padding, 2, port)
            kmBytesStoreU32Le(padding, 6, cid)
            return SockAddr(
                SockaddrStorage(
                    ssFamily = AF_VSOCK.toUShort(),
                    ssPad2 = padding,
                ),
                16u,
            )
        }

        /**
         * Converts a [SocketAddr] into a [SockAddr].
         */
        public fun from(addr: SocketAddr): SockAddr = addr.toSockAddr()

        /**
         * Converts a [SocketAddr.V4] into a [SockAddr].
         */
        public fun from(addr: SocketAddr.V4): SockAddr = addr.toSockAddr()

        /**
         * Converts a [SocketAddr.V6] into a [SockAddr].
         */
        public fun from(addr: SocketAddr.V6): SockAddr = addr.toSockAddr()

        /**
         * Initialize a [SockAddr] using a SAM [SockAddrInitializer].
         */
        public fun initStorage(initializer: SockAddrInitializer): SockAddr {
            val storage = SockAddrStorage.zeroed()
            val initializedLen = initializer.initialize(storage)
            return new(storage, initializedLen)
        }

        /**
         * Initialize a [SockAddr] by passing a zeroed storage and mutable length setter
         * to [init].
         */
        public inline fun <reified T> tryInit(
            crossinline init: (SockAddrStorage, (UInt) -> Unit) -> Result<T>,
        ): Result<Pair<T, SockAddr>> {
            val storage = SockAddrStorage.zeroed()
            var len = storage.sizeOf()
            return init(storage) { updated -> len = updated }.map { res ->
                Pair(res, new(storage, len))
            }
        }
    }

    /**
     * Returns this address's raw family identifier.
     */
    public fun family(): UShort = storage.ssFamily

    /**
     * Returns this address's [Domain].
     */
    public fun domain(): Domain = Domain(storage.ssFamily.toInt())

    /**
     * Returns the size of this address in bytes.
     */
    public fun len(): UInt = length

    /**
     * Returns a copy of this [SockAddr] with its length updated to [length].
     */
    public fun setLength(length: UInt): SockAddr = SockAddr(storage, length)

    /**
     * Returns the underlying [SockAddrStorage].
     */
    public fun asStorage(): SockAddrStorage = SockAddrStorage(storage)

    /**
     * Returns the underlying [SockAddrStorage] handle.
     */
    public fun asPtr(): SockAddrStorage = asStorage()

    /**
     * Returns a read-only [ConstPtr] into a 128-byte native storage representation.
     */
    public fun asRawPtr(): ConstPtr = asStorageBytes().asPtr()

    /**
     * Returns the 128-byte storage bytes of this address.
     */
    public fun asStorageBytes(): ByteArray = asStorage().asStorageBytes()

    /**
     * Returns the payload bytes following the 2-byte address family header.
     */
    public fun asBytes(): ByteArray = storage.ssPad2

    /**
     * Formats this address for debugging.
     */
    public fun fmt(): String = toString()

    /**
     * Returns true if this address is in the IPv4 (`AF_INET`) family.
     */
    public fun isIpv4(): Boolean = storage.ssFamily == AF_INET.toUShort()

    /**
     * Returns true if this address is in the IPv6 (`AF_INET6`) family.
     */
    public fun isIpv6(): Boolean = storage.ssFamily == AF_INET6.toUShort()

    /**
     * Returns true if this address is in the Unix domain (`AF_UNIX`) family.
     */
    public fun isUnix(): Boolean = storage.ssFamily == AF_UNIX.toUShort()

    /**
     * Returns true if this address is in the VSOCK (`AF_VSOCK`) family.
     */
    public fun isVsock(): Boolean = storage.ssFamily == AF_VSOCK.toUShort()

    /**
     * Returns `(cid, port)` if this is a VSOCK address, otherwise null.
     */
    public fun asVsockAddress(): Pair<UInt, UInt>? {
        if (!isVsock() || storage.ssPad2.size < 10) return null
        val port = kmBytesLoadU32Le(storage.ssPad2, 2)
        val cid = kmBytesLoadU32Le(storage.ssPad2, 6)
        return Pair(cid, port)
    }

    /**
     * Returns true if this address is an unnamed `AF_UNIX` address.
     */
    public fun isUnnamed(): Boolean {
        if (!isUnix()) return false
        val pathBytes = asBytes()
        return len() <= 2u || (pathBytes.isNotEmpty() && pathBytes[0] == 0.toByte() && len() <= 2u)
    }

    /**
     * Returns this address as a pathname string if it is a pathname `AF_UNIX` address, otherwise null.
     */
    public fun asPathname(): String? {
        if (!isUnix() || isUnnamed()) return null
        val pathBytes = asBytes()
        if (pathBytes.isEmpty() || pathBytes[0] == 0.toByte()) return null
        val maxPathLen = (len().toInt() - 2).coerceIn(0, pathBytes.size)
        val window = pathBytes.copyOfRange(0, maxPathLen)
        val nullIdx = window.indexOf(0.toByte())
        val effectiveBytes = if (nullIdx >= 0) window.copyOfRange(0, nullIdx) else window
        return if (effectiveBytes.isEmpty()) null else effectiveBytes.decodeToString()
    }

    /**
     * Returns the abstract-namespace bytes (excluding the leading null byte) if this is an
     * `AF_UNIX` abstract address, otherwise null.
     */
    public fun asAbstractNamespace(): ByteArray? {
        if (!isUnix() || isUnnamed()) return null
        val pathBytes = asBytes()
        val maxPathLen = (len().toInt() - 2).coerceIn(0, pathBytes.size)
        if (maxPathLen <= 1 || pathBytes[0] != 0.toByte()) return null
        return pathBytes.copyOfRange(1, maxPathLen)
    }

    /**
     * Converts this address to a [SocketAddr] if it is in the IPv4 or IPv6 family.
     */
    public fun asSocket(): SocketAddr? = asSocketPlatform()

    /**
     * Converts this address to a [SocketAddr.V4] if it is in the IPv4 family.
     */
    public fun asSocketIpv4(): SocketAddr.V4? =
        when (val addr = asSocket()) {
            is SocketAddr.V4 -> addr
            else -> null
        }

    /**
     * Alias for [asSocketIpv4].
     */
    public fun ipv4(): SocketAddr.V4? = asSocketIpv4()

    /**
     * Converts this address to a [SocketAddr.V6] if it is in the IPv6 family.
     */
    public fun asSocketIpv6(): SocketAddr.V6? =
        when (val addr = asSocket()) {
            is SocketAddr.V6 -> addr
            else -> null
        }

    /**
     * Alias for [asSocketIpv6].
     */
    public fun ipv6(): SocketAddr.V6? = asSocketIpv6()

    override fun toString(): String = "SockAddr(family=${storage.ssFamily}, len=$length)"

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as SockAddr
        if (length != other.length) return false
        if (storage.ssFamily != other.storage.ssFamily) return false
        if (!storage.ssPad2.contentEquals(other.storage.ssPad2)) return false
        return true
    }

    override fun hashCode(): Int {
        var result = storage.ssFamily.hashCode()
        result = 31 * result + storage.ssPad2.contentHashCode()
        result = 31 * result + length.hashCode()
        return result
    }

    /**
     * Tests equality with another [SockAddr].
     */
    public fun eq(other: SockAddr): Boolean = equals(other)

    /**
     * Computes the hash code of this [SockAddr].
     */
    public fun hash(): Int = hashCode()
}

/**
 * Socket address sum type representing IPv4 and IPv6 socket endpoints.
 */
public sealed class SocketAddr {
    public fun isIpv4(): Boolean = this is V4

    public fun isIpv6(): Boolean = this is V6

    /**
     * IPv4 socket address endpoint.
     */
    public data class V4(
        val address: String,
        val port: Int,
    ) : SocketAddr() {
        init {
            require(port in 0..65535) { "Port must be in range 0..65535" }
        }
    }

    /**
     * IPv6 socket address endpoint.
     */
    public data class V6(
        val address: String,
        val port: Int,
        val flow: UInt = 0u,
        val scope: UInt = 0u,
    ) : SocketAddr() {
        init {
            require(port in 0..65535) { "Port must be in range 0..65535" }
        }
    }
}

/**
 * Constructs a [SockAddr] in the `AF_UNIX` family for [path].
 */
public fun sockAddrUnix(path: String): Result<SockAddr> {
    val pathBytes = path.encodeToByteArray()

    // Abstract namespace paths start with a leading null byte and do not append a trailing NUL;
    // filesystem paths require a trailing NUL byte within the 108-byte pathname capacity.
    val isAbstract = pathBytes.isNotEmpty() && pathBytes[0] == 0.toByte()
    val maxAllowed = if (isAbstract) 108 else 107
    if (pathBytes.size > maxAllowed) {
        return Result.failure(
            IllegalArgumentException("Unix socket path too long: ${pathBytes.size} bytes (max $maxAllowed)"),
        )
    }

    val sunPath = ByteArray(108)
    pathBytes.copyInto(sunPath, 0, 0, pathBytes.size)

    val storage =
        SockaddrStorage(
            ssFamily = AF_UNIX.toUShort(),
            ssPad2 = sunPath + ByteArray(118 - 108),
        )

    val length =
        when {
            pathBytes.isEmpty() -> 2u
            isAbstract -> (2 + pathBytes.size).toUInt()
            else -> (2 + pathBytes.size + 1).toUInt()
        }
    return Result.success(SockAddr(storage, length))
}

internal fun parseIpv6Words(address: String): IntArray {
    val clean = address.substringBefore('%').trim()
    require(clean.isNotEmpty()) { "Invalid IPv6 address: $address" }
    val words = IntArray(8)
    if (clean == "::") {
        return words
    }
    val doubleColonIdx = clean.indexOf("::")
    if (doubleColonIdx >= 0) {
        val leftPart = clean.substring(0, doubleColonIdx)
        val rightPart = clean.substring(doubleColonIdx + 2)
        require(!rightPart.contains("::")) { "Invalid IPv6 address: $address" }
        val leftGroups = if (leftPart.isEmpty()) emptyList() else leftPart.split(':')
        val rightGroups = if (rightPart.isEmpty()) emptyList() else rightPart.split(':')
        require(leftGroups.size + rightGroups.size <= 8) { "Invalid IPv6 address: $address" }
        for (i in leftGroups.indices) {
            val w = leftGroups[i].toIntOrNull(16) ?: throw IllegalArgumentException("Invalid IPv6 group in $address")
            require(w in 0..0xFFFF) { "Invalid IPv6 group in $address" }
            words[i] = w
        }
        val rightStart = 8 - rightGroups.size
        for (i in rightGroups.indices) {
            val w = rightGroups[i].toIntOrNull(16) ?: throw IllegalArgumentException("Invalid IPv6 group in $address")
            require(w in 0..0xFFFF) { "Invalid IPv6 group in $address" }
            words[rightStart + i] = w
        }
    } else {
        val groups = clean.split(':')
        require(groups.size == 8) { "Invalid IPv6 address: $address" }
        for (i in 0 until 8) {
            val w = groups[i].toIntOrNull(16) ?: throw IllegalArgumentException("Invalid IPv6 group in $address")
            require(w in 0..0xFFFF) { "Invalid IPv6 group in $address" }
            words[i] = w
        }
    }
    return words
}

internal fun formatIpv6Words(addrBytes: ByteArray): String {
    val words = IntArray(8)
    for (i in 0 until 8) {
        words[i] = ((addrBytes[i * 2].toUByte().toInt() shl 8) or addrBytes[i * 2 + 1].toUByte().toInt())
    }
    var bestStart = -1
    var bestLen = 0
    var curStart = -1
    var curLen = 0
    for (i in 0 until 8) {
        if (words[i] == 0) {
            if (curStart < 0) {
                curStart = i
                curLen = 1
            } else {
                curLen++
            }
            if (curLen >= 2 && curLen > bestLen) {
                bestStart = curStart
                bestLen = curLen
            }
        } else {
            curStart = -1
            curLen = 0
        }
    }
    return buildString {
        var i = 0
        while (i < 8) {
            if (i == bestStart) {
                append("::")
                i += bestLen
                if (i >= 8) break
            } else {
                if (i > 0 && i != bestStart + bestLen) {
                    append(':')
                }
                append(words[i].toString(16))
                i++
            }
        }
    }
}

/**
 * Decodes a [SockAddr] into a [SocketAddr] if it is IPv4 or IPv6.
 */
public fun SockAddr.asSocketPlatform(): SocketAddr? =
    when {
        isIpv4() -> {
            val padding = storage.ssPad2
            if (padding.size < 6) {
                null
            } else {
                val port = ((padding[0].toUByte().toInt() shl 8) or padding[1].toUByte().toInt())
                val addr1 = padding[2].toUByte().toInt()
                val addr2 = padding[3].toUByte().toInt()
                val addr3 = padding[4].toUByte().toInt()
                val addr4 = padding[5].toUByte().toInt()

                SocketAddr.V4(
                    address = "$addr1.$addr2.$addr3.$addr4",
                    port = port,
                )
            }
        }

        isIpv6() -> {
            val padding = storage.ssPad2
            if (padding.size < 22) {
                null
            } else {
                val port = ((padding[0].toUByte().toInt() shl 8) or padding[1].toUByte().toInt())
                val flowInfo = kmBytesLoadU32Le(padding, 2)
                val addrBytes = padding.copyOfRange(6, 22)
                val scopeId = if (padding.size >= 26) kmBytesLoadU32Le(padding, 22) else 0u
                SocketAddr.V6(
                    address = formatIpv6Words(addrBytes),
                    port = port,
                    flow = flowInfo,
                    scope = scopeId,
                )
            }
        }

        else -> {
            null
        }
    }

/**
 * Converts a [SocketAddr] to a [SockAddr].
 */
public fun SocketAddr.toSockAddr(): SockAddr =
    when (this) {
        is SocketAddr.V4 -> {
            val parts = address.split('.')
            require(parts.size == 4) { "Invalid IPv4 address: $address" }
            val bytes = parts.map { it.toInt().also { v -> require(v in 0..255) } }

            val padding = ByteArray(118)
            padding[0] = (port shr 8).toByte()
            padding[1] = port.toByte()
            padding[2] = bytes[0].toByte()
            padding[3] = bytes[1].toByte()
            padding[4] = bytes[2].toByte()
            padding[5] = bytes[3].toByte()

            val storage =
                SockaddrStorage(
                    ssFamily = AF_INET.toUShort(),
                    ssPad2 = padding,
                )

            SockAddr(storage, 16u)
        }

        is SocketAddr.V6 -> {
            val words = parseIpv6Words(address)
            val addrBytes = ByteArray(16)
            for (i in 0 until 8) {
                addrBytes[i * 2] = (words[i] ushr 8).toByte()
                addrBytes[i * 2 + 1] = words[i].toByte()
            }

            val padding = ByteArray(118)
            padding[0] = (port shr 8).toByte()
            padding[1] = port.toByte()
            kmBytesStoreU32Le(padding, 2, flow)
            addrBytes.copyInto(padding, 6)
            kmBytesStoreU32Le(padding, 22, scope)

            val storage =
                SockaddrStorage(
                    ssFamily = AF_INET6.toUShort(),
                    ssPad2 = padding,
                )

            SockAddr(storage, 28u)
        }
    }
