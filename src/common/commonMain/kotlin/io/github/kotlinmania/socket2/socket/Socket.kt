// port-lint: source socket.rs
package io.github.kotlinmania.socket2.socket

import io.github.kotlinmania.libc.EINPROGRESS
import io.github.kotlinmania.libc.IPV6_MULTICAST_ALL
import io.github.kotlinmania.libc.IP_MULTICAST_ALL
import io.github.kotlinmania.libc.IP_TRANSPARENT
import io.github.kotlinmania.libc.SOCK_CLOEXEC
import io.github.kotlinmania.rustlang.alloc.io.read.Read
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.io.error.Error
import io.github.kotlinmania.rustlang.core.io.error.ErrorKind
import io.github.kotlinmania.rustlang.core.io.ioslice.IoSlice
import io.github.kotlinmania.rustlang.core.io.ioslice.IoSliceMut
import io.github.kotlinmania.rustlang.core.io.write.Write
import io.github.kotlinmania.rustlang.core.mem.maybeuninit.MaybeUninit
import io.github.kotlinmania.rustlang.core.mem.maybeuninit.sliceAsMaybeUninitMut
import io.github.kotlinmania.rustlang.core.mem.mutPtrFromRustCast
import io.github.kotlinmania.rustlang.core.mem.rustDerefPtr
import io.github.kotlinmania.rustlang.core.net.TcpListener
import io.github.kotlinmania.rustlang.core.net.TcpStream
import io.github.kotlinmania.rustlang.core.net.UdpSocket
import io.github.kotlinmania.rustlang.core.net.ipaddr.Ipv4Addr
import io.github.kotlinmania.rustlang.core.net.ipaddr.Ipv6Addr
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.time.Duration
import io.github.kotlinmania.rustlang.std.io.error.fromRawOsError
import io.github.kotlinmania.rustlang.std.net.Shutdown
import io.github.kotlinmania.socket2.Domain
import io.github.kotlinmania.socket2.MaybeUninitSlice
import io.github.kotlinmania.socket2.MsgHdrMut
import io.github.kotlinmania.socket2.Protocol
import io.github.kotlinmania.socket2.RecvFlags
import io.github.kotlinmania.socket2.TcpKeepalive
import io.github.kotlinmania.socket2.Type
import io.github.kotlinmania.socket2.sockaddr.SockAddr
import io.github.kotlinmania.socket2.sys.IPPROTO_IPV6
import io.github.kotlinmania.socket2.sys.IPPROTO_TCP
import io.github.kotlinmania.socket2.sys.IPV6_ADD_MEMBERSHIP
import io.github.kotlinmania.socket2.sys.IPV6_DROP_MEMBERSHIP
import io.github.kotlinmania.socket2.sys.IPV6_HDRINCL
import io.github.kotlinmania.socket2.sys.IPV6_MULTICAST_HOPS
import io.github.kotlinmania.socket2.sys.IPV6_MULTICAST_IF
import io.github.kotlinmania.socket2.sys.IPV6_MULTICAST_LOOP
import io.github.kotlinmania.socket2.sys.IPV6_RECVHOPLIMIT
import io.github.kotlinmania.socket2.sys.IPV6_RECVTCLASS
import io.github.kotlinmania.socket2.sys.IPV6_UNICAST_HOPS
import io.github.kotlinmania.socket2.sys.IPV6_V6ONLY
import io.github.kotlinmania.socket2.sys.IP_ADD_MEMBERSHIP
import io.github.kotlinmania.socket2.sys.IP_ADD_SOURCE_MEMBERSHIP
import io.github.kotlinmania.socket2.sys.IP_DROP_MEMBERSHIP
import io.github.kotlinmania.socket2.sys.IP_DROP_SOURCE_MEMBERSHIP
import io.github.kotlinmania.socket2.sys.IP_HDRINCL
import io.github.kotlinmania.socket2.sys.IP_MULTICAST_IF
import io.github.kotlinmania.socket2.sys.IP_MULTICAST_LOOP
import io.github.kotlinmania.socket2.sys.IP_MULTICAST_TTL
import io.github.kotlinmania.socket2.sys.IP_RECVTOS
import io.github.kotlinmania.socket2.sys.IP_TOS
import io.github.kotlinmania.socket2.sys.IP_TTL
import io.github.kotlinmania.socket2.sys.IpMreq
import io.github.kotlinmania.socket2.sys.IpMreqSource
import io.github.kotlinmania.socket2.sys.Ipv6Mreq
import io.github.kotlinmania.socket2.sys.Linger
import io.github.kotlinmania.socket2.sys.MSG_OOB
import io.github.kotlinmania.socket2.sys.MSG_PEEK
import io.github.kotlinmania.socket2.sys.SO_BROADCAST
import io.github.kotlinmania.socket2.sys.SO_ERROR
import io.github.kotlinmania.socket2.sys.SO_KEEPALIVE
import io.github.kotlinmania.socket2.sys.SO_LINGER
import io.github.kotlinmania.socket2.sys.SO_OOBINLINE
import io.github.kotlinmania.socket2.sys.SO_PASSCRED
import io.github.kotlinmania.socket2.sys.SO_PRIORITY
import io.github.kotlinmania.socket2.sys.SO_RCVBUF
import io.github.kotlinmania.socket2.sys.SO_RCVTIMEO
import io.github.kotlinmania.socket2.sys.SO_REUSEADDR
import io.github.kotlinmania.socket2.sys.SO_SNDBUF
import io.github.kotlinmania.socket2.sys.SO_SNDTIMEO
import io.github.kotlinmania.socket2.sys.SO_TYPE
import io.github.kotlinmania.socket2.sys.TCP_KEEPCNT
import io.github.kotlinmania.socket2.sys.TCP_KEEPINTVL
import io.github.kotlinmania.socket2.sys.TCP_NODELAY
import io.github.kotlinmania.socket2.sys.unix.Bool
import io.github.kotlinmania.socket2.sys.unix.RawSocket
import io.github.kotlinmania.socket2.sys.unix.accept
import io.github.kotlinmania.socket2.sys.unix.fromInAddr
import io.github.kotlinmania.socket2.sys.unix.getpeername
import io.github.kotlinmania.socket2.sys.unix.getsockname
import io.github.kotlinmania.socket2.sys.unix.getsockopt
import io.github.kotlinmania.socket2.sys.unix.pollConnect
import io.github.kotlinmania.socket2.sys.unix.recv
import io.github.kotlinmania.socket2.sys.unix.recvFrom
import io.github.kotlinmania.socket2.sys.unix.recvFromVectored
import io.github.kotlinmania.socket2.sys.unix.recvVectored
import io.github.kotlinmania.socket2.sys.unix.send
import io.github.kotlinmania.socket2.sys.unix.sendTo
import io.github.kotlinmania.socket2.sys.unix.sendToVectored
import io.github.kotlinmania.socket2.sys.unix.sendVectored
import io.github.kotlinmania.socket2.sys.unix.setTimeoutOpt
import io.github.kotlinmania.socket2.sys.unix.setsockopt
import io.github.kotlinmania.socket2.sys.unix.socket
import io.github.kotlinmania.socket2.sys.unix.socketAsRaw
import io.github.kotlinmania.socket2.sys.unix.socketFromRaw
import io.github.kotlinmania.socket2.sys.unix.socketIntoRaw
import io.github.kotlinmania.socket2.sys.unix.socketpair
import io.github.kotlinmania.socket2.sys.unix.timeoutOpt
import io.github.kotlinmania.socket2.sys.unix.toIn6Addr
import io.github.kotlinmania.socket2.sys.unix.toInAddr
import io.github.kotlinmania.socket2.sys.unix.toMreqn
import io.github.kotlinmania.socket2.sys.windows.CInt
import io.github.kotlinmania.socket2.sys.windows.IPPROTO_IP
import io.github.kotlinmania.socket2.sys.windows.SOL_SOCKET

/**
 * Owned wrapper around a system socket.
 *
 * This type simply wraps an instance of a file descriptor (`cInt`) on Unix
 * and an instance of `SOCKET` on Windows. This is the main type exported by
 * this crate and is intended to mirror the raw semantics of sockets on
 * platforms as closely as possible. Almost all methods correspond to
 * precisely one libc or OS API call which is essentially just a "Rustic
 * translation" of what's below.
 *
 * ## Converting to and from other types
 *
 * This type can be freely converted into the network primitives provided by
 * the standard library, such as [TcpStream] or [UdpSocket], using the
 * [From] trait, see the example below.
 *
 * # Notes
 *
 * Some methods that set options on `Socket` require two system calls to set
 * their options without overwriting previously set options. We do this by
 * first getting the current settings, applying the desired changes, and then
 * updating the settings. This means that the operation is **not** atomic. This
 * can lead to a data race when two threads are changing options in parallel.
 *
 * # Examples
 * ```kotlin
 * import io.github.kotlinmania.rustlang.core.result.Result
 * import io.github.kotlinmania.rustlang.std.net.SocketAddr
 * import io.github.kotlinmania.rustlang.std.net.TcpListener
 * import socket2.Domain
 * import socket2.Socket
 * import socket2.Type
 *
 * // create a TCP listener
 * val socket = when (val tryResult = Socket.new(Domain.IPV6, Type.STREAM, null)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err(tryResult.errValue()) }
 * val address: SocketAddr = "[::1]:12345".parse().unwrap()
 * val address1 = address.into()
 * when (val tryResult = socket.bind(address1)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err(tryResult.errValue()) }
 * when (val tryResult = socket.listen(128)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err(tryResult.errValue()) }
 * val listener: TcpListener = socket.into()
 * // ...
 * return Result.Ok(Unit)
 * ```
 */
