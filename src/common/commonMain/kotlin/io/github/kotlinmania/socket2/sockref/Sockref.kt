// port-lint: source sockref.rs
package io.github.kotlinmania.socket2.sockref

import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.marker.PhantomData
import io.github.kotlinmania.rustlang.core.mem.manuallydrop.ManuallyDrop
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.std.os.fd.AsFd
import io.github.kotlinmania.rustlang.std.os.windows.io.AsSocket
import io.github.kotlinmania.socket2.socket.Socket
import io.github.kotlinmania.windowssys.windows.Win32

// Don't use intra-doc links because they won't build on every platform.

/**
 * A reference to a [Socket] that can be used to configure socket types other
 * than the `Socket` type itself.
 *
 * This allows for example a [TcpStream], found in the standard library, to
 * be configured using all the additional methods found in the [Socket] API.
 *
 * `SockRef` can be created from any socket type that implements [AsFd]
 * (Unix) or [AsSocket] (Windows) using the [From] implementation.
 *
 * [AsFd]: https://doc.rust-lang.org/stable/std/os/fd/trait.AsFd.html
 * [AsSocket]: https://doc.rust-lang.org/stable/std/os/windows/io/trait.AsSocket.html
 *
 * # Examples
 *
 * Below is an example of converting a [TcpStream] into a [SockRef].
 *
 * ```kotlin
 * import io.github.kotlinmania.rustlang.core.result.Result
 * import io.github.kotlinmania.rustlang.std.net.SocketAddr
 * import io.github.kotlinmania.rustlang.std.net.TcpStream
 * import socket2.SockRef
 *
 * // Create `TcpStream` from the standard library.
 * val address: SocketAddr = when (val tryResult = "127.0.0.1:1234".parse(SocketAddr.parse)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err(tryResult.errValue()) }
 * val stream = when (val tryResult = TcpStream.connect(address)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err(tryResult.errValue()) }
 * // Create a `SockRef`erence to the stream.
 * val socketRef = SockRef.from(stream)
 * // Use `Socket.setTcpNodelay` on the stream.
 * when (val tryResult = socketRef.setTcpNodelay(true)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err(tryResult.errValue()) }
 * drop(socketRef)
 * check(when (val tryResult = stream.nodelay()) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err(tryResult.errValue()) } == true)
 * return Result.Ok(Unit)
 * ```
 */
public open class SockRef internal constructor(
    socketCtorArg: ManuallyDrop<Socket>,
    lifetimeCtorArg: PhantomData<Socket>,
) {
    /**
     * Because this is a reference we don't own the `Socket`, however `Socket`
     * closes itself when dropped, so we use `ManuallyDrop` to prevent it from
     * closing itself.
     */
    public var socket: ManuallyDrop<Socket> = socketCtorArg
        internal set

    /**
     * Because we don't own the socket we need to ensure the socket remains
     * open while we have a "reference" to it, the scope `s` ensures this.
     */
    public var lifetime: PhantomData<Socket> = lifetimeCtorArg
        internal set

    public open fun deref(): Socket = this.socket.deref()

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "SockRef").field("raw", this.socket.deref().asRaw()).field("local_addr", this.socket.deref().localAddr().ok()).field("peer_addr", this.socket.deref().peerAddr().ok()).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object {
        public operator fun invoke(
            socket: ManuallyDrop<Socket>,
            lifetime: PhantomData<Socket>,
        ): SockRef = SockRef(
            socketCtorArg = socket,
            lifetimeCtorArg = lifetime,
        )
    }
}

/**
 * On Windows, a corresponding `From<implementation AsSocket>` implementation exists.
 */
/**
 * The caller must ensure `S` is actually a socket.
 */
public fun <S> fromSockRef(socket: S): SockRef where S : AsFd {
    val fd = socket.asFd().asRawFd()
    check(fd >= 0)
    return SockRef(socket = ManuallyDrop.new(Socket.fromRawFd(fd)), lifetime = PhantomData())
}

/**
 * On Unix, a corresponding `From<implementation AsFd>` implementation exists.
 */
/**
 * See the `From<implementation AsFd>` implementation.
 */
public fun <S> fromSockRefS(socket: S): SockRef where S : AsSocket {
    val socket1 = socket.asSocket().asRawSocket()
    check(socket1 != Win32.Networking.WinSock.INVALID_SOCKET)
    return SockRef(socket = ManuallyDrop.new(Socket.fromRawSocket(socket1)), lifetime = PhantomData())
}
