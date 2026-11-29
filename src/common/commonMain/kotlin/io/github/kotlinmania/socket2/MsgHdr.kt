package io.github.kotlinmania.socket2

import io.github.kotlinmania.libc.COpaquePointer
import io.github.kotlinmania.libc.new.musl.sys.Msghdr
import io.github.kotlinmania.libc.unix.Iovec
import io.github.kotlinmania.rustlang.core.mem.asPtr
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr

/**
 * Configuration of a message-header transmission system call.
 *
 * Wraps [Msghdr] on Unix and message scatter-gather descriptors on Windows.
 * Also see [MsgHdrMut] for the mutable variant used by [Socket.recvmsg].
 */
public class MsgHdr private constructor(
    private var inner: Msghdr?,
    private var targetAddress: SockAddr? = null,
    private var buffers: List<ByteArray> = emptyList(),
    private var controlBuffer: ByteArray? = null,
    private var namePtr: ConstPtr = ConstPtr(0L),
    private var controlPtr: ConstPtr = ConstPtr(0L),
) {
    public companion object {
        /**
         * Create a new [MsgHdr] with all empty/zero fields.
         */
        public fun new(): MsgHdr =
            MsgHdr(
                Msghdr(
                    msgName = null,
                    msgNamelen = 0u,
                    msgIov = null,
                    msgIovlen = 0,
                    msgControl = null,
                    msgControllen = 0u,
                    msgFlags = 0,
                ),
            )
    }

    /**
     * Returns the raw [ConstPtr] pointing to the configured destination address storage, or null pointer.
     */
    public fun addrPtr(): ConstPtr = namePtr

    /**
     * Returns the raw [ConstPtr] pointing to the configured ancillary control buffer, or null pointer.
     */
    public fun controlPtr(): ConstPtr = controlPtr

    /**
     * Set the destination address (name) of the message.
     */
    public fun withAddr(addr: SockAddr): MsgHdr {
        val current = inner
        checkNotNull(current) { "MsgHdr already consumed" }
        val storageBytes = addr.asStorageBytes()
        val ptr = storageBytes.asPtr()
        targetAddress = addr
        namePtr = ptr
        inner =
            current.copy(
                msgName = COpaquePointer(ptr.rawAddress),
                msgNamelen = addr.len(),
            )
        return this
    }

    /**
     * Set the scatter-gather data buffer(s) of the message.
     */
    public fun withBuffers(bufs: List<ByteArray>): MsgHdr {
        val current = inner
        checkNotNull(current) { "MsgHdr already consumed" }
        val firstIov =
            bufs.firstOrNull()?.let { buf ->
                val ptr = buf.asPtr()
                Iovec(
                    iovBase = COpaquePointer(ptr.rawAddress),
                    iovLen = buf.size.toULong(),
                )
            }
        buffers = bufs
        inner =
            current.copy(
                msgIov = firstIov,
                msgIovlen = bufs.size,
            )
        return this
    }

    /**
     * Set the ancillary control buffer of the message.
     */
    public fun withControl(buf: ByteArray): MsgHdr {
        val current = inner
        checkNotNull(current) { "MsgHdr already consumed" }
        val ptr = buf.asPtr()
        controlBuffer = buf
        controlPtr = ptr
        inner =
            current.copy(
                msgControl = COpaquePointer(ptr.rawAddress),
                msgControllen = buf.size.toUInt(),
            )
        return this
    }

    /**
     * Set message transmission flags.
     */
    public fun withFlags(flags: Int): MsgHdr {
        val current = inner
        checkNotNull(current) { "MsgHdr already consumed" }
        inner = current.copy(msgFlags = flags)
        return this
    }

    internal fun peekAddress(): SockAddr? = targetAddress

    internal fun peekBuffers(): List<ByteArray> = buffers

    internal fun peekControl(): ByteArray? = controlBuffer

    internal fun peekFlags(): Int {
        val current = inner
        return current?.msgFlags ?: 0
    }

    /**
     * Consumes the [MsgHdr] and returns the configured buffers.
     */
    internal fun consumeBuffers(): List<ByteArray> {
        val current = inner
        checkNotNull(current) { "MsgHdr already consumed" }
        inner = null
        return buffers
    }

    /**
     * Formats this message header for debugging.
     */
    public fun fmt(): String = toString()

    override fun toString(): String = "MsgHdr"
}