public open class Socket(
    public var inner: io.github.kotlinmania.socket2.sys.unix.Socket,
) : Read<Socket>, Write<Socket> {
    public override fun byRef(): Socket = this

    public open fun asRaw(): RawSocket = socketAsRaw(this.inner)

    public open fun intoRaw(): RawSocket = socketIntoRaw(this.inner)

    /**
     * Binds this socket to the specified address.
     *
     * This function directly corresponds to the `bind(2)` function on Windows
     * and Unix.
     */
    public open fun bind(address: ConstPtr): Result<Unit, Error> = io.github.kotlinmania.socket2.sys.unix.bind(this.asRaw(), address)

    // Socket.setNoPeercred

    /**
     * Initiate a connection on this socket to the specified address.
     *
     * This function directly corresponds to the `connect(2)` function on
     * Windows and Unix.
     *
     * An error will be returned if `listen` or `connect` has already been
     * called on this builder.
     *
     * # Notes
     *
     * When using a non-blocking connect (by setting the socket into
     * non-blocking mode before calling this function), socket option can't be
     * set *while connecting*. This will cause errors on Windows. Socket
     * options can be safely set before and after connecting the socket.
     *
     * On Cygwin, a Unix domain socket connect blocks until the server accepts
     * it. If the behavior is not expected, try [Socket.setNoPeercred]
     * (Cygwin only).
     */
    public open fun connect(address: ConstPtr): Result<Unit, Error> = io.github.kotlinmania.socket2.sys.unix.connect(this.asRaw(), address)

    /**
     * Initiate a connection on this socket to the specified address, only
     * only waiting for a certain period of time for the connection to be
     * established.
     *
     * Unlike many other methods on `Socket`, this does *not* correspond to a
     * single C function. It sets the socket to nonblocking mode, connects via
     * connect(2), and then waits for the connection to complete with poll(2)
     * on Unix and select on Windows. When the connection is complete, the
     * socket is set back to blocking mode. On Unix, this will loop over
     * `EINTR` errors.
     *
     * # Warnings
     *
     * The non-blocking state of the socket is overridden by this function -
     * it will be returned in blocking mode on success, and in an indeterminate
     * state on failure.
     *
     * If the connection request times out, it may still be processing in the
     * background - a second call to `connect` or `connectTimeout` may fail.
     */
    public open fun connectTimeout(addr: SockAddr, timeout: Duration): Result<Unit, Error> {
        when (val tryResult = this.setNonblocking(true)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Unit, Error>(tryResult.errValue()) }
        val res = this.connect(addr)
        when (val tryResult = this.setNonblocking(false)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Unit, Error>(tryResult.errValue()) }
        when {
            res is Result.Ok -> { return Result.Ok<Unit, Error>(Unit) }
            res is Result.Err && res.errValue().kind() == ErrorKind.WouldBlock -> {}
            res is Result.Err && res.errValue().rawOsError() == EINPROGRESS -> {}
            res is Result.Err -> {
                val e = res.errValue()
                return Result.Err<Unit, Error>(e)
            }
            else -> error("unreachable")
        }
        return pollConnect(this, timeout)
    }

    /**
     * Mark a socket as ready to accept incoming connection requests using
     * [Socket.accept].
     *
     * This function directly corresponds to the `listen(2)` function on
     * Windows and Unix.
     *
     * An error will be returned if `listen` or `connect` has already been
     * called on this builder.
     */
    public open fun listen(backlog: CInt): Result<Unit, Error> = io.github.kotlinmania.socket2.sys.unix.listen(this.asRaw(), backlog)

    // Socket.setNoPeercred

    /**
     * Accept a new incoming connection from this listener.
     *
     * This function uses `accept4(2)` on platforms that support it and
     * `accept(2)` platforms that do not.
     *
     * This function sets the same flags as in done for [Socket.new],
     * [Socket.acceptRaw] can be used if you don't want to set those flags.
     *
     * # Notes
     *
     * On Cygwin, a Unix domain socket connect blocks until the server accepts
     * it. If the behavior is not expected, try [Socket.setNoPeercred]
     * (Cygwin only).
     */
    public open fun accept(): Result<Pair<Socket, SockAddr>, Error> {
        // Use `accept4` on platforms that support it.
        return this.accept4(SOCK_CLOEXEC)
    }

    /**
     * Accept a new incoming connection from this listener.
     *
     * This function directly corresponds to the `accept(2)` function on
     * Windows and Unix.
     */
    public open fun acceptRaw(): Result<Pair<Socket, SockAddr>, Error> = accept(this.asRaw()).map({ (inner, addr) -> Pair(Socket.fromRaw(inner), addr) })

    /**
     * Returns the socket address of the local half of this socket.
     *
     * This function directly corresponds to the `getsockname(2)` function on
     * Windows and Unix.
     *
     * # Notes
     *
     * Depending on the OS this may return an error if the socket is not
     * [bound].
     *
     * [bound]: Socket.bind
     */
    public open fun localAddr(): Result<SockAddr, Error> = getsockname(this.asRaw())

    /**
     * Returns the socket address of the remote peer of this socket.
     *
     * This function directly corresponds to the `getpeername(2)` function on
     * Windows and Unix.
     *
     * # Notes
     *
     * This returns an error if the socket is not [`connect`ed].
     *
     * [`connect`ed]: Socket.connect
     */
    public open fun peerAddr(): Result<SockAddr, Error> = getpeername(this.asRaw())

    /**
     * Returns the [Type] of this socket by checking the `SO_TYPE` option on
     * this socket.
     */
    public open fun type(): Result<Type, Error> = getsockopt<CInt>(this.asRaw(), SOL_SOCKET, SO_TYPE).map({ Type(it) })

    /**
     * Creates a new independently owned handle to the underlying socket.
     *
     * # Notes
     *
     * On Unix this uses `F_DUPFD_CLOEXEC` and thus sets the `FD_CLOEXEC` on
     * the returned socket.
     *
     * On Windows this uses `WSA_FLAG_NO_HANDLE_INHERIT` setting inheriting to
     * false.
     *
     * On Windows this can **not** be used function cannot be used on a
     * QOS-enabled socket, see
     * <https://docs.microsoft.com/en-us/windows/win32/api/winsock2/nf-winsock2-wsaduplicatesocketw>.
     */
    public open fun tryClone(): Result<Socket, Error> = io.github.kotlinmania.socket2.sys.unix.tryClone(this.asRaw()).map({ Socket.fromRaw(it) })

    /**
     * Returns true if this socket is set to nonblocking mode, false otherwise.
     *
     * # Notes
     *
     * On Unix this corresponds to calling `fcntl` returning the value of
     * `O_NONBLOCK`.
     *
     * On Windows it is not possible retrieve the nonblocking mode status.
     */
    public open fun nonblocking(): Result<Boolean, Error> = io.github.kotlinmania.socket2.sys.unix.nonblocking(this.asRaw())

    /**
     * Moves this socket into or out of nonblocking mode.
     *
     * # Notes
     *
     * On Unix this corresponds to calling `fcntl` (un)setting `O_NONBLOCK`.
     *
     * On Windows this corresponds to calling `ioctlsocket` (un)setting
     * `FIONBIO`.
     */
    public open fun setNonblocking(nonblocking: Boolean): Result<Unit, Error> = io.github.kotlinmania.socket2.sys.unix.setNonblocking(this.asRaw(), nonblocking)

    /**
     * Shuts down the read, write, or both halves of this connection.
     *
     * This function will cause all pending and future I/O on the specified
     * portions to return immediately with an appropriate value.
     */
    public open fun shutdown(how: Shutdown): Result<Unit, Error> = io.github.kotlinmania.socket2.sys.unix.shutdown(this.asRaw(), how)

    /**
     * Receives data on the socket from the remote address to which it is
     * connected.
     *
     * The [connect] method will connect this socket to a remote address.
     * This method might fail if the socket is not connected.
     *
     * [connect]: Socket.connect
     *
     * # Safety
     *
     * Normally casting a `[UByte]` to `[MaybeUninit<UByte>]` would be
     * unsound, as that allows us to write uninitialised bytes to the buffer.
     * However this implementation promises to not write uninitialised bytes to
     * the `buf`fer and passes it directly to `recv(2)` system call. This
     * promise ensures that this function can be called using a `buf`fer of
     * type `[UByte]`.
     *
     * Note that the [io.Read.read] implementation calls this function with
     * a `buf`fer of type `[UByte]`, allowing initialised buffers to be used
     * without using `unchecked`.
     */
    public open fun recv(buf: MutableList<MaybeUninit<UByte>>): Result<Int, Error> = this.recvWithFlags(buf, 0)

    /**
     * Receives out-of-band (OOB) data on the socket from the remote address to
     * which it is connected by setting the `MSG_OOB` flag for this call.
     *
     * For more information, see [recv], [outOfBandInline].
     *
     * [recv]: Socket.recv
     * [outOfBandInline]: Socket.outOfBandInline
     */
    public open fun recvOutOfBand(buf: MutableList<MaybeUninit<UByte>>): Result<Int, Error> = this.recvWithFlags(buf, MSG_OOB)

    /**
     * Identical to [recv] but allows for specification of arbitrary flags to
     * the underlying `recv` call.
     *
     * [recv]: Socket.recv
     */
    public open fun recvWithFlags(buf: MutableList<MaybeUninit<UByte>>, flags: CInt): Result<ULong, Error> = recv(this.asRaw(), buf, flags)

    /**
     * Receives data on the socket from the remote address to which it is
     * connected. Unlike [recv] this allows passing multiple buffers.
     *
     * The [connect] method will connect this socket to a remote address.
     * This method might fail if the socket is not connected.
     *
     * In addition to the number of bytes read, this function returns the flags
     * for the received message. See [RecvFlags] for more information about
     * the returned flags.
     *
     * [recv]: Socket.recv
     * [connect]: Socket.connect
     *
     * # Safety
     *
     * Normally casting a `IoSliceMut` to `MaybeUninitSlice` would be unsound,
     * as that allows us to write uninitialised bytes to the buffer. However
     * this implementation promises to not write uninitialised bytes to the
     * `bufs` and passes it directly to `recvmsg(2)` system call. This promise
     * ensures that this function can be called using `bufs` of type `&mut
     * [IoSliceMut]`.
     *
     * Note that the [io.Read.readVectored] implementation calls this
     * function with `buf`s of type `[IoSliceMut]`, allowing initialised
     * buffers to be used without using `unchecked`.
     */
    public open fun recvVectored(bufs: MutableList<MaybeUninitSlice>): Result<Pair<Int, RecvFlags>, Error> = this.recvVectoredWithFlags(bufs, 0)

    /**
     * Identical to [recvVectored] but allows for specification of arbitrary
     * flags to the underlying `recvmsg`/`WSARecv` call.
     *
     * [recvVectored]: Socket.recvVectored
     *
     * # Safety
     *
     * `recvFromVectored` makes the same safety guarantees regarding `bufs`
     * as [recvVectored].
     *
     * [recvVectored]: Socket.recvVectored
     */
    public open fun recvVectoredWithFlags(bufs: MutableList<MaybeUninitSlice>, flags: CInt): Result<Pair<ULong, RecvFlags>, Error> = recvVectored(this.asRaw(), bufs, flags)

    /**
     * Receives data on the socket from the remote address to which it is
     * connected, without removing that data from the queue. On success,
     * returns the number of bytes peeked.
     *
     * Successive calls return the same data. This is accomplished by passing
     * `MSG_PEEK` as a flag to the underlying `recv` system call.
     *
     * # Safety
     *
     * `peek` makes the same safety guarantees regarding the `buf`fer as
     * [recv].
     *
     * [recv]: Socket.recv
     */
    public open fun peek(buf: MutableList<MaybeUninit<UByte>>): Result<Int, Error> = this.recvWithFlags(buf, MSG_PEEK)

    /**
     * Receives data from the socket. On success, returns the number of bytes
     * read and the address from whence the data came.
     *
     * # Safety
     *
     * `recvFrom` makes the same safety guarantees regarding the `buf`fer as
     * [recv].
     *
     * [recv]: Socket.recv
     */
    public open fun recvFrom(buf: MutableList<MaybeUninit<UByte>>): Result<Pair<Int, SockAddr>, Error> = this.recvFromWithFlags(buf, 0)

    /**
     * Identical to [recvFrom] but allows for specification of arbitrary
     * flags to the underlying `recvfrom` call.
     *
     * [recvFrom]: Socket.recvFrom
     */
    public open fun recvFromWithFlags(buf: MutableList<MaybeUninit<UByte>>, flags: CInt): Result<Pair<ULong, SockAddr>, Error> = recvFrom(this.asRaw(), buf, flags)

    /**
     * Receives data from the socket. Returns the amount of bytes read, the
     * [RecvFlags] and the remote address from the data is coming. Unlike
     * [recvFrom] this allows passing multiple buffers.
     *
     * [recvFrom]: Socket.recvFrom
     *
     * # Safety
     *
     * `recvFromVectored` makes the same safety guarantees regarding `bufs`
     * as [recvVectored].
     *
     * [recvVectored]: Socket.recvVectored
     */
    public open fun recvFromVectored(bufs: MutableList<MaybeUninitSlice>): Result<Triple<Int, RecvFlags, SockAddr>, Error> = this.recvFromVectoredWithFlags(bufs, 0)

    /**
     * Identical to [recvFromVectored] but allows for specification of
     * arbitrary flags to the underlying `recvmsg`/`WSARecvFrom` call.
     *
     * [recvFromVectored]: Socket.recvFromVectored
     *
     * # Safety
     *
     * `recvFromVectored` makes the same safety guarantees regarding `bufs`
     * as [recvVectored].
     *
     * [recvVectored]: Socket.recvVectored
     */
    public open fun recvFromVectoredWithFlags(bufs: MutableList<MaybeUninitSlice>, flags: CInt): Result<Triple<ULong, RecvFlags, SockAddr>, Error> = recvFromVectored(this.asRaw(), bufs, flags)

    /**
     * Receives data from the socket, without removing it from the queue.
     *
     * Successive calls return the same data. This is accomplished by passing
     * `MSG_PEEK` as a flag to the underlying `recvfrom` system call.
     *
     * On success, returns the number of bytes peeked and the address from
     * whence the data came.
     *
     * # Safety
     *
     * `peekFrom` makes the same safety guarantees regarding the `buf`fer as
     * [recv].
     *
     * # Note: Datagram Sockets
     * For datagram sockets, the behavior of this method when `buf` is smaller than
     * the datagram at the head of the receive queue differs between Windows and
     * Unix-like platforms (Linux, macOS, BSDs, etc: colloquially termed "*nix").
     *
     * On *nix platforms, the datagram is truncated to the length of `buf`.
     *
     * On Windows, an error corresponding to `WSAEMSGSIZE` will be returned.
     *
     * For consistency between platforms, be sure to provide a sufficiently large buffer to avoid
     * truncation; the exact size required depends on the underlying protocol.
     *
     * If you just want to know the sender of the data, try [peekSender].
     *
     * [recv]: Socket.recv
     * [peekSender]: Socket.peekSender
     */
    public open fun peekFrom(buf: MutableList<MaybeUninit<UByte>>): Result<Pair<Int, SockAddr>, Error> = this.recvFromWithFlags(buf, MSG_PEEK)

    /**
     * Retrieve the sender for the data at the head of the receive queue.
     *
     * This is equivalent to calling [peekFrom] with a zero-sized buffer,
     * but suppresses the `WSAEMSGSIZE` error on Windows.
     *
     * [peekFrom]: Socket.peekFrom
     */
    public open fun peekSender(): Result<SockAddr, Error> = io.github.kotlinmania.socket2.sys.unix.peekSender(this.asRaw())

    /**
     * Receive a message from a socket using a message structure.
     *
     * This is not supported on Windows as calling `WSARecvMsg` (the `recvmsg`
     * equivalent) is not straight forward on Windows. See
     * <https://github.com/microsoft/Windows-classic-samples/blob/7cbd99ac1d2b4a0beffbaba29ea63d024ceff700/Samples/Win7Samples/netds/winsock/recvmsg/rmmc.cpp>
     * for an example (in C++).
     */
    public open fun recvmsg(msg: MsgHdrMut, flags: CInt): Result<ULong, Error> = io.github.kotlinmania.socket2.sys.unix.recvmsg(this.asRaw(), msg, flags)

    /**
     * Sends data on the socket to a connected peer.
     *
     * This is typically used on TCP sockets or datagram sockets which have
     * been connected.
     *
     * On success returns the number of bytes that were sent.
     */
    public open fun send(buf: List<UByte>): Result<Int, Error> = this.sendWithFlags(buf, 0)

    /**
     * Identical to [send] but allows for specification of arbitrary flags to the underlying
     * `send` call.
     *
     * [send]: Socket.send
     */
    public open fun sendWithFlags(buf: List<UByte>, flags: CInt): Result<ULong, Error> = send(this.asRaw(), buf, flags)

    /**
     * Send data to the connected peer. Returns the amount of bytes written.
     */
    public open fun sendVectored(bufs: List<IoSlice>): Result<Int, Error> = this.sendVectoredWithFlags(bufs, 0)

    /**
     * Identical to [sendVectored] but allows for specification of arbitrary
     * flags to the underlying `sendmsg`/`WSASend` call.
     *
     * [sendVectored]: Socket.sendVectored
     */
    public open fun sendVectoredWithFlags(bufs: List<IoSlice>, flags: CInt): Result<ULong, Error> = sendVectored(this.asRaw(), bufs, flags)

    /**
     * Sends out-of-band (OOB) data on the socket to connected peer
     * by setting the `MSG_OOB` flag for this call.
     *
     * For more information, see [send], [outOfBandInline].
     *
     * [send]: Socket.send
     * [outOfBandInline]: Socket.outOfBandInline
     */
    public open fun sendOutOfBand(buf: List<UByte>): Result<Int, Error> = this.sendWithFlags(buf, MSG_OOB)

    /**
     * Sends data on the socket to the given address. On success, returns the
     * number of bytes written.
     *
     * This is typically used on UDP or datagram-oriented sockets.
     */
    public open fun sendTo(buf: List<UByte>, addr: SockAddr): Result<Int, Error> = this.sendToWithFlags(buf, addr, 0)

    /**
     * Identical to [sendTo] but allows for specification of arbitrary flags
     * to the underlying `sendto` call.
     *
     * [sendTo]: Socket.sendTo
     */
    public open fun sendToWithFlags(buf: List<UByte>, addr: ConstPtr, flags: CInt): Result<ULong, Error> = sendTo(this.asRaw(), buf, addr, flags)

    /**
     * Send data to a peer listening on `addr`. Returns the amount of bytes
     * written.
     */
    public open fun sendToVectored(bufs: List<IoSlice>, addr: SockAddr): Result<Int, Error> = this.sendToVectoredWithFlags(bufs, addr, 0)

    /**
     * Identical to [sendToVectored] but allows for specification of
     * arbitrary flags to the underlying `sendmsg`/`WSASendTo` call.
     *
     * [sendToVectored]: Socket.sendToVectored
     */
    public open fun sendToVectoredWithFlags(bufs: List<IoSlice>, addr: ConstPtr, flags: CInt): Result<ULong, Error> = sendToVectored(this.asRaw(), bufs, addr, flags)

    /**
     * Send a message on a socket using a message structure.
     */
    public open fun sendmsg(msg: ConstPtr, flags: CInt): Result<ULong, Error> = io.github.kotlinmania.socket2.sys.unix.sendmsg(this.asRaw(), msg, flags)

    /**
     * Socket options get/set using `SOL_SOCKET`.
     *
     * Additional documentation can be found in documentation of the OS.
     * * Linux: <https://man7.org/linux/man-pages/man7/socket.7.html>
     * * Windows: <https://docs.microsoft.com/en-us/windows/win32/winsock/sol-socket-socket-options>
     */
    /**
     * Get the value of the `SO_BROADCAST` option for this socket.
     *
     * For more information about this option, see [setBroadcast].
     *
     * [setBroadcast]: Socket.setBroadcast
     */
    public open fun broadcast(): Result<Boolean, Error> = getsockopt<CInt>(this.asRaw(), SOL_SOCKET, SO_BROADCAST).map({ broadcast -> broadcast != 0 })

    /**
     * Set the value of the `SO_BROADCAST` option for this socket.
     *
     * When enabled, this socket is allowed to send packets to a broadcast
     * address.
     */
    public open fun setBroadcast(broadcast: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), SOL_SOCKET, SO_BROADCAST, (if (broadcast) 1 else 0))

    /**
     * Get the value of the `SO_ERROR` option on this socket.
     *
     * This will retrieve the stored error in the underlying socket, clearing
     * the field in the process. This can be useful for checking errors between
     * calls.
     */
    public open fun takeError(): Result<Error?, Error> =
        run {
            val matchVal = getsockopt<CInt>(this.asRaw(), SOL_SOCKET, SO_ERROR)
            when {
                matchVal is Result.Ok && matchVal.okValue() == 0 -> Result.Ok<Error?, Error>(null)
                matchVal is Result.Ok -> {
                    val errno = matchVal.okValue()
                    Result.Ok<Error?, Error>(Error.fromRawOsError(errno))
                }
                matchVal is Result.Err -> {
                    val err = matchVal.errValue()
                    Result.Err<Error?, Error>(err)
                }
                else -> error("unreachable")
            }
        }

    /**
     * Get the value of the `SO_KEEPALIVE` option on this socket.
     *
     * For more information about this option, see [setKeepalive].
     *
     * [setKeepalive]: Socket.setKeepalive
     */
    public open fun keepalive(): Result<Boolean, Error> = getsockopt<Bool>(this.asRaw(), SOL_SOCKET, SO_KEEPALIVE).map({ keepalive -> keepalive != (if (false) 1 else 0) })

    /**
     * Set value for the `SO_KEEPALIVE` option on this socket.
     *
     * Enable sending of keep-alive messages on connection-oriented sockets.
     */
    public open fun setKeepalive(keepalive: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), SOL_SOCKET, SO_KEEPALIVE, (if (keepalive) 1 else 0))

    /**
     * Get the value of the `SO_LINGER` option on this socket.
     *
     * For more information about this option, see [setLinger].
     *
     * [setLinger]: Socket.setLinger
     */
    public open fun linger(): Result<Duration?, Error> = getsockopt<Linger>(this.asRaw(), SOL_SOCKET, SO_LINGER).map(::fromLinger)

    /**
     * Set value for the `SO_LINGER` option on this socket.
     *
     * If `linger` is not `None`, a close(2) or shutdown(2) will not return
     * until all queued messages for the socket have been successfully sent or
     * the linger timeout has been reached. Otherwise, the call returns
     * immediately and the closing is done in the background. When the socket
     * is closed as part of exit(2), it always lingers in the background.
     *
     * # Notes
     *
     * On most OSs the duration only has a precision of seconds and will be
     * silently truncated.
     *
     * On Apple platforms (e.g. macOS, iOS, etc) this uses `SO_LINGER_SEC`.
     */
    public open fun setLinger(linger: Duration?): Result<Unit, Error> {
        val linger1 = intoLinger(linger)
        return setsockopt(this.asRaw(), SOL_SOCKET, SO_LINGER, linger1)
    }

    /**
     * Get value for the `SO_OOBINLINE` option on this socket.
     *
     * For more information about this option, see [setOutOfBandInline].
     *
     * [setOutOfBandInline]: Socket.setOutOfBandInline
     */
    public open fun outOfBandInline(): Result<Boolean, Error> = getsockopt<CInt>(this.asRaw(), SOL_SOCKET, SO_OOBINLINE).map({ oobInline -> oobInline != 0 })

    /**
     * Set value for the `SO_OOBINLINE` option on this socket.
     *
     * If this option is enabled, out-of-band data is directly placed into the
     * receive data stream. Otherwise, out-of-band data is passed only when the
     * `MSG_OOB` flag is set during receiving. As per RFC6093, TCP sockets
     * using the Urgent mechanism are encouraged to set this flag.
     */
    public open fun setOutOfBandInline(oobInline: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), SOL_SOCKET, SO_OOBINLINE, (if (oobInline) 1 else 0))

    /**
     * Get value for the `SO_PASSCRED` option on this socket.
     *
     * For more information about this option, see [setPasscred].
     *
     * [setPasscred]: Socket.setPasscred
     */
    public open fun passcred(): Result<Boolean, Error> = getsockopt<CInt>(this.asRaw(), SOL_SOCKET, SO_PASSCRED).map({ passcred -> passcred != 0 })

    /**
     * Set value for the `SO_PASSCRED` option on this socket.
     *
     * If this option is enabled, enables the receiving of the `SCM_CREDENTIALS`
     * control messages.
     */
    public open fun setPasscred(passcred: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), SOL_SOCKET, SO_PASSCRED, (if (passcred) 1 else 0))

    /**
     * Get value for the `SO_PRIORITY` option on this socket.
     *
     * For more information about this option, see [setPriority].
     *
     * [setPriority]: Socket.setPriority
     */
    public open fun priority(): Result<UInt, Error> = getsockopt<CInt>(this.asRaw(), SOL_SOCKET, SO_PRIORITY).map({ prio -> prio.toUInt() })

    /**
     * Set value for the `SO_PRIORITY` option on this socket.
     *
     * Packets with a higher priority may be processed earlier depending on the selected device
     * queueing discipline.
     */
    public open fun setPriority(priority: UInt): Result<Unit, Error> = setsockopt(this.asRaw(), SOL_SOCKET, SO_PRIORITY, priority.toInt())

    /**
     * Get value for the `SO_RCVBUF` option on this socket.
     *
     * For more information about this option, see [setRecvBufferSize].
     *
     * [setRecvBufferSize]: Socket.setRecvBufferSize
     */
    public open fun recvBufferSize(): Result<Int, Error> = getsockopt<CInt>(this.asRaw(), SOL_SOCKET, SO_RCVBUF).map({ size -> size.toInt() })

    /**
     * Set value for the `SO_RCVBUF` option on this socket.
     *
     * Changes the size of the operating system's receive buffer associated
     * with the socket.
     */
    public open fun setRecvBufferSize(size: Int): Result<Unit, Error> = setsockopt(this.asRaw(), SOL_SOCKET, SO_RCVBUF, size)

    /**
     * Get value for the `SO_RCVTIMEO` option on this socket.
     *
     * If the returned timeout is `None`, then `read` and `recv` calls will
     * block indefinitely.
     */
    public open fun readTimeout(): Result<Duration?, Error> = timeoutOpt(this.asRaw(), SOL_SOCKET, SO_RCVTIMEO)

    /**
     * Set value for the `SO_RCVTIMEO` option on this socket.
     *
     * If `timeout` is `None`, then `read` and `recv` calls will block
     * indefinitely.
     */
    public open fun setReadTimeout(duration: Duration?): Result<Unit, Error> = setTimeoutOpt(this.asRaw(), SOL_SOCKET, SO_RCVTIMEO, duration)

    /**
     * Get the value of the `SO_REUSEADDR` option on this socket.
     *
     * For more information about this option, see [setReuseAddress].
     *
     * [setReuseAddress]: Socket.setReuseAddress
     */
    public open fun reuseAddress(): Result<Boolean, Error> = getsockopt<CInt>(this.asRaw(), SOL_SOCKET, SO_REUSEADDR).map({ reuse -> reuse != 0 })

    /**
     * Set value for the `SO_REUSEADDR` option on this socket.
     *
     * This indicates that further calls to `bind` may allow reuse of local
     * addresses. For IPv4 sockets this means that a socket may bind even when
     * there's a socket already listening on this port.
     */
    public open fun setReuseAddress(reuse: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), SOL_SOCKET, SO_REUSEADDR, (if (reuse) 1 else 0))

    /**
     * Get the value of the `SO_SNDBUF` option on this socket.
     *
     * For more information about this option, see [setSendBufferSize].
     *
     * [setSendBufferSize]: Socket.setSendBufferSize
     */
    public open fun sendBufferSize(): Result<Int, Error> = getsockopt<CInt>(this.asRaw(), SOL_SOCKET, SO_SNDBUF).map({ size -> size.toInt() })

    /**
     * Set value for the `SO_SNDBUF` option on this socket.
     *
     * Changes the size of the operating system's send buffer associated with
     * the socket.
     */
    public open fun setSendBufferSize(size: Int): Result<Unit, Error> = setsockopt(this.asRaw(), SOL_SOCKET, SO_SNDBUF, size)

    /**
     * Get value for the `SO_SNDTIMEO` option on this socket.
     *
     * If the returned timeout is `None`, then `write` and `send` calls will
     * block indefinitely.
     */
    public open fun writeTimeout(): Result<Duration?, Error> = timeoutOpt(this.asRaw(), SOL_SOCKET, SO_SNDTIMEO)

    /**
     * Set value for the `SO_SNDTIMEO` option on this socket.
     *
     * If `timeout` is `None`, then `write` and `send` calls will block
     * indefinitely.
     */
    public open fun setWriteTimeout(duration: Duration?): Result<Unit, Error> = setTimeoutOpt(this.asRaw(), SOL_SOCKET, SO_SNDTIMEO, duration)

    /**
     * Socket options for IPv4 sockets, get/set using `IPPROTO_IP` or `SOL_IP`.
     *
     * Additional documentation can be found in documentation of the OS.
     * * Linux: <https://man7.org/linux/man-pages/man7/ip.7.html>
     * * Windows: <https://docs.microsoft.com/en-us/windows/win32/winsock/ipproto-ip-socket-options>
     */
    /**
     * Get the value of the `IP_HDRINCL` option on this socket.
     *
     * For more information about this option, see [setHeaderIncludedV4].
     *
     * [setHeaderIncludedV4]: Socket.setHeaderIncludedV4
     */
    public open fun headerIncludedV4(): Result<Boolean, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IP, IP_HDRINCL).map({ included -> included != 0 })

    /**
     * Set the value of the `IP_HDRINCL` option on this socket.
     *
     * If enabled, the user supplies an IP header in front of the user data.
     * Valid only for [SockRaw] sockets; see [raw(7)] for more information.
     * When this flag is enabled, the values set by `IP_OPTIONS`, [IpTtl],
     * and [IpTos] are ignored.
     *
     * [SockRaw]: Type.Raw
     * [raw(7)]: https://man7.org/linux/man-pages/man7/raw.7.html
     * [IpTtl]: Socket.setTtlV4
     * [IpTos]: Socket.setTosV4
     */
    public open fun setHeaderIncludedV4(included: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IP, IP_HDRINCL, (if (included) 1 else 0))

    /**
     * Get the value of the `IP_TRANSPARENT` option on this socket.
     *
     * For more information about this option, see [setIpTransparentV4].
     *
     * [setIpTransparentV4]: Socket.setIpTransparentV4
     */
    public open fun ipTransparentV4(): Result<Boolean, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IP, IP_TRANSPARENT).map({ transparent -> transparent != 0 })

    /**
     * Set the value of the `IP_TRANSPARENT` option on this socket.
     *
     * Setting this boolean option enables transparent proxying
     * on this socket.  This socket option allows the calling
     * application to bind to a nonlocal IP address and operate
     * both as a client and a server with the foreign address as
     * the local endpoint.  NOTE: this requires that routing be
     * set up in a way that packets going to the foreign address
     * are routed through the TProxy box (i.e., the system
     * hosting the application that employs the IP_TRANSPARENT
     * socket option).  Enabling this socket option requires
     * superuser privileges (the `CAP_NET_ADMIN` capability).
     *
     * TProxy redirection with the iptables TPROXY target also
     * requires that this option be set on the redirected socket.
     */
    public open fun setIpTransparentV4(transparent: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IP, IP_TRANSPARENT, (if (transparent) 1 else 0))

    /**
     * Join a multicast group using `IP_ADD_MEMBERSHIP` option on this socket.
     *
     * This function specifies a new multicast group for this socket to join.
     * The address must be a valid multicast address, and `interface` is the
     * address of the local interface with which the system should join the
     * multicast group. If it's [Ipv4Addr.Unspecified] (`INADDR_ANY`) then
     * an appropriate interface is chosen by the system.
     */
    public open fun joinMulticastV4(multiaddr: Ipv4Addr, iface: Ipv4Addr): Result<Unit, Error> {
        val mreq = IpMreq(imrMultiaddr = toInAddr(multiaddr), imrInterface = toInAddr(iface))
        return setsockopt(this.asRaw(), IPPROTO_IP, IP_ADD_MEMBERSHIP, mreq)
    }

    /**
     * Leave a multicast group using `IP_DROP_MEMBERSHIP` option on this socket.
     *
     * For more information about this option, see [joinMulticastV4].
     *
     * [joinMulticastV4]: Socket.joinMulticastV4
     */
    public open fun leaveMulticastV4(multiaddr: Ipv4Addr, iface: Ipv4Addr): Result<Unit, Error> {
        val mreq = IpMreq(imrMultiaddr = toInAddr(multiaddr), imrInterface = toInAddr(iface))
        return setsockopt(this.asRaw(), IPPROTO_IP, IP_DROP_MEMBERSHIP, mreq)
    }

    /**
     * Join a multicast group using `IP_ADD_MEMBERSHIP` option on this socket.
     *
     * This function specifies a new multicast group for this socket to join.
     * The address must be a valid multicast address, and `interface` specifies
     * the local interface with which the system should join the multicast
     * group. See [InterfaceIndexOrAddress].
     */
    public open fun joinMulticastV4N(multiaddr: Ipv4Addr, iface: InterfaceIndexOrAddress): Result<Unit, Error> {
        val mreqn = toMreqn(multiaddr, iface)
        return setsockopt(this.asRaw(), IPPROTO_IP, IP_ADD_MEMBERSHIP, mreqn)
    }

    /**
     * Leave a multicast group using `IP_DROP_MEMBERSHIP` option on this socket.
     *
     * For more information about this option, see [joinMulticastV4N].
     *
     * [joinMulticastV4N]: Socket.joinMulticastV4N
     */
    public open fun leaveMulticastV4N(multiaddr: Ipv4Addr, iface: InterfaceIndexOrAddress): Result<Unit, Error> {
        val mreqn = toMreqn(multiaddr, iface)
        return setsockopt(this.asRaw(), IPPROTO_IP, IP_DROP_MEMBERSHIP, mreqn)
    }

    /**
     * Join a multicast SSM channel using `IP_ADD_SOURCE_MEMBERSHIP` option on this socket.
     *
     * This function specifies a new multicast channel for this socket to join.
     * The group must be a valid SSM group address, the source must be the address of the sender
     * and `interface` is the address of the local interface with which the system should join the
     * multicast group. If it's [Ipv4Addr.Unspecified] (`INADDR_ANY`) then
     * an appropriate interface is chosen by the system.
     */
    public open fun joinSsmV4(source: Ipv4Addr, group: Ipv4Addr, iface: Ipv4Addr): Result<Unit, Error> {
        val mreqs = IpMreqSource(imrMultiaddr = toInAddr(group), imrInterface = toInAddr(iface), imrSourceaddr = toInAddr(source))
        return setsockopt(this.asRaw(), IPPROTO_IP, IP_ADD_SOURCE_MEMBERSHIP, mreqs)
    }

    /**
     * Leave a multicast group using `IP_DROP_SOURCE_MEMBERSHIP` option on this socket.
     *
     * For more information about this option, see [joinSsmV4].
     *
     * [joinSsmV4]: Socket.joinSsmV4
     */
    public open fun leaveSsmV4(source: Ipv4Addr, group: Ipv4Addr, iface: Ipv4Addr): Result<Unit, Error> {
        val mreqs = IpMreqSource(imrMultiaddr = toInAddr(group), imrInterface = toInAddr(iface), imrSourceaddr = toInAddr(source))
        return setsockopt(this.asRaw(), IPPROTO_IP, IP_DROP_SOURCE_MEMBERSHIP, mreqs)
    }

    /**
     * Get the value of the `IP_MULTICAST_ALL` option for this socket.
     *
     * For more information about this option, see [setMulticastAllV4].
     *
     * [setMulticastAllV4]: Socket.setMulticastAllV4
     */
    public open fun multicastAllV4(): Result<Boolean, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IP, IP_MULTICAST_ALL).map({ all -> all != 0 })

    /**
     * Set the value of the `IP_MULTICAST_ALL` option for this socket.
     *
     * This option can be used to modify the delivery policy of
     * multicast messages.  The argument is a boolean
     * (defaults to true).  If set to true, the socket will receive
     * messages from all the groups that have been joined
     * globally on the whole system.  Otherwise, it will deliver
     * messages only from the groups that have been explicitly
     * joined (for example via the `IP_ADD_MEMBERSHIP` option) on
     * this particular socket.
     */
    public open fun setMulticastAllV4(all: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IP, IP_MULTICAST_ALL, (if (all) 1 else 0))

    /**
     * Get the value of the `IP_MULTICAST_IF` option for this socket.
     *
     * For more information about this option, see [setMulticastIfV4].
     *
     * [setMulticastIfV4]: Socket.setMulticastIfV4
     */
    public open fun multicastIfV4(): Result<Ipv4Addr, Error> = getsockopt(this.asRaw(), IPPROTO_IP, IP_MULTICAST_IF).map(::fromInAddr)

    /**
     * Set the value of the `IP_MULTICAST_IF` option for this socket.
     *
     * Specifies the interface to use for routing multicast packets.
     */
    public open fun setMulticastIfV4(iface: Ipv4Addr): Result<Unit, Error> {
        val iface1 = toInAddr(iface)
        return setsockopt(this.asRaw(), IPPROTO_IP, IP_MULTICAST_IF, iface1)
    }

    /**
     * Get the value of the `IP_MULTICAST_LOOP` option for this socket.
     *
     * For more information about this option, see [setMulticastLoopV4].
     *
     * [setMulticastLoopV4]: Socket.setMulticastLoopV4
     */
    public open fun multicastLoopV4(): Result<Boolean, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IP, IP_MULTICAST_LOOP).map({ loopV4 -> loopV4 != 0 })

    /**
     * Set the value of the `IP_MULTICAST_LOOP` option for this socket.
     *
     * If enabled, multicast packets will be looped back to the local socket.
     * Note that this may not have any affect on IPv6 sockets.
     */
    public open fun setMulticastLoopV4(loopV4: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IP, IP_MULTICAST_LOOP, (if (loopV4) 1 else 0))

    /**
     * Get the value of the `IP_MULTICAST_TTL` option for this socket.
     *
     * For more information about this option, see [setMulticastTtlV4].
     *
     * [setMulticastTtlV4]: Socket.setMulticastTtlV4
     */
    public open fun multicastTtlV4(): Result<UInt, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IP, IP_MULTICAST_TTL).map({ ttl -> ttl.toUInt() })

    /**
     * Set the value of the `IP_MULTICAST_TTL` option for this socket.
     *
     * Indicates the time-to-live value of outgoing multicast packets for
     * this socket. The default value is 1 which means that multicast packets
     * don't leave the local network unless explicitly requested.
     *
     * Note that this may not have any affect on IPv6 sockets.
     */
    public open fun setMulticastTtlV4(ttl: UInt): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IP, IP_MULTICAST_TTL, ttl.toInt())

    /**
     * Get the value of the `IP_TTL` option for this socket.
     *
     * For more information about this option, see [setTtlV4].
     *
     * [setTtlV4]: Socket.setTtlV4
     */
    public open fun ttlV4(): Result<UInt, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IP, IP_TTL).map({ ttl -> ttl.toUInt() })

    /**
     * Set the value of the `IP_TTL` option for this socket.
     *
     * This value sets the time-to-live field that is used in every packet sent
     * from this socket.
     */
    public open fun setTtlV4(ttl: UInt): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IP, IP_TTL, ttl.toInt())

    /**
     * Set the value of the `IP_TOS` option for this socket.
     *
     * This value sets the type-of-service field that is used in every packet
     * sent from this socket.
     *
     * NOTE: <https://docs.microsoft.com/en-us/windows/win32/winsock/ipproto-ip-socket-options>
     * documents that not all versions of windows support `IP_TOS`.
     */
    public open fun setTosV4(tos: UInt): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IP, IP_TOS, tos.toInt())

    /**
     * Get the value of the `IP_TOS` option for this socket.
     *
     * For more information about this option, see [setTosV4].
     *
     * NOTE: <https://docs.microsoft.com/en-us/windows/win32/winsock/ipproto-ip-socket-options>
     * documents that not all versions of windows support `IP_TOS`.
     *
     * [setTosV4]: Socket.setTosV4
     */
    public open fun tosV4(): Result<UInt, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IP, IP_TOS).map({ tos -> tos.toUInt() })

    /**
     * Set the value of the `IP_RECVTOS` option for this socket.
     *
     * If enabled, the `IP_TOS` ancillary message is passed with
     * incoming packets. It contains a byte which specifies the
     * Type of Service/Precedence field of the packet header.
     */
    public open fun setRecvTosV4(recvTos: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IP, IP_RECVTOS, (if (recvTos) 1 else 0))

    /**
     * Get the value of the `IP_RECVTOS` option for this socket.
     *
     * For more information about this option, see [setRecvTosV4].
     *
     * [setRecvTosV4]: Socket.setRecvTosV4
     */
    public open fun recvTosV4(): Result<Boolean, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IP, IP_RECVTOS).map({ recvTos -> recvTos > 0 })

    /**
     * Get the value for the `SO_ORIGINAL_DST` option on this socket.
     */
    public open fun originalDstV4(): Result<SockAddr, Error> = io.github.kotlinmania.socket2.sys.unix.originalDstV4(this.asRaw())

    /**
     * Socket options for IPv6 sockets, get/set using `IPPROTO_IPV6` or `SOL_IPV6`.
     *
     * Additional documentation can be found in documentation of the OS.
     * * Linux: <https://man7.org/linux/man-pages/man7/ipv6.7.html>
     * * Windows: <https://docs.microsoft.com/en-us/windows/win32/winsock/ipproto-ipv6-socket-options>
     */
    /**
     * Get the value of the `IP_HDRINCL` option on this socket.
     *
     * For more information about this option, see [setHeaderIncludedV6].
     *
     * [setHeaderIncludedV6]: Socket.setHeaderIncludedV6
     */
    public open fun headerIncludedV6(): Result<Boolean, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IPV6, IP_HDRINCL).map({ included -> included != 0 })

    /**
     * Set the value of the `IP_HDRINCL` option on this socket.
     *
     * If enabled, the user supplies an IP header in front of the user data.
     * Valid only for [SockRaw] sockets; see [raw(7)] for more information.
     * When this flag is enabled, the values set by `IP_OPTIONS` are ignored.
     *
     * [SockRaw]: Type.Raw
     * [raw(7)]: https://man7.org/linux/man-pages/man7/raw.7.html
     */
    public open fun setHeaderIncludedV6(included: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IPV6, IPV6_HDRINCL, IP_HDRINCL, (if (included) 1 else 0))

    /**
     * Join a multicast group using `IPV6_ADD_MEMBERSHIP` option on this socket.
     *
     * Some OSs use `IPV6_JOIN_GROUP` for this option.
     *
     * This function specifies a new multicast group for this socket to join.
     * The address must be a valid multicast address, and `interface` is the
     * index of the interface to join/leave (or 0 to indicate any interface).
     */
    public open fun joinMulticastV6(multiaddr: Ipv6Addr, iface: UInt): Result<Unit, Error> {
        val mreq = Ipv6Mreq(ipv6mrMultiaddr = toIn6Addr(multiaddr), ipv6mrInterface = iface)
        return setsockopt(this.asRaw(), IPPROTO_IPV6, IPV6_ADD_MEMBERSHIP, mreq)
    }

    /**
     * Leave a multicast group using `IPV6_DROP_MEMBERSHIP` option on this socket.
     *
     * Some OSs use `IPV6_LEAVE_GROUP` for this option.
     *
     * For more information about this option, see [joinMulticastV6].
     *
     * [joinMulticastV6]: Socket.joinMulticastV6
     */
    public open fun leaveMulticastV6(multiaddr: Ipv6Addr, iface: UInt): Result<Unit, Error> {
        val mreq = Ipv6Mreq(ipv6mrMultiaddr = toIn6Addr(multiaddr), ipv6mrInterface = iface)
        return setsockopt(this.asRaw(), IPPROTO_IPV6, IPV6_DROP_MEMBERSHIP, mreq)
    }

    /**
     * Get the value of the `IPV6_MULTICAST_HOPS` option for this socket
     *
     * For more information about this option, see [setMulticastHopsV6].
     *
     * [setMulticastHopsV6]: Socket.setMulticastHopsV6
     */
    public open fun multicastHopsV6(): Result<UInt, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IPV6, IPV6_MULTICAST_HOPS).map({ hops -> hops.toUInt() })

    /**
     * Set the value of the `IPV6_MULTICAST_HOPS` option for this socket
     *
     * Indicates the number of "routers" multicast packets will transit for
     * this socket. The default value is 1 which means that multicast packets
     * don't leave the local network unless explicitly requested.
     */
    public open fun setMulticastHopsV6(hops: UInt): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IPV6, IPV6_MULTICAST_HOPS, hops.toInt())

    /**
     * Get the value of the `IPV6_MULTICAST_ALL` option for this socket.
     *
     * For more information about this option, see [setMulticastAllV6].
     *
     * [setMulticastAllV6]: Socket.setMulticastAllV6
     */
    public open fun multicastAllV6(): Result<Boolean, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IPV6, IPV6_MULTICAST_ALL).map({ all -> all != 0 })

    /**
     * Set the value of the `IPV6_MULTICAST_ALL` option for this socket.
     *
     * This option can be used to modify the delivery policy of
     * multicast messages.  The argument is a boolean
     * (defaults to true).  If set to true, the socket will receive
     * messages from all the groups that have been joined
     * globally on the whole system.  Otherwise, it will deliver
     * messages only from the groups that have been explicitly
     * joined (for example via the `IPV6_ADD_MEMBERSHIP` option) on
     * this particular socket.
     */
    public open fun setMulticastAllV6(all: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IPV6, IPV6_MULTICAST_ALL, (if (all) 1 else 0))

    /**
     * Get the value of the `IPV6_MULTICAST_IF` option for this socket.
     *
     * For more information about this option, see [setMulticastIfV6].
     *
     * [setMulticastIfV6]: Socket.setMulticastIfV6
     */
    public open fun multicastIfV6(): Result<UInt, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IPV6, IPV6_MULTICAST_IF).map({ iface -> iface.toUInt() })

    /**
     * Set the value of the `IPV6_MULTICAST_IF` option for this socket.
     *
     * Specifies the interface to use for routing multicast packets. Unlike
     * ipv4, this is generally required in ipv6 contexts where network routing
     * prefixes may overlap.
     */
    public open fun setMulticastIfV6(iface: UInt): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IPV6, IPV6_MULTICAST_IF, iface.toInt())

    /**
     * Get the value of the `IPV6_MULTICAST_LOOP` option for this socket.
     *
     * For more information about this option, see [setMulticastLoopV6].
     *
     * [setMulticastLoopV6]: Socket.setMulticastLoopV6
     */
    public open fun multicastLoopV6(): Result<Boolean, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IPV6, IPV6_MULTICAST_LOOP).map({ loopV6 -> loopV6 != 0 })

    /**
     * Set the value of the `IPV6_MULTICAST_LOOP` option for this socket.
     *
     * Controls whether this socket sees the multicast packets it sends itself.
     * Note that this may not have any affect on IPv4 sockets.
     */
    public open fun setMulticastLoopV6(loopV6: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IPV6, IPV6_MULTICAST_LOOP, (if (loopV6) 1 else 0))

    /**
     * Get the value of the `IPV6_UNICAST_HOPS` option for this socket.
     *
     * Specifies the hop limit for ipv6 unicast packets
     */
    public open fun unicastHopsV6(): Result<UInt, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IPV6, IPV6_UNICAST_HOPS).map({ hops -> hops.toUInt() })

    /**
     * Set the value for the `IPV6_UNICAST_HOPS` option on this socket.
     *
     * Specifies the hop limit for ipv6 unicast packets
     */
    public open fun setUnicastHopsV6(hops: UInt): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IPV6, IPV6_UNICAST_HOPS, hops.toInt())

    /**
     * Get the value of the `IPV6_V6ONLY` option for this socket.
     *
     * For more information about this option, see [setOnlyV6].
     *
     * [setOnlyV6]: Socket.setOnlyV6
     */
    public open fun onlyV6(): Result<Boolean, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IPV6, IPV6_V6ONLY).map({ onlyV6 -> onlyV6 != 0 })

    /**
     * Set the value for the `IPV6_V6ONLY` option on this socket.
     *
     * If this is set to `true` then the socket is restricted to sending and
     * receiving IPv6 packets only. In this case two IPv4 and IPv6 applications
     * can bind the same port at the same time.
     *
     * If this is set to `false` then the socket can be used to send and
     * receive packets from an IPv4-mapped IPv6 address.
     */
    public open fun setOnlyV6(onlyV6: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IPV6, IPV6_V6ONLY, (if (onlyV6) 1 else 0))

    /**
     * Get the value of the `IPV6_RECVTCLASS` option for this socket.
     *
     * For more information about this option, see [setRecvTclassV6].
     *
     * [setRecvTclassV6]: Socket.setRecvTclassV6
     */
    public open fun recvTclassV6(): Result<Boolean, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IPV6, IPV6_RECVTCLASS).map({ recvTclass -> recvTclass > 0 })

    /**
     * Set the value of the `IPV6_RECVTCLASS` option for this socket.
     *
     * If enabled, the `IPV6_TCLASS` ancillary message is passed with incoming
     * packets. It contains a byte which specifies the traffic class field of
     * the packet header.
     */
    public open fun setRecvTclassV6(recvTclass: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IPV6, IPV6_RECVTCLASS, (if (recvTclass) 1 else 0))

    /**
     * Get the value of the `IPV6_RECVHOPLIMIT` option for this socket.
     *
     * For more information about this option, see [setRecvHoplimitV6].
     *
     * [setRecvHoplimitV6]: Socket.setRecvHoplimitV6
     */
    public open fun recvHoplimitV6(): Result<Boolean, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_IPV6, IPV6_RECVHOPLIMIT).map({ recvHoplimit -> recvHoplimit > 0 })

    /**
     * Set the value of the `IPV6_RECVHOPLIMIT` option for this socket.
     *
     * The received hop limit is returned as ancillary data by recvmsg()
     * only if the application has enabled the IPV6_RECVHOPLIMIT socket
     * option:
     */
    public open fun setRecvHoplimitV6(recvHoplimit: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_IPV6, IPV6_RECVHOPLIMIT, (if (recvHoplimit) 1 else 0))

    /**
     * Get the value for the `IP6T_SO_ORIGINAL_DST` option on this socket.
     */
    public open fun originalDstV6(): Result<SockAddr, Error> = io.github.kotlinmania.socket2.sys.unix.originalDstV6(this.asRaw())

    /**
     * Socket options for TCP sockets, get/set using `IPPROTO_TCP`.
     *
     * Additional documentation can be found in documentation of the OS.
     * * Linux: <https://man7.org/linux/man-pages/man7/tcp.7.html>
     * * Windows: <https://docs.microsoft.com/en-us/windows/win32/winsock/ipproto-tcp-socket-options>
     */
    /**
     * Get the value of the `TCP_KEEPIDLE` option on this socket.
     *
     * This returns the value of `TCP_KEEPALIVE` on macOS and iOS and `TCP_KEEPIDLE` on all other
     * supported Unix operating systems.
     */
    public open fun tcpKeepaliveTime(): Result<Duration, Error> = io.github.kotlinmania.socket2.sys.unix.tcpKeepaliveTime(this.asRaw())

    /**
     * Get the value of the `TCP_KEEPINTVL` option on this socket.
     *
     * For more information about this option, see [setTcpKeepalive].
     *
     * [setTcpKeepalive]: Socket.setTcpKeepalive
     */
    public open fun tcpKeepaliveInterval(): Result<Duration, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_TCP, TCP_KEEPINTVL).map({ secs -> Duration.fromSecs(secs.toULong()) })

    /**
     * Get the value of the `TCP_KEEPCNT` option on this socket.
     *
     * For more information about this option, see [setTcpKeepalive].
     *
     * [setTcpKeepalive]: Socket.setTcpKeepalive
     */
    public open fun tcpKeepaliveRetries(): Result<UInt, Error> = getsockopt<CInt>(this.asRaw(), IPPROTO_TCP, TCP_KEEPCNT).map({ retries -> retries.toUInt() })

    /**
     * Set parameters configuring TCP keepalive probes for this socket.
     *
     * The supported parameters depend on the operating system, and are
     * configured using the [TcpKeepalive] struct. At a minimum, all systems
     * support configuring the [keepalive time]: the time after which the OS
     * will start sending keepalive messages on an idle connection.
     *
     * [keepalive time]: TcpKeepalive.withTime
     *
     * # Notes
     *
     * * This will enable `SO_KEEPALIVE` on this socket, if it is not already
     *   enabled.
     * * On some platforms, such as Windows, any keepalive parameters *not*
     *   configured by the `TcpKeepalive` struct passed to this function may be
     *   overwritten with their default values. Therefore, this function should
     *   either only be called once per socket, or the same parameters should
     *   be passed every time it is called.
     *
     * # Examples
     *
     * ```kotlin
     * import io.github.kotlinmania.rustlang.core.result.Result
     * import io.github.kotlinmania.rustlang.core.time.Duration
     * import socket2.Domain
     * import socket2.Socket
     * import socket2.TcpKeepalive
     * import socket2.Type
     *
     * val socket = when (val tryResult = Socket.new(Domain.IPV4, Type.STREAM, null)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err(tryResult.errValue()) }
     * val keepalive = TcpKeepalive.new().withTime(Duration.fromSecs(4))
     * // Depending on the target operating system, we may also be able to
     * // configure the keepalive probe interval and/or the number of
     * // retries here as well.
     * when (val tryResult = socket.setTcpKeepalive(keepalive)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err(tryResult.errValue()) }
     * return Result.Ok(Unit)
     * ```
     */
    public open fun setTcpKeepalive(params: TcpKeepalive): Result<Unit, Error> {
        when (val tryResult = this.setKeepalive(true)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Unit, Error>(tryResult.errValue()) }
        return io.github.kotlinmania.socket2.sys.unix.setTcpKeepalive(this.asRaw(), params)
    }

    /**
     * Get the value of the `TCP_NODELAY` option on this socket.
     *
     * For more information about this option, see [setTcpNodelay].
     *
     * [setTcpNodelay]: Socket.setTcpNodelay
     */
    public open fun tcpNodelay(): Result<Boolean, Error> = getsockopt<Bool>(this.asRaw(), IPPROTO_TCP, TCP_NODELAY).map({ nodelay -> nodelay != (if (false) 1 else 0) })

    /**
     * Set the value of the `TCP_NODELAY` option on this socket.
     *
     * If set, this option disables the Nagle algorithm. This means that
     * segments are always sent as soon as possible, even if there is only a
     * small amount of data. When not set, data is buffered until there is a
     * sufficient amount to send out, thereby avoiding the frequent sending of
     * small packets.
     */
    public open fun setTcpNodelay(nodelay: Boolean): Result<Unit, Error> = setsockopt(this.asRaw(), IPPROTO_TCP, TCP_NODELAY, (if (nodelay) 1 else 0))

    public override fun read(buf: MutableList<UByte>): Result<Int, Error> {
        // Safety: the `recv` implementation promises not to write uninitialised
        // bytes to the `buf`fer, so this casting is safe.
        val buf1 = sliceAsMaybeUninitMut(buf)
        return this.recv(buf1)
    }

    public override fun readVectored(bufs: MutableList<IoSliceMut>): Result<Int, Error> {
        // Safety: both `IoSliceMut` and `MaybeUninitSlice` promise to have the
        // same layout, that of `iovec`/`WSABUF`. Furthermore, `recvVectored`
        // promises to not write uninitialised bytes to the `bufs` and pass it
        // directly to the `recvmsg` system call, so this is safe.
        val bufs1 = rustDerefPtr<MutableList<MaybeUninitSlice>>(((mutPtrFromRustCast(bufs)).let { ptrSrc -> MutPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }))
        return this.recvVectored(bufs1).map({ (n, _) -> n })
    }

    public override fun write(buf: List<UByte>): Result<Int, Error> = this.send(buf)

    public override fun writeVectored(bufs: List<IoSlice>): Result<Int, Error> = this.sendVectored(bufs)

    public override fun flush(): Result<Unit, Error> = Result.Ok<Unit, Error>(Unit)

    public open fun fmt(f: StringBuilder): Result<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> = run { DebugStruct(f, "Socket").field("raw", this.asRaw()).field("local_addr", this.localAddr().ok()).field("peer_addr", this.peerAddr().ok()).finish(); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }

    public companion object {
        /**
         * # Safety
         *
         * The caller must ensure `raw` is a valid file descriptor/socket. NOTE:
         * this should really be marked `unchecked`, but this being an internal
         * function, often passed as mapping function, it's makes it very
         * inconvenient to mark it as `unchecked`.
         */
        public fun fromRaw(raw: RawSocket): Socket = Socket(inner = socketFromRaw(raw))

        /**
         * Creates a new socket and sets common flags.
         *
         * This function corresponds to `socket(2)` on Unix and `WSASocketW` on
         * Windows.
         *
         * On Unix-like systems, the close-on-exec flag is set on the new socket.
         * Additionally, on Apple platforms `SOCK_NOSIGPIPE` is set. On Windows,
         * the socket is made non-inheritable.
         *
         * [Socket.newRaw] can be used if you don't want these flags to be set.
         */
        public fun new(domain: Domain, ty: Type, protocol: Protocol?): Result<Socket, Error> {
            val ty1 = setCommonType(ty)
            return Socket.newRaw(domain, ty1, protocol).andThen(::setCommonFlags)
        }

        /**
         * Creates a new socket ready to be configured.
         *
         * This function corresponds to `socket(2)` on Unix and `WSASocketW` on
         * Windows and simply creates a new socket, no other configuration is done.
         */
        public fun newRaw(domain: Domain, ty: Type, protocol: Protocol?): Result<Socket, Error> {
            val protocol1 = (protocol?.let({ p -> p.value }) ?: 0)
            return socket(domain.value, ty.value, protocol1).map({ Socket.fromRaw(it) })
        }

        /**
         * Creates a pair of sockets which are connected to each other.
         *
         * This function corresponds to `socketpair(2)`.
         *
         * This function sets the same flags as in done for [Socket.new],
         * [Socket.pairRaw] can be used if you don't want to set those flags.
         */
        public fun pair(domain: Domain, ty: Type, protocol: Protocol?): Result<Pair<Socket, Socket>, Error> {
            val ty1 = setCommonType(ty)
            val (a, b) = when (val tryResult = Socket.pairRaw(domain, ty1, protocol)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Pair<Socket, Socket>, Error>(tryResult.errValue()) }
            val a1 = when (val tryResult = setCommonFlags(a)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Pair<Socket, Socket>, Error>(tryResult.errValue()) }
            val b1 = when (val tryResult = setCommonFlags(b)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Pair<Socket, Socket>, Error>(tryResult.errValue()) }
            return Result.Ok<Pair<Socket, Socket>, Error>(Pair(a1, b1))
        }

        /**
         * Creates a pair of sockets which are connected to each other.
         *
         * This function corresponds to `socketpair(2)`.
         */
        public fun pairRaw(domain: Domain, ty: Type, protocol: Protocol?): Result<Pair<Socket, Socket>, Error> {
            val protocol1 = (protocol?.let({ p -> p.value }) ?: 0)
            return socketpair(domain.value, ty.value, protocol1).map({ param0 -> Pair(Socket.fromRaw(a), Socket.fromRaw(b)) })
        }

        public fun from(socket: TcpStream): Socket {
            Socket.fromRawFd(socket.intoRawFd())
            return Socket.fromRawSocket(socket.intoRawSocket())
        }

        public fun from(socket: TcpListener): Socket {
            Socket.fromRawFd(socket.intoRawFd())
            return Socket.fromRawSocket(socket.intoRawSocket())
        }

        public fun from(socket: UdpSocket): Socket {
            Socket.fromRawFd(socket.intoRawFd())
            return Socket.fromRawSocket(socket.intoRawSocket())
        }
    }
}

