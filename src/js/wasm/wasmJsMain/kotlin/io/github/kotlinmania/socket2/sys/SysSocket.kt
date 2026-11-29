package io.github.kotlinmania.socket2.sys

import io.github.kotlinmania.socket2.Domain
import io.github.kotlinmania.socket2.InterfaceIndexOrAddress
import io.github.kotlinmania.socket2.Shutdown
import io.github.kotlinmania.socket2.SockAddr
import io.github.kotlinmania.socket2.SocketProtocol
import io.github.kotlinmania.socket2.SocketType
import io.github.kotlinmania.socket2.TcpKeepalive
import kotlin.time.Duration

private fun wasmJsUnsupported(op: String): Throwable =
    UnsupportedOperationException("SysSocket.$op is not available in browser WasmJS without OS socket syscalls")

internal actual class SysSocket internal constructor(
    actual val raw: Int,
) {
    actual fun bind(address: SockAddr): Result<Unit> = Result.failure(wasmJsUnsupported("bind($address)"))

    actual fun connect(address: SockAddr): Result<Unit> = Result.failure(wasmJsUnsupported("connect($address)"))

    actual fun connectTimeout(
        address: SockAddr,
        timeout: Duration,
    ): Result<Unit> = Result.failure(wasmJsUnsupported("connectTimeout($address, $timeout)"))

    actual fun listen(backlog: Int): Result<Unit> = Result.failure(wasmJsUnsupported("listen($backlog)"))

    actual fun accept(setCommonFlags: Boolean): Result<Pair<SysSocket, SockAddr>> =
        Result.failure(wasmJsUnsupported("accept($setCommonFlags)"))

    actual fun localAddr(): Result<SockAddr> = Result.failure(wasmJsUnsupported("localAddr"))

    actual fun peerAddr(): Result<SockAddr> = Result.failure(wasmJsUnsupported("peerAddr"))

    actual fun domain(): Result<Domain> = Result.failure(wasmJsUnsupported("domain"))

    actual fun protocol(): Result<SocketProtocol?> = Result.failure(wasmJsUnsupported("protocol"))

    actual fun type(): Result<SocketType> = Result.failure(wasmJsUnsupported("type"))

    actual fun isListener(): Result<Boolean> = Result.failure(wasmJsUnsupported("isListener"))

    actual fun tryClone(): Result<SysSocket> = Result.failure(wasmJsUnsupported("tryClone"))

    actual fun setNonblocking(nonblocking: Boolean): Result<Unit> =
        Result.failure(wasmJsUnsupported("setNonblocking($nonblocking)"))

    actual fun nonblocking(): Result<Boolean> = Result.failure(wasmJsUnsupported("nonblocking"))

    actual fun setCloexec(cloexec: Boolean): Result<Unit> = Result.failure(wasmJsUnsupported("setCloexec($cloexec)"))

    actual fun cloexec(): Result<Boolean> = Result.failure(wasmJsUnsupported("cloexec"))

    actual fun setNosigpipe(nosigpipe: Boolean): Result<Unit> =
        Result.failure(wasmJsUnsupported("setNosigpipe($nosigpipe)"))

    actual fun nosigpipe(): Result<Boolean> = Result.failure(wasmJsUnsupported("nosigpipe"))

    actual fun shutdown(how: Shutdown): Result<Unit> = Result.failure(wasmJsUnsupported("shutdown($how)"))

    actual fun recv(
        buffer: ByteArray,
        flags: Int,
    ): Result<Int> = Result.failure(wasmJsUnsupported("recv(${buffer.size}, $flags)"))

    actual fun recvFrom(
        buffer: ByteArray,
        flags: Int,
    ): Result<Pair<Int, SockAddr>> = Result.failure(wasmJsUnsupported("recvFrom(${buffer.size}, $flags)"))

    actual fun recvmsg(
        buffer: ByteArray,
        wantAddress: Boolean,
        controlOut: ByteArray?,
        flags: Int,
    ): Result<RecvMsgOutcome> =
        Result.failure(wasmJsUnsupported("recvmsg(${buffer.size}, $wantAddress, ${controlOut?.size}, $flags)"))

    actual fun send(
        buffer: ByteArray,
        flags: Int,
    ): Result<Int> = Result.failure(wasmJsUnsupported("send(${buffer.size}, $flags)"))

    actual fun sendTo(
        buffer: ByteArray,
        flags: Int,
        address: SockAddr,
    ): Result<Int> = Result.failure(wasmJsUnsupported("sendTo(${buffer.size}, $flags, $address)"))

    actual fun sendmsg(
        buffer: ByteArray,
        address: SockAddr?,
        control: ByteArray?,
        flags: Int,
    ): Result<Int> =
        Result.failure(wasmJsUnsupported("sendmsg(${buffer.size}, $address, ${control?.size}, $flags)"))

    actual fun close(): Result<Unit> = Result.failure(wasmJsUnsupported("close"))

    actual fun takeError(): Result<Int?> = Result.failure(wasmJsUnsupported("takeError"))

    actual fun reuseAddress(): Result<Boolean> = Result.failure(wasmJsUnsupported("reuseAddress"))

    actual fun setReuseAddress(reuse: Boolean): Result<Unit> =
        Result.failure(wasmJsUnsupported("setReuseAddress($reuse)"))

    actual fun reusePort(): Result<Boolean> = Result.failure(wasmJsUnsupported("reusePort"))

    actual fun setReusePort(reuse: Boolean): Result<Unit> =
        Result.failure(wasmJsUnsupported("setReusePort($reuse)"))

    actual fun broadcast(): Result<Boolean> = Result.failure(wasmJsUnsupported("broadcast"))

    actual fun setBroadcast(broadcast: Boolean): Result<Unit> =
        Result.failure(wasmJsUnsupported("setBroadcast($broadcast)"))

    actual fun keepalive(): Result<Boolean> = Result.failure(wasmJsUnsupported("keepalive"))

    actual fun setKeepalive(keepalive: Boolean): Result<Unit> =
        Result.failure(wasmJsUnsupported("setKeepalive($keepalive)"))

    actual fun linger(): Result<Duration?> = Result.failure(wasmJsUnsupported("linger"))

    actual fun setLinger(linger: Duration?): Result<Unit> =
        Result.failure(wasmJsUnsupported("setLinger($linger)"))

    actual fun outOfBandInline(): Result<Boolean> = Result.failure(wasmJsUnsupported("outOfBandInline"))

    actual fun setOutOfBandInline(oobInline: Boolean): Result<Unit> =
        Result.failure(wasmJsUnsupported("setOutOfBandInline($oobInline)"))

    actual fun sendBufferSize(): Result<Int> = Result.failure(wasmJsUnsupported("sendBufferSize"))

    actual fun setSendBufferSize(size: Int): Result<Unit> =
        Result.failure(wasmJsUnsupported("setSendBufferSize($size)"))

    actual fun recvBufferSize(): Result<Int> = Result.failure(wasmJsUnsupported("recvBufferSize"))

    actual fun setRecvBufferSize(size: Int): Result<Unit> =
        Result.failure(wasmJsUnsupported("setRecvBufferSize($size)"))

    actual fun readTimeout(): Result<Duration?> = Result.failure(wasmJsUnsupported("readTimeout"))

    actual fun setReadTimeout(duration: Duration?): Result<Unit> =
        Result.failure(wasmJsUnsupported("setReadTimeout($duration)"))

    actual fun writeTimeout(): Result<Duration?> = Result.failure(wasmJsUnsupported("writeTimeout"))

    actual fun setWriteTimeout(duration: Duration?): Result<Unit> =
        Result.failure(wasmJsUnsupported("setWriteTimeout($duration)"))

    actual fun nodelay(): Result<Boolean> = Result.failure(wasmJsUnsupported("nodelay"))

    actual fun setNodelay(nodelay: Boolean): Result<Unit> =
        Result.failure(wasmJsUnsupported("setNodelay($nodelay)"))

    actual fun ttl(): Result<UInt> = Result.failure(wasmJsUnsupported("ttl"))

    actual fun setTtl(ttl: UInt): Result<Unit> = Result.failure(wasmJsUnsupported("setTtl($ttl)"))

    actual fun tosV4(): Result<UInt> = Result.failure(wasmJsUnsupported("tosV4"))

    actual fun setTosV4(tos: UInt): Result<Unit> = Result.failure(wasmJsUnsupported("setTosV4($tos)"))

    actual fun headerIncludedV4(): Result<Boolean> = Result.failure(wasmJsUnsupported("headerIncludedV4"))

    actual fun setHeaderIncludedV4(included: Boolean): Result<Unit> =
        Result.failure(wasmJsUnsupported("setHeaderIncludedV4($included)"))

    actual fun multicastLoopV4(): Result<Boolean> = Result.failure(wasmJsUnsupported("multicastLoopV4"))

    actual fun setMulticastLoopV4(loopV4: Boolean): Result<Unit> =
        Result.failure(wasmJsUnsupported("setMulticastLoopV4($loopV4)"))

    actual fun multicastTtlV4(): Result<UInt> = Result.failure(wasmJsUnsupported("multicastTtlV4"))

    actual fun setMulticastTtlV4(ttl: UInt): Result<Unit> =
        Result.failure(wasmJsUnsupported("setMulticastTtlV4($ttl)"))

    actual fun joinMulticastV4(
        multiaddr: String,
        iface: InterfaceIndexOrAddress,
    ): Result<Unit> = Result.failure(wasmJsUnsupported("joinMulticastV4($multiaddr, $iface)"))

    actual fun leaveMulticastV4(
        multiaddr: String,
        iface: InterfaceIndexOrAddress,
    ): Result<Unit> = Result.failure(wasmJsUnsupported("leaveMulticastV4($multiaddr, $iface)"))

    actual fun onlyV6(): Result<Boolean> = Result.failure(wasmJsUnsupported("onlyV6"))

    actual fun setOnlyV6(onlyV6: Boolean): Result<Unit> =
        Result.failure(wasmJsUnsupported("setOnlyV6($onlyV6)"))

    actual fun headerIncludedV6(): Result<Boolean> = Result.failure(wasmJsUnsupported("headerIncludedV6"))

    actual fun setHeaderIncludedV6(included: Boolean): Result<Unit> =
        Result.failure(wasmJsUnsupported("setHeaderIncludedV6($included)"))

    actual fun multicastLoopV6(): Result<Boolean> = Result.failure(wasmJsUnsupported("multicastLoopV6"))

    actual fun setMulticastLoopV6(loopV6: Boolean): Result<Unit> =
        Result.failure(wasmJsUnsupported("setMulticastLoopV6($loopV6)"))

    actual fun multicastHopsV6(): Result<UInt> = Result.failure(wasmJsUnsupported("multicastHopsV6"))

    actual fun setMulticastHopsV6(hops: UInt): Result<Unit> =
        Result.failure(wasmJsUnsupported("setMulticastHopsV6($hops)"))

    actual fun unicastHopsV6(): Result<UInt> = Result.failure(wasmJsUnsupported("unicastHopsV6"))

    actual fun setUnicastHopsV6(hops: UInt): Result<Unit> =
        Result.failure(wasmJsUnsupported("setUnicastHopsV6($hops)"))

    actual fun joinMulticastV6(
        multiaddr: String,
        iface: UInt,
    ): Result<Unit> = Result.failure(wasmJsUnsupported("joinMulticastV6($multiaddr, $iface)"))

    actual fun leaveMulticastV6(
        multiaddr: String,
        iface: UInt,
    ): Result<Unit> = Result.failure(wasmJsUnsupported("leaveMulticastV6($multiaddr, $iface)"))

    actual fun tcpKeepaliveTime(): Result<Duration> = Result.failure(wasmJsUnsupported("tcpKeepaliveTime"))

    actual fun tcpKeepaliveInterval(): Result<Duration> = Result.failure(wasmJsUnsupported("tcpKeepaliveInterval"))

    actual fun tcpKeepaliveRetries(): Result<UInt> = Result.failure(wasmJsUnsupported("tcpKeepaliveRetries"))

    actual fun setTcpKeepalive(params: TcpKeepalive): Result<Unit> =
        Result.failure(wasmJsUnsupported("setTcpKeepalive($params)"))

    actual companion object {
        actual fun fromRaw(raw: Int): SysSocket = SysSocket(raw)

        actual fun new(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol?,
            setCommonFlags: Boolean,
        ): Result<SysSocket> =
            Result.failure(wasmJsUnsupported("new($domain, $type, $protocol, $setCommonFlags)"))

        actual fun pair(
            domain: Domain,
            type: SocketType,
            protocol: SocketProtocol?,
            setCommonFlags: Boolean,
        ): Result<Pair<SysSocket, SysSocket>> =
            Result.failure(wasmJsUnsupported("pair($domain, $type, $protocol, $setCommonFlags)"))

        actual fun tempSocketPath(fileName: String): String = fileName

        actual fun unlinkPath(path: String) {
            path.length
        }
    }
}
