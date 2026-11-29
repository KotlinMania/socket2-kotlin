import Foundation
import KotlinStdlib
import Testing
import Socket2

@Suite("Socket2 Swift Export Behavioral Tests")
struct Socket2ExportTests {
    @Test("Domain, SocketType, SocketProtocol, Shutdown, and RecvFlags export cleanly")
    func valueTypesAndConstants() {
        let ipv4 = Domain.Companion.shared.IPV4
        let ipv6 = Domain.Companion.shared.IPV6
        let unix = Domain.Companion.shared.UNIX
        #expect(ipv4.toInt() != 0)
        #expect(ipv6.toInt() != ipv4.toInt())
        #expect(unix.toInt() != 0)
        #expect(ipv4.fmt() == "AF_INET")
        #expect(ipv6.fmt() == "AF_INET6")

        let stream = SocketType.Companion.shared.STREAM
        let dgram = SocketType.Companion.shared.DGRAM
        #expect(stream.value != 0)
        #expect(dgram.value != stream.value)
        #expect(stream.nonblocking().value != stream.value)
        #expect(stream.cloexec().value != stream.value)

        let tcp = SocketProtocol.Companion.shared.TCP
        let udp = SocketProtocol.Companion.shared.UDP
        #expect(tcp.value != 0)
        #expect(udp.value != tcp.value)

        #expect(Shutdown.Read.value != Shutdown.Write.value)
        #expect(Shutdown.Both.value != Shutdown.Read.value)

        let flags = RecvFlags(value: 0)
        #expect(!flags.isTruncated())
        #expect(!flags.isOutOfBand())
    }

    @Test("SockAddr IPv4 and IPv6 round-trip behavioral verification")
    func sockAddrRoundTrip() {
        let v4 = SocketAddr.V4(address: "127.0.0.1", port: 9876)
        let sockV4 = SockAddr.Companion.shared.from(addr: v4)
        #expect(sockV4.isIpv4())
        #expect(!sockV4.isIpv6())
        #expect(sockV4.domain() == Domain.Companion.shared.IPV4)
        let decodedV4 = sockV4.asSocketIpv4()
        #expect(decodedV4 != nil)
        #expect(decodedV4?.address == "127.0.0.1")
        #expect(decodedV4?.port == 9876)

        let v6 = SocketAddr.V6(address: "::1", port: 8443, flow: 0, scope: 0)
        let sockV6 = SockAddr.Companion.shared.from(addr: v6)
        #expect(sockV6.isIpv6())
        #expect(!sockV6.isIpv4())
        #expect(sockV6.domain() == Domain.Companion.shared.IPV6)
        let decodedV6 = sockV6.asSocketIpv6()
        #expect(decodedV6 != nil)
        #expect(decodedV6?.address == "::1")
        #expect(decodedV6?.port == 8443)
    }

    @Test("MaybeUninitSlice, MsgHdr, MsgHdrMut, and TcpKeepalive export cleanly")
    func sliceAndMessageHeaders() {
        let slice = MaybeUninitSlice(size: 16)
        #expect(slice.size == 16)
        #expect(slice.asSlice().size == 16)
        let _ = slice.asMutPtr()

        let dest = SockAddr.Companion.shared.from(addr: SocketAddr.V4(address: "127.0.0.1", port: 54321))
        let hdr = MsgHdr.Companion.shared.new().withAddr(addr: dest)
        #expect(hdr.fmt() == "MsgHdr")
        let _ = hdr.addrPtr()

        let hdrMut = MsgHdrMut.Companion.shared.new().withAddr(addr: dest).withBuffers(bufs: [slice])
        #expect(hdrMut.controlLen() == 0)
        let _ = hdrMut.addrMutPtr()

        let keepalive = TcpKeepalive.Companion.shared.new().withRetries(retries: 5)
        #expect(keepalive.retries == 5)
    }

    @Test("Live TCP loopback socket bind, listen, connect, accept, send, recv, and close")
    func liveTcpLoopbackRoundTrip() {
        let listener = Socket.Companion.shared.createSocket(
            domain: Domain.Companion.shared.IPV4,
            type: SocketType.Companion.shared.STREAM,
            protocol: SocketProtocol.Companion.shared.TCP
        )
        let loopbackEphemeral = SockAddr.Companion.shared.from(
            addr: SocketAddr.V4(address: "127.0.0.1", port: 0)
        )
        listener.bindAddress(address: loopbackEphemeral)
        listener.listenBacklog(backlog: 16)
        let boundAddr = listener.localAddress()
        #expect((boundAddr.asSocketIpv4()?.port ?? 0) > 0)

        let client = Socket.Companion.shared.createSocket(
            domain: Domain.Companion.shared.IPV4,
            type: SocketType.Companion.shared.STREAM,
            protocol: SocketProtocol.Companion.shared.TCP
        )
        client.connectAddress(address: boundAddr)
        let serverPeer = listener.acceptSocket()

        let payload = ExportedKotlinPackages.kotlin.ByteArray(size: 4)
        payload._set(index: 0, value: 0x70)
        payload._set(index: 1, value: 0x69)
        payload._set(index: 2, value: 0x6E)
        payload._set(index: 3, value: 0x67)
        let sent = client.sendBytes(buffer: payload, flags: 0)
        #expect(sent == 4)

        let recvBuf = ExportedKotlinPackages.kotlin.ByteArray(size: 4)
        let recvd = serverPeer.recvBytes(buffer: recvBuf, flags: 0)
        #expect(recvd == 4)
        #expect(recvBuf._get(index: 0) == 0x70)
        #expect(recvBuf._get(index: 3) == 0x67)

        let sockRef = SockRef.Companion.shared.from(socket: serverPeer)
        #expect(sockRef.deref().asRaw() == serverPeer.asRaw())

        client.closeSocket()
        serverPeer.closeSocket()
        listener.closeSocket()
    }
}
