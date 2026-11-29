package io.github.kotlinmania.socket2

import io.github.kotlinmania.libc.COpaquePointer
import io.github.kotlinmania.libc.new.musl.sys.Msghdr
import io.github.kotlinmania.libc.unix.Iovec
import io.github.kotlinmania.rustlang.core.mem.asMutPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr

/**
 * Configuration of a mutable message-header receive system call.
 *
 * Wraps [Msghdr] on Unix and scatter-gather receive descriptors on Windows.
 * Also see [MsgHdr] for the immutable variant used by [Socket.sendmsg].
 */
public class MsgHdrMut private constructor(
    private var inner: Msghdr?,
    private var addrHolder: SockAddr? = null,
    private var buffers: List<MaybeUninitSlice> = emptyList(),
    private var controlBuffer: ByteArray? = null,
    private var namePtr: MutPtr = MutPtr(0L),
    private var controlPtr: MutPtr = MutPtr(0L),
) {
    public companion object {
        /**
         * Create a new [MsgHdrMut] with all empty/zero fields.
         */
        public fun new(): MsgHdrMut =
            MsgHdrMut(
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
     * Returns the mutable [MutPtr] pointing to the configured source address buffer, or null pointer.
     */
    public fun addrMutPtr(): MutPtr = namePtr

    /**
     * Returns the mutable [MutPtr] pointing to the configured ancillary control buffer, or null pointer.
     */
    public fun controlMutPtr(): MutPtr = controlPtr

    /**
     * Returns the source [SockAddr] populated by [Socket.recvmsg] when [withAddr] was configured.
     */
    public fun receivedAddr(): SockAddr? = addrHolder

    /**
     * Set the mutable address buffer to receive the sender address of the message.
     */
    public fun withAddr(addr: SockAddr): MsgHdrMut {
        val current = inner
        checkNotNull(current) { "MsgHdrMut already consumed" }
        val storageBytes = addr.asStorageBytes()
        val ptr = storageBytes.asMutPtr()
        addrHolder = addr
        namePtr = ptr
        inner =
            current.copy(
                msgName = COpaquePointer(ptr.rawAddress),
                msgNamelen = addr.len(),
            )
        return this
    }

    /**
     * Set the mutable scatter-gather buffer(s) of the message.
     */
    public fun withBuffers(bufs: List<MaybeUninitSlice>): MsgHdrMut {
        val current = inner
        checkNotNull(current) { "MsgHdrMut already consumed" }
        val firstIov =
            bufs.firstOrNull()?.let { slice ->
                val ptr = slice.asMutPtr()
                Iovec(
                    iovBase = COpaquePointer(ptr.rawAddress),
                    iovLen = slice.size.toULong(),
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
     * Set the mutable ancillary control buffer of the message.
     */
    public fun withControl(buf: ByteArray): MsgHdrMut {
        val current = inner
        checkNotNull(current) { "MsgHdrMut already consumed" }
        val ptr = buf.asMutPtr()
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
     * Returns the [RecvFlags] recorded on this message header.
     */
    public fun flags(): RecvFlags {
        val current = inner
        checkNotNull(current) { "MsgHdrMut already consumed" }
        return RecvFlags(current.msgFlags)
    }

    /**
     * Gets the number of bytes written to the ancillary control buffer.
     */
    public fun controlLen(): Int {
        val current = inner
        checkNotNull(current) { "MsgHdrMut already consumed" }
        return current.msgControllen.toInt()
    }

    internal fun wantsAddress(): Boolean {
        val currentAddr = addrHolder
        return currentAddr != null
    }

    internal fun peekBuffers(): List<MaybeUninitSlice> = buffers

    internal fun peekControl(): ByteArray? = controlBuffer

    internal fun recordReceiveOutcome(
        sender: SockAddr?,
        msgFlags: Int,
        controlBytesLen: Int,
    ) {
        val current = inner ?: return
        val currentAddr = addrHolder
        if (sender != null && currentAddr != null) {
            addrHolder = sender
        }
        inner =
            current.copy(
                msgNamelen = sender?.len() ?: current.msgNamelen,
                msgControllen = controlBytesLen.coerceAtLeast(0).toUInt(),
                msgFlags = msgFlags,
            )
    }

    /**
     * Consumes the [MsgHdrMut] and returns the configured buffers.
     */
    internal fun consumeBuffers(): List<MaybeUninitSlice> {
        val current = inner
        checkNotNull(current) { "MsgHdrMut already consumed" }
        inner = null
        return buffers
    }

    /**
     * Formats this mutable message header for debugging.
     */
    public fun fmt(): String = toString()

    override fun toString(): String = "MsgHdrMut"
}
