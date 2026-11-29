package io.github.kotlinmania.socket2

import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.asMutPtr
import io.github.kotlinmania.rustlang.core.mem.asPtr
import io.github.kotlinmania.rustlang.core.mem.maybeuninit.MaybeUninit
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr

/**
 * A byte slice wrapper that models uninitialized receive capacity.
 *
 * Used for scatter-gather receive operations ([Socket.recvmsg], [Socket.recvVectored],
 * and [Socket.recvFromVectored]) backed by [ByteArray] storage and [MaybeUninit] cells.
 */
public class MaybeUninitSlice(
    /**
     * The underlying byte buffer.
     */
    public val buffer: ByteArray,
) {
    /**
     * Creates a new [MaybeUninitSlice] allocating a buffer of [size] bytes.
     */
    public constructor(size: Int) : this(ByteArray(size))

    /**
     * Gets the size of the buffer in bytes.
     */
    public val size: Int
        get() = buffer.size

    /**
     * Returns a read-only [ConstPtr] into this slice's backing bytes.
     */
    public fun asPtr(): ConstPtr = buffer.asPtr()

    /**
     * Returns a mutable [MutPtr] into this slice's backing bytes.
     */
    public fun asMutPtr(): MutPtr = buffer.asMutPtr()

    /**
     * Views each byte in this slice as a [MaybeUninit] cell.
     */
    public fun asMaybeUninitBytes(): List<MaybeUninit<UByte>> =
        List(buffer.size) { index ->
            MaybeUninit.new(buffer[index].toUByte(), PrimitiveLayouts.U8)
        }

    /**
     * Gets a view of this buffer as a [ByteArray].
     */
    public fun asSlice(): ByteArray = buffer

    /**
     * Gets a mutable view of this buffer as a [ByteArray].
     */
    public fun asMutSlice(): ByteArray = buffer

    /**
     * Dereferences this buffer into a [ByteArray].
     */
    public fun deref(): ByteArray = buffer

    /**
     * Mutably dereferences this buffer into a [ByteArray].
     */
    public fun derefMut(): ByteArray = buffer

    /**
     * Formats this slice for debugging.
     */
    public fun fmt(): String = toString()

    override fun toString(): String = "MaybeUninitSlice(size=$size)"

    public companion object {
        /**
         * Creates a new [MaybeUninitSlice] wrapping [buf].
         */
        public fun new(buf: ByteArray): MaybeUninitSlice = MaybeUninitSlice(buf)

        /**
         * Creates a new [MaybeUninitSlice] from initialized or uninitialized [MaybeUninit] byte cells.
         */
        public fun fromMaybeUninit(cells: List<MaybeUninit<*>>): MaybeUninitSlice {
            val out = ByteArray(cells.size)
            for (i in cells.indices) {
                out[i] =
                    when (val v = cells[i].assumeInit()) {
                        is UByte -> v.toByte()
                        is Byte -> v
                        is Number -> v.toByte()
                        else -> 0
                    }
            }
            return MaybeUninitSlice(out)
        }
    }

    /**
     * Target marker type for dereference operations.
     */
    public interface Target
}