/**
 * Set `SOCK_CLOEXEC` and `NO_HANDLE_INHERIT` on the `ty`pe on platforms that
 * support it.
 */
internal fun setCommonType(ty: Type): Type {
    // On platforms that support it set `SOCK_CLOEXEC`.
    val ty1 = ty.cloexec()
    // On windows set `NO_HANDLE_INHERIT`.
    val ty2 = ty1.noInherit()
    return ty2
}

/**
 * Set `FD_CLOEXEC` and `NOSIGPIPE` on the `socket` for platforms that need it.
 *
 * Sockets created via `accept` should use `setCommonAcceptFlags` instead.
 */
internal fun setCommonFlags(socket: Socket): Result<Socket, Error> {
    // On platforms that don't have `SOCK_CLOEXEC` use `FD_CLOEXEC`.
    when (val tryResult = socket.setCloexec(true)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Socket, Error>(tryResult.errValue()) }
    // On Apple platforms set `NOSIGPIPE`.
    when (val tryResult = socket.setNosigpipe(true)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Socket, Error>(tryResult.errValue()) }
    return Result.Ok<Socket, Error>(socket)
}

/**
 * Set `FD_CLOEXEC` on the `socket` for platforms that need it.
 *
 * Unlike `setCommonFlags` we don't set `NOSIGPIPE` as that is inherited from
 * the listener. Furthermore, attempts to set it on a unix socket domain
 * results in an error.
 */
