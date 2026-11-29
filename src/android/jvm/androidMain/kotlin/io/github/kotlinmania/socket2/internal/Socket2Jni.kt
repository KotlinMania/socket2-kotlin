package io.github.kotlinmania.socket2.internal

internal object Socket2Jni {
    init {
        System.loadLibrary("socket2_jni")
    }

    @JvmStatic
    external fun socket(
        domain: Int,
        type: Int,
        protocol: Int,
        setCommonFlags: Int,
    ): Int

    @JvmStatic
    external fun socketpair(
        domain: Int,
        type: Int,
        protocol: Int,
        outPair: IntArray,
        setCommonFlags: Int,
    ): Int

    @JvmStatic
    external fun bind(
        fd: Int,
        family: Int,
        pad: ByteArray,
        addrlen: Int,
    ): Int

    @JvmStatic
    external fun connect(
        fd: Int,
        family: Int,
        pad: ByteArray,
        addrlen: Int,
    ): Int

    @JvmStatic
    external fun pollConnect(
        fd: Int,
        timeoutMs: Int,
    ): Int

    @JvmStatic
    external fun listen(
        fd: Int,
        backlog: Int,
    ): Int

    @JvmStatic
    external fun accept(
        fd: Int,
        metaOut: IntArray,
        padOut: ByteArray,
        setCommonFlags: Int,
    ): Int

    @JvmStatic
    external fun getsockname(
        fd: Int,
        metaOut: IntArray,
        padOut: ByteArray,
    ): Int

    @JvmStatic
    external fun getpeername(
        fd: Int,
        metaOut: IntArray,
        padOut: ByteArray,
    ): Int

    @JvmStatic
    external fun tryClone(fd: Int): Int

    @JvmStatic
    external fun setNonblocking(
        fd: Int,
        nonblocking: Int,
    ): Int

    @JvmStatic
    external fun getNonblocking(fd: Int): Int

    @JvmStatic
    external fun setCloexec(
        fd: Int,
        cloexec: Int,
    ): Int

    @JvmStatic
    external fun getCloexec(fd: Int): Int

    @JvmStatic
    external fun setNosigpipe(
        fd: Int,
        nosigpipe: Int,
    ): Int

    @JvmStatic
    external fun getNosigpipe(fd: Int): Int

    @JvmStatic
    external fun getDomain(fd: Int): Int

    @JvmStatic
    external fun getProtocol(fd: Int): Int

    @JvmStatic
    external fun getsockoptInt(
        fd: Int,
        level: Int,
        optname: Int,
        outVal: IntArray,
    ): Int

    @JvmStatic
    external fun setsockoptInt(
        fd: Int,
        level: Int,
        optname: Int,
        value: Int,
    ): Int

    @JvmStatic
    external fun getLinger(
        fd: Int,
        outPair: IntArray,
    ): Int

    @JvmStatic
    external fun setLinger(
        fd: Int,
        hasLinger: Int,
        secs: Int,
    ): Int

    @JvmStatic
    external fun getTimeout(
        fd: Int,
        isWrite: Int,
        outMicros: LongArray,
    ): Int

    @JvmStatic
    external fun setTimeout(
        fd: Int,
        isWrite: Int,
        micros: Long,
    ): Int

    @JvmStatic
    external fun setTcpKeepaliveParams(
        fd: Int,
        timeMs: Long,
        intervalMs: Long,
        retries: Int,
    ): Int

    @JvmStatic
    external fun getTcpKeepaliveInfo(
        fd: Int,
        which: Int,
    ): Int

    @JvmStatic
    external fun multicastV4(
        fd: Int,
        join: Int,
        multiaddr: String,
        ifaceAddr: String?,
        ifaceIndex: Int,
        useIndex: Int,
    ): Int

    @JvmStatic
    external fun multicastV6(
        fd: Int,
        join: Int,
        multiaddr: String,
        ifaceIndex: Int,
    ): Int

    @JvmStatic
    external fun shutdown(
        fd: Int,
        how: Int,
    ): Int

    @JvmStatic
    external fun close(fd: Int): Int

    @JvmStatic
    external fun recv(
        fd: Int,
        buf: ByteArray,
        flags: Int,
    ): Int

    @JvmStatic
    external fun recvfrom(
        fd: Int,
        buf: ByteArray,
        flags: Int,
        metaOut: IntArray,
        padOut: ByteArray,
    ): Int

    @JvmStatic
    external fun send(
        fd: Int,
        buf: ByteArray,
        flags: Int,
    ): Int

    @JvmStatic
    external fun sendto(
        fd: Int,
        buf: ByteArray,
        flags: Int,
        family: Int,
        pad: ByteArray,
        addrlen: Int,
    ): Int

    @JvmStatic
    external fun sendmsg(
        fd: Int,
        buf: ByteArray,
        hasAddr: Int,
        family: Int,
        pad: ByteArray?,
        addrlen: Int,
        ctrl: ByteArray?,
        flags: Int,
    ): Int

    @JvmStatic
    external fun recvmsg(
        fd: Int,
        buf: ByteArray,
        wantAddr: Int,
        metaOut: IntArray,
        padOut: ByteArray?,
        ctrlOut: ByteArray?,
        flags: Int,
    ): Int

    @JvmStatic
    external fun getErrno(): Int

    @JvmStatic
    external fun strerror(errnum: Int): String

    @JvmStatic
    external fun unlink(path: String): Int

    @JvmStatic
    external fun optConst(id: Int): Int
}
