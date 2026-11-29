package io.github.kotlinmania.socket2.sys

import io.github.kotlinmania.socket2.Domain
import io.github.kotlinmania.socket2.InterfaceIndexOrAddress
import io.github.kotlinmania.socket2.Shutdown
import io.github.kotlinmania.socket2.SockAddr
import io.github.kotlinmania.socket2.SocketProtocol
import io.github.kotlinmania.socket2.SocketType
import io.github.kotlinmania.socket2.TcpKeepalive
import kotlin.time.Duration

internal data class RecvMsgOutcome(
    val bytesRead: Int,
    val msgFlags: Int,
    val controlLen: Int,
    val address: SockAddr?,
)

/**
 * Platform-specific low-level socket handle and syscall bridge.
 */
internal expect class SysSocket {
    val raw: Int

    fun bind(address: SockAddr): Result<Unit>

    fun connect(address: SockAddr): Result<Unit>

    fun connectTimeout(
        address: SockAddr,
        timeout: Duration,
    ): Result<Unit>

    fun listen(backlog: Int): Result<Unit>

    fun accept(setCommonFlags: Boolean): Result<Pair<SysSocket, SockAddr>>

    fun localAddr(): Result<SockAddr>

    fun peerAddr(): Result<SockAddr>

    fun domain(): Result<Domain>

    fun protocol(): Result<SocketProtocol?>

    fun type(): Result<SocketType>

    fun isListener(): Result<Boolean>

    fun tryClone(): Result<SysSocket>

    fun setNonblocking(nonblocking: Boolean): Result<Unit>

    fun nonblocking(): Result<Boolean>

    fun setCloexec(cloexec: Boolean): Result<Unit>

    fun cloexec(): Result<Boolean>

    fun setNosigpipe(nosigpipe: Boolean): Result<Unit>

    fun nosigpipe(): Result<Boolean>

    fun shutdown(how: Shutdown): Result<Unit>

    fun recv(
        buffer: ByteArray,
        flags: Int,
    ): Result<Int>

    fun recvFrom(
        buffer: ByteArray,
        flags: Int,
    ): Result<Pair<Int, SockAddr>>

    fun recvmsg(
        buffer: ByteArray,
        wantAddress: Boolean,
        controlOut: ByteArray?,
        flags: Int,
    ): Result<RecvMsgOutcome>

    fun send(
        buffer: ByteArray,
        flags: Int,
    ): Result<Int>

    fun sendTo(
        buffer: ByteArray,
        flags: Int,
        address: SockAddr,
    ): Result<Int>

    fun sendmsg(
        buffer: ByteArray,
        address: SockAddr?,
        control: ByteArray?,
        flags: Int,
    ): Result<Int>

    fun close(): Result<Unit>

    fun takeError(): Result<Int?>

    fun reuseAddress(): Result<Boolean>

    fun setReuseAddress(reuse: Boolean): Result<Unit>

    fun reusePort(): Result<Boolean>

    fun setReusePort(reuse: Boolean): Result<Unit>

    fun broadcast(): Result<Boolean>

    fun setBroadcast(broadcast: Boolean): Result<Unit>

    fun keepalive(): Result<Boolean>

    fun setKeepalive(keepalive: Boolean): Result<Unit>

    fun linger(): Result<Duration?>

    fun setLinger(linger: Duration?): Result<Unit>

    fun outOfBandInline(): Result<Boolean>

    fun setOutOfBandInline(oobInline: Boolean): Result<Unit>

    fun sendBufferSize(): Result<Int>

    fun setSendBufferSize(size: Int): Result<Unit>

    fun recvBufferSize(): Result<Int>

    fun setRecvBufferSize(size: Int): Result<Unit>

    fun readTimeout(): Result<Duration?>

    fun setReadTimeout(duration: Duration?): Result<Unit>

    fun writeTimeout(): Result<Duration?>

    fun setWriteTimeout(duration: Duration?): Result<Unit>

    fun nodelay(): Result<Boolean>

    fun setNodelay(nodelay: Boolean): Result<Unit>

    fun ttl(): Result<UInt>

    fun setTtl(ttl: UInt): Result<Unit>

    fun tosV4(): Result<UInt>

    fun setTosV4(tos: UInt): Result<Unit>

    fun headerIncludedV4(): Result<Boolean>

    fun setHeaderIncludedV4(included: Boolean): Result<Unit>

    fun multicastLoopV4(): Result<Boolean>

    fun setMulticastLoopV4(loopV4: Boolean): Result<Unit>

    fun multicastTtlV4(): Result<UInt>

    fun setMulticastTtlV4(ttl: UInt): Result<Unit>

    fun joinMulticastV4(
        multiaddr: String,
        iface: InterfaceIndexOrAddress,
    ): Result<Unit>

    fun leaveMulticastV4(
        multiaddr: String,
        iface: InterfaceIndexOrAddress,
    ): Result<Unit>

    fun onlyV6(): Result<Boolean>

    fun setOnlyV6(onlyV6: Boolean): Result<Unit>

    fun headerIncludedV6(): Result<Boolean>

    fun setHeaderIncludedV6(included: Boolean): Result<Unit>

    fun multicastLoopV6(): Result<Boolean>

    fun setMulticastLoopV6(loopV6: Boolean): Result<Unit>

    fun multicastHopsV6(): Result<UInt>

    fun setMulticastHopsV6(hops: UInt): Result<Unit>

    fun unicastHopsV6(): Result<UInt>

    fun setUnicastHopsV6(hops: UInt): Result<Unit>

    fun joinMulticastV6(
        multiaddr: String,
        iface: UInt,
    ): Result<Unit>

    fun leaveMulticastV6(
        multiaddr: String,
        iface: UInt,
    ): Result<Unit>

    fun tcpKeepaliveTime(): Result<Duration>

    fun tcpKeepaliveInterval(): Result<Duration>

    fun tcpKeepaliveRetries(): Result<UInt>

    fun setTcpKeepalive(params: TcpKeepalive): Result<Unit>

    companion object {
        fun fromRaw(raw: Int): SysSocket

        fun new(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol?,
            setCommonFlags: Boolean,
        ): Result<SysSocket>

        fun pair(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol?,
            setCommonFlags: Boolean,
        ): Result<Pair<SysSocket, SysSocket>>

        fun tempSocketPath(fileName: String): String

        fun unlinkPath(path: String)
    }
}