internal fun setCommonAcceptFlags(socket: Socket): Result<Socket, Error> {
    // On platforms that don't have `SOCK_CLOEXEC` use `FD_CLOEXEC`.
    when (val tryResult = socket.setCloexec(true)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Socket, Error>(tryResult.errValue()) }
    return Result.Ok<Socket, Error>(socket)
}

/**
 * A local interface specified by its index or an address assigned to it.
 *
 * `Index(0)` and `Address(Ipv4Addr.UNSPECIFIED)` are equivalent and indicate
 * that an appropriate interface should be selected by the system.
 */
public sealed class InterfaceIndexOrAddress {
    /**
     * An interface index.
     */
    public data class Index(public var value: UInt) : InterfaceIndexOrAddress()
    /**
     * An address assigned to an interface.
     */
    public data class Address(public var value: Ipv4Addr) : InterfaceIndexOrAddress()
}

internal fun fromLinger(linger: Linger): Duration? =
    if (linger.lOnoff == 0u.toUShort()) {
        null
    } else {
        Duration.fromSecs(linger.lLinger.toULong())
    }

internal fun intoLinger(duration: Duration?): Linger =
    when (duration) {
        null -> Linger(lOnoff = 0, lLinger = 0)
        else -> {
            val duration1 = duration
            Linger(lOnoff = 1, lLinger = duration1.asSecs())
        }
    }

public fun fromTcpStream(socket: Socket): TcpStream {
    TcpStream.fromRawFd(socket.intoRawFd())
    return TcpStream.fromRawSocket(socket.intoRawSocket())
}

public fun fromTcpListener(socket: Socket): TcpListener {
    TcpListener.fromRawFd(socket.intoRawFd())
    return TcpListener.fromRawSocket(socket.intoRawSocket())
}

public fun fromUdpSocket(socket: Socket): UdpSocket {
    UdpSocket.fromRawFd(socket.intoRawFd())
    return UdpSocket.fromRawSocket(socket.intoRawSocket())
}
