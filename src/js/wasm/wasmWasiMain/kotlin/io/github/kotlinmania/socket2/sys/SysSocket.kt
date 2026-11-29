package io.github.kotlinmania.socket2.sys

import io.github.kotlinmania.socket2.Domain
import io.github.kotlinmania.socket2.InterfaceIndexOrAddress
import io.github.kotlinmania.socket2.Shutdown
import io.github.kotlinmania.socket2.SockAddr
import io.github.kotlinmania.socket2.SocketProtocol
import io.github.kotlinmania.socket2.SocketType
import io.github.kotlinmania.socket2.TcpKeepalive
import kotlin.time.Duration

private fun wasiUnsupported(detail: String): Throwable =
    UnsupportedOperationException("SysSocket $detail requires WASI Preview 2 (wasi:sockets)")

internal actual class SysSocket internal constructor(
    actual val raw: Int,
) {
    actual fun bind(address: SockAddr): Result<Unit> =
        Result.failure(wasiUnsupported("bind($address)"))

    actual fun connect(address: SockAddr): Result<Unit> =
        Result.failure(wasiUnsupported("connect($address)"))

    actual fun connectTimeout(
        address: SockAddr,
        timeout: Duration,
    ): Result<Unit> = Result.failure(wasiUnsupported("connectTimeout($address, $timeout)"))

    actual fun listen(backlog: Int): Result<Unit> =
        Result.failure(wasiUnsupported("listen($backlog)"))

    actual fun accept(setCommonFlags: Boolean): Result<Pair<SysSocket, SockAddr>> =
        Result.failure(wasiUnsupported("accept($setCommonFlags)"))

    actual fun localAddr(): Result<SockAddr> = Result.failure(wasiUnsupported("localAddr"))

    actual fun peerAddr(): Result<SockAddr> = Result.failure(wasiUnsupported("peerAddr"))

    actual fun domain(): Result<Domain> = Result.failure(wasiUnsupported("domain"))

    actual fun protocol(): Result<SocketProtocol?> = Result.failure(wasiUnsupported("protocol"))

    actual fun type(): Result<SocketType> = Result.failure(wasiUnsupported("type"))

    actual fun isListener(): Result<Boolean> = Result.failure(wasiUnsupported("isListener"))

    actual fun tryClone(): Result<SysSocket> =
        Result.failure(UnsupportedOperationException("SysSocket clone not supported on WASI"))

    actual fun setNonblocking(nonblocking: Boolean): Result<Unit> =
        if (nonblocking) {
            Result.success(Unit)
        } else {
            Result.failure(UnsupportedOperationException("Blocking sockets are unsupported in WASI Preview 2"))
        }

    actual fun nonblocking(): Result<Boolean> = Result.success(true)

    actual fun setCloexec(cloexec: Boolean): Result<Unit> =
        if (cloexec) {
            Result.success(Unit)
        } else {
            Result.failure(UnsupportedOperationException("Disabling close-on-exec is unsupported on WASI"))
        }

    actual fun cloexec(): Result<Boolean> = Result.success(true)

    actual fun setNosigpipe(nosigpipe: Boolean): Result<Unit> =
        Result.failure(wasiUnsupported("setNosigpipe($nosigpipe)"))

    actual fun nosigpipe(): Result<Boolean> = Result.failure(wasiUnsupported("nosigpipe"))

    actual fun shutdown(how: Shutdown): Result<Unit> {
        val wasiShutdown =
            when (how) {
                Shutdown.Read -> WasiShutdownType.Receive
                Shutdown.Write -> WasiShutdownType.Send
                Shutdown.Both -> WasiShutdownType.Both
            }
        return Result.failure(wasiUnsupported("shutdown($wasiShutdown)"))
    }

    actual fun recv(
        buffer: ByteArray,
        flags: Int,
    ): Result<Int> = Result.failure(wasiUnsupported("recv(${buffer.size}, $flags)"))

    actual fun recvFrom(
        buffer: ByteArray,
        flags: Int,
    ): Result<Pair<Int, SockAddr>> = Result.failure(wasiUnsupported("recvFrom(${buffer.size}, $flags)"))

    actual fun recvmsg(
        buffer: ByteArray,
        wantAddress: Boolean,
        controlOut: ByteArray?,
        flags: Int,
    ): Result<RecvMsgOutcome> =
        Result.failure(wasiUnsupported("recvmsg(${buffer.size}, $wantAddress, ${controlOut?.size}, $flags)"))

    actual fun send(
        buffer: ByteArray,
        flags: Int,
    ): Result<Int> = Result.failure(wasiUnsupported("send(${buffer.size}, $flags)"))

    actual fun sendTo(
        buffer: ByteArray,
        flags: Int,
        address: SockAddr,
    ): Result<Int> = Result.failure(wasiUnsupported("sendTo(${buffer.size}, $flags, $address)"))

    actual fun sendmsg(
        buffer: ByteArray,
        address: SockAddr?,
        control: ByteArray?,
        flags: Int,
    ): Result<Int> =
        Result.failure(wasiUnsupported("sendmsg(${buffer.size}, $address, ${control?.size}, $flags)"))

    actual fun close(): Result<Unit> = Result.failure(wasiUnsupported("close"))

    actual fun takeError(): Result<Int?> = Result.failure(wasiUnsupported("takeError"))

    actual fun reuseAddress(): Result<Boolean> = Result.success(true)

    actual fun setReuseAddress(reuse: Boolean): Result<Unit> =
        if (reuse) {
            Result.success(Unit)
        } else {
            Result.failure(wasiUnsupported("setReuseAddress(false)"))
        }

    actual fun reusePort(): Result<Boolean> =
        Result.failure(UnsupportedOperationException("SO_REUSEPORT not supported on WASI"))

    actual fun setReusePort(reuse: Boolean): Result<Unit> =
        Result.failure(UnsupportedOperationException("SO_REUSEPORT($reuse) not supported on WASI"))

    actual fun broadcast(): Result<Boolean> =
        Result.failure(UnsupportedOperationException("SO_BROADCAST not supported on WASI"))

    actual fun setBroadcast(broadcast: Boolean): Result<Unit> =
        Result.failure(UnsupportedOperationException("SO_BROADCAST($broadcast) not supported on WASI"))

    actual fun keepalive(): Result<Boolean> = Result.failure(wasiUnsupported("keepalive"))

    actual fun setKeepalive(keepalive: Boolean): Result<Unit> =
        Result.failure(wasiUnsupported("setKeepalive($keepalive)"))

    actual fun linger(): Result<Duration?> = Result.failure(wasiUnsupported("linger"))

    actual fun setLinger(linger: Duration?): Result<Unit> = Result.failure(wasiUnsupported("setLinger($linger)"))

    actual fun outOfBandInline(): Result<Boolean> = Result.failure(wasiUnsupported("outOfBandInline"))

    actual fun setOutOfBandInline(oobInline: Boolean): Result<Unit> =
        Result.failure(wasiUnsupported("setOutOfBandInline($oobInline)"))

    actual fun sendBufferSize(): Result<Int> = Result.failure(wasiUnsupported("sendBufferSize"))

    actual fun setSendBufferSize(size: Int): Result<Unit> =
        Result.failure(wasiUnsupported("setSendBufferSize($size)"))

    actual fun recvBufferSize(): Result<Int> = Result.failure(wasiUnsupported("recvBufferSize"))

    actual fun setRecvBufferSize(size: Int): Result<Unit> =
        Result.failure(wasiUnsupported("setRecvBufferSize($size)"))

    actual fun readTimeout(): Result<Duration?> = Result.failure(wasiUnsupported("readTimeout"))

    actual fun setReadTimeout(duration: Duration?): Result<Unit> =
        Result.failure(wasiUnsupported("setReadTimeout($duration)"))

    actual fun writeTimeout(): Result<Duration?> = Result.failure(wasiUnsupported("writeTimeout"))

    actual fun setWriteTimeout(duration: Duration?): Result<Unit> =
        Result.failure(wasiUnsupported("setWriteTimeout($duration)"))

    actual fun nodelay(): Result<Boolean> =
        Result.failure(UnsupportedOperationException("TCP_NODELAY not exposed in WASI Preview 2"))

    actual fun setNodelay(nodelay: Boolean): Result<Unit> =
        Result.failure(UnsupportedOperationException("TCP_NODELAY($nodelay) not exposed in WASI Preview 2"))

    actual fun ttl(): Result<UInt> = Result.failure(wasiUnsupported("ttl"))

    actual fun setTtl(ttl: UInt): Result<Unit> = Result.failure(wasiUnsupported("setTtl($ttl)"))

    actual fun tosV4(): Result<UInt> = Result.failure(wasiUnsupported("tosV4"))

    actual fun setTosV4(tos: UInt): Result<Unit> = Result.failure(wasiUnsupported("setTosV4($tos)"))

    actual fun headerIncludedV4(): Result<Boolean> = Result.failure(wasiUnsupported("headerIncludedV4"))

    actual fun setHeaderIncludedV4(included: Boolean): Result<Unit> =
        Result.failure(wasiUnsupported("setHeaderIncludedV4($included)"))

    actual fun multicastLoopV4(): Result<Boolean> = Result.failure(wasiUnsupported("multicastLoopV4"))

    actual fun setMulticastLoopV4(loopV4: Boolean): Result<Unit> =
        Result.failure(wasiUnsupported("setMulticastLoopV4($loopV4)"))

    actual fun multicastTtlV4(): Result<UInt> = Result.failure(wasiUnsupported("multicastTtlV4"))

    actual fun setMulticastTtlV4(ttl: UInt): Result<Unit> =
        Result.failure(wasiUnsupported("setMulticastTtlV4($ttl)"))

    actual fun joinMulticastV4(
        multiaddr: String,
        iface: InterfaceIndexOrAddress,
    ): Result<Unit> = Result.failure(wasiUnsupported("joinMulticastV4($multiaddr, $iface)"))

    actual fun leaveMulticastV4(
        multiaddr: String,
        iface: InterfaceIndexOrAddress,
    ): Result<Unit> = Result.failure(wasiUnsupported("leaveMulticastV4($multiaddr, $iface)"))

    actual fun onlyV6(): Result<Boolean> = Result.failure(wasiUnsupported("onlyV6"))

    actual fun setOnlyV6(onlyV6: Boolean): Result<Unit> = Result.failure(wasiUnsupported("setOnlyV6($onlyV6)"))

    actual fun headerIncludedV6(): Result<Boolean> = Result.failure(wasiUnsupported("headerIncludedV6"))

    actual fun setHeaderIncludedV6(included: Boolean): Result<Unit> =
        Result.failure(wasiUnsupported("setHeaderIncludedV6($included)"))

    actual fun multicastLoopV6(): Result<Boolean> = Result.failure(wasiUnsupported("multicastLoopV6"))

    actual fun setMulticastLoopV6(loopV6: Boolean): Result<Unit> =
        Result.failure(wasiUnsupported("setMulticastLoopV6($loopV6)"))

    actual fun multicastHopsV6(): Result<UInt> = Result.failure(wasiUnsupported("multicastHopsV6"))

    actual fun setMulticastHopsV6(hops: UInt): Result<Unit> =
        Result.failure(wasiUnsupported("setMulticastHopsV6($hops)"))

    actual fun unicastHopsV6(): Result<UInt> = Result.failure(wasiUnsupported("unicastHopsV6"))

    actual fun setUnicastHopsV6(hops: UInt): Result<Unit> =
        Result.failure(wasiUnsupported("setUnicastHopsV6($hops)"))

    actual fun joinMulticastV6(
        multiaddr: String,
        iface: UInt,
    ): Result<Unit> = Result.failure(wasiUnsupported("joinMulticastV6($multiaddr, $iface)"))

    actual fun leaveMulticastV6(
        multiaddr: String,
        iface: UInt,
    ): Result<Unit> = Result.failure(wasiUnsupported("leaveMulticastV6($multiaddr, $iface)"))

    actual fun tcpKeepaliveTime(): Result<Duration> = Result.failure(wasiUnsupported("tcpKeepaliveTime"))

    actual fun tcpKeepaliveInterval(): Result<Duration> = Result.failure(wasiUnsupported("tcpKeepaliveInterval"))

    actual fun tcpKeepaliveRetries(): Result<UInt> = Result.failure(wasiUnsupported("tcpKeepaliveRetries"))

    actual fun setTcpKeepalive(params: TcpKeepalive): Result<Unit> =
        Result.failure(wasiUnsupported("setTcpKeepalive($params)"))

    actual companion object {
        actual fun fromRaw(raw: Int): SysSocket = SysSocket(raw)

        actual fun new(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol?,
            setCommonFlags: Boolean,
        ): Result<SysSocket> {
            val family =
                when (domain) {
                    Domain.IPV4 -> WasiIpAddressFamily.IPv4
                    Domain.IPV6 -> WasiIpAddressFamily.IPv6
                    else -> return Result.failure(UnsupportedOperationException("Domain $domain not supported on WASI"))
                }
            return Result.failure(
                UnsupportedOperationException(
                    "WASI socket creation for $family ($type, $protocol, $setCommonFlags) requires WASI Preview 2 " +
                        "(wasi:sockets/${if (type == SocketType.STREAM) "tcp" else "udp"}-create-socket)",
                ),
            )
        }

        actual fun pair(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol?,
            setCommonFlags: Boolean,
        ): Result<Pair<SysSocket, SysSocket>> =
            Result.failure(
                UnsupportedOperationException(
                    "Socketpair ($domain, $type, $protocol, $setCommonFlags) not supported on WASI",
                ),
            )

        actual fun tempSocketPath(fileName: String): String = fileName

        actual fun unlinkPath(path: String) {
            path.length
        }
    }
}
