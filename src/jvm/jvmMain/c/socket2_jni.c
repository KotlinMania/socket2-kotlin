#include <jni.h>
#include "socket2_impl.h"

#ifdef __cplusplus
extern "C" {
#endif

static void s2_jni_fill_addr(JNIEnv* env, Socket2AddrStorage* st, jint family, jbyteArray pad, jint addrlen) {
    memset(&st->storage, 0, sizeof(st->storage));
    s2_impl_addr_storage_set_family(st, (uint16_t)family, (uint32_t)addrlen);
    if (pad != NULL) {
        jsize plen = (*env)->GetArrayLength(env, pad);
        if (plen > 0) {
            jbyte* bytes = (*env)->GetByteArrayElements(env, pad, NULL);
            if (bytes != NULL) {
                s2_impl_addr_storage_set_padding(st, (const uint8_t*)bytes, (uint32_t)plen);
                (*env)->ReleaseByteArrayElements(env, pad, bytes, JNI_ABORT);
            }
        }
    }
}

static void s2_jni_read_addr(JNIEnv* env, const Socket2AddrStorage* st, uint32_t addrlen, jintArray meta_out, jbyteArray pad_out) {
    if (meta_out != NULL && (*env)->GetArrayLength(env, meta_out) >= 2) {
        jint meta[2];
        meta[0] = (jint)s2_impl_addr_storage_get_family(st);
        meta[1] = (jint)addrlen;
        (*env)->SetIntArrayRegion(env, meta_out, 0, 2, meta);
    }
    if (pad_out != NULL) {
        jsize plen = (*env)->GetArrayLength(env, pad_out);
        if (plen > 0) {
            uint8_t tmp[128];
            memset(tmp, 0, sizeof(tmp));
            uint32_t copy_len = (uint32_t)plen < 126u ? (uint32_t)plen : 126u;
            s2_impl_addr_storage_get_padding(st, tmp, copy_len);
            (*env)->SetByteArrayRegion(env, pad_out, 0, (jsize)copy_len, (const jbyte*)tmp);
        }
    }
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_socket(
    JNIEnv* env, jclass clazz, jint domain, jint type, jint protocol, jint setCommonFlags) {
    (void)env; (void)clazz;
    return (jint)s2_impl_socket((int)domain, (int)type, (int)protocol, (int)setCommonFlags);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_socketpair(
    JNIEnv* env, jclass clazz, jint domain, jint type, jint protocol, jintArray outPair, jint setCommonFlags) {
    (void)clazz;
    int sv[2] = { -1, -1 };
    int rc = s2_impl_socketpair((int)domain, (int)type, (int)protocol, sv, (int)setCommonFlags);
    if (rc == 0 && outPair != NULL && (*env)->GetArrayLength(env, outPair) >= 2) {
        jint jsv[2] = { (jint)sv[0], (jint)sv[1] };
        (*env)->SetIntArrayRegion(env, outPair, 0, 2, jsv);
    }
    return (jint)rc;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_bind(
    JNIEnv* env, jclass clazz, jint fd, jint family, jbyteArray pad, jint addrlen) {
    (void)clazz;
    Socket2AddrStorage st;
    s2_jni_fill_addr(env, &st, family, pad, addrlen);
    return (jint)s2_impl_bind((int)fd, &st, (uint32_t)addrlen);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_connect(
    JNIEnv* env, jclass clazz, jint fd, jint family, jbyteArray pad, jint addrlen) {
    (void)clazz;
    Socket2AddrStorage st;
    s2_jni_fill_addr(env, &st, family, pad, addrlen);
    return (jint)s2_impl_connect((int)fd, &st, (uint32_t)addrlen);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_pollConnect(
    JNIEnv* env, jclass clazz, jint fd, jint timeoutMs) {
    (void)env; (void)clazz;
    return (jint)s2_impl_poll_connect((int)fd, (int)timeoutMs);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_listen(
    JNIEnv* env, jclass clazz, jint fd, jint backlog) {
    (void)env; (void)clazz;
    return (jint)s2_impl_listen((int)fd, (int)backlog);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_accept(
    JNIEnv* env, jclass clazz, jint fd, jintArray metaOut, jbyteArray padOut, jint setCommonFlags) {
    (void)clazz;
    Socket2AddrStorage st;
    memset(&st.storage, 0, sizeof(st.storage));
    uint32_t addrlen = (uint32_t)sizeof(st.storage);
    int nfd = s2_impl_accept((int)fd, &st, &addrlen, (int)setCommonFlags);
    if (nfd >= 0) {
        s2_jni_read_addr(env, &st, addrlen, metaOut, padOut);
    }
    return (jint)nfd;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_getsockname(
    JNIEnv* env, jclass clazz, jint fd, jintArray metaOut, jbyteArray padOut) {
    (void)clazz;
    Socket2AddrStorage st;
    memset(&st.storage, 0, sizeof(st.storage));
    uint32_t addrlen = (uint32_t)sizeof(st.storage);
    int rc = s2_impl_getsockname((int)fd, &st, &addrlen);
    if (rc == 0) {
        s2_jni_read_addr(env, &st, addrlen, metaOut, padOut);
    }
    return (jint)rc;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_getpeername(
    JNIEnv* env, jclass clazz, jint fd, jintArray metaOut, jbyteArray padOut) {
    (void)clazz;
    Socket2AddrStorage st;
    memset(&st.storage, 0, sizeof(st.storage));
    uint32_t addrlen = (uint32_t)sizeof(st.storage);
    int rc = s2_impl_getpeername((int)fd, &st, &addrlen);
    if (rc == 0) {
        s2_jni_read_addr(env, &st, addrlen, metaOut, padOut);
    }
    return (jint)rc;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_tryClone(
    JNIEnv* env, jclass clazz, jint fd) {
    (void)env; (void)clazz;
    return (jint)s2_impl_try_clone((int)fd);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_setNonblocking(
    JNIEnv* env, jclass clazz, jint fd, jint nonblocking) {
    (void)env; (void)clazz;
    return (jint)s2_impl_set_nonblocking((int)fd, (int)nonblocking);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_getNonblocking(
    JNIEnv* env, jclass clazz, jint fd) {
    (void)env; (void)clazz;
    return (jint)s2_impl_get_nonblocking((int)fd);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_setCloexec(
    JNIEnv* env, jclass clazz, jint fd, jint cloexec) {
    (void)env; (void)clazz;
    return (jint)s2_impl_set_cloexec((int)fd, (int)cloexec);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_getCloexec(
    JNIEnv* env, jclass clazz, jint fd) {
    (void)env; (void)clazz;
    return (jint)s2_impl_get_cloexec((int)fd);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_setNosigpipe(
    JNIEnv* env, jclass clazz, jint fd, jint nosigpipe) {
    (void)env; (void)clazz;
    return (jint)s2_impl_set_nosigpipe((int)fd, (int)nosigpipe);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_getNosigpipe(
    JNIEnv* env, jclass clazz, jint fd) {
    (void)env; (void)clazz;
    return (jint)s2_impl_get_nosigpipe((int)fd);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_getDomain(
    JNIEnv* env, jclass clazz, jint fd) {
    (void)env; (void)clazz;
    return (jint)s2_impl_get_domain((int)fd);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_getProtocol(
    JNIEnv* env, jclass clazz, jint fd) {
    (void)env; (void)clazz;
    return (jint)s2_impl_get_protocol((int)fd);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_getsockoptInt(
    JNIEnv* env, jclass clazz, jint fd, jint level, jint optname, jintArray outVal) {
    (void)clazz;
    if (optname < 0) return -2;
    int val = 0;
    uint32_t optlen = (uint32_t)sizeof(val);
    int rc = s2_impl_getsockopt((int)fd, (int)level, (int)optname, &val, &optlen);
    if (rc == 0 && outVal != NULL && (*env)->GetArrayLength(env, outVal) >= 1) {
        jint jv = (jint)val;
        (*env)->SetIntArrayRegion(env, outVal, 0, 1, &jv);
    }
    return (jint)rc;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_setsockoptInt(
    JNIEnv* env, jclass clazz, jint fd, jint level, jint optname, jint val) {
    (void)env; (void)clazz;
    if (optname < 0) return -2;
    int cval = (int)val;
    return (jint)s2_impl_setsockopt((int)fd, (int)level, (int)optname, &cval, (uint32_t)sizeof(cval));
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_getLinger(
    JNIEnv* env, jclass clazz, jint fd, jintArray outPair) {
    (void)clazz;
    int onoff = 0, secs = 0;
    int rc = s2_impl_get_linger((int)fd, &onoff, &secs);
    if (rc == 0 && outPair != NULL && (*env)->GetArrayLength(env, outPair) >= 2) {
        jint pair[2] = { (jint)onoff, (jint)secs };
        (*env)->SetIntArrayRegion(env, outPair, 0, 2, pair);
    }
    return (jint)rc;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_setLinger(
    JNIEnv* env, jclass clazz, jint fd, jint hasLinger, jint secs) {
    (void)env; (void)clazz;
    return (jint)s2_impl_set_linger((int)fd, (int)hasLinger, (int)secs);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_getTimeout(
    JNIEnv* env, jclass clazz, jint fd, jint isWrite, jlongArray outMicros) {
    (void)clazz;
    int64_t us = 0;
    int rc = s2_impl_get_timeout((int)fd, (int)isWrite, &us);
    if (rc == 0 && outMicros != NULL && (*env)->GetArrayLength(env, outMicros) >= 1) {
        jlong jus = (jlong)us;
        (*env)->SetLongArrayRegion(env, outMicros, 0, 1, &jus);
    }
    return (jint)rc;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_setTimeout(
    JNIEnv* env, jclass clazz, jint fd, jint isWrite, jlong micros) {
    (void)env; (void)clazz;
    return (jint)s2_impl_set_timeout((int)fd, (int)isWrite, (int64_t)micros);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_setTcpKeepaliveParams(
    JNIEnv* env, jclass clazz, jint fd, jlong timeMs, jlong intervalMs, jint retries) {
    (void)env; (void)clazz;
    return (jint)s2_impl_set_tcp_keepalive_params((int)fd, (int64_t)timeMs, (int64_t)intervalMs, (int32_t)retries);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_getTcpKeepaliveInfo(
    JNIEnv* env, jclass clazz, jint fd, jint which) {
    (void)env; (void)clazz;
    if (which == 0) return (jint)s2_impl_get_tcp_keepalive_time_secs((int)fd);
    if (which == 1) return (jint)s2_impl_get_tcp_keepalive_interval_secs((int)fd);
    return (jint)s2_impl_get_tcp_keepalive_retries((int)fd);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_multicastV4(
    JNIEnv* env, jclass clazz, jint fd, jint join, jstring multiaddr, jstring ifaceAddr, jint ifaceIndex, jint useIndex) {
    (void)clazz;
    if (multiaddr == NULL) return -1;
    const char* m_c = (*env)->GetStringUTFChars(env, multiaddr, NULL);
    const char* i_c = ifaceAddr != NULL ? (*env)->GetStringUTFChars(env, ifaceAddr, NULL) : NULL;
    int rc = s2_impl_multicast_v4((int)fd, (int)join, m_c, i_c, (uint32_t)ifaceIndex, (int)useIndex);
    if (i_c != NULL) (*env)->ReleaseStringUTFChars(env, ifaceAddr, i_c);
    if (m_c != NULL) (*env)->ReleaseStringUTFChars(env, multiaddr, m_c);
    return (jint)rc;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_multicastV6(
    JNIEnv* env, jclass clazz, jint fd, jint join, jstring multiaddr, jint ifaceIndex) {
    (void)clazz;
    if (multiaddr == NULL) return -1;
    const char* m_c = (*env)->GetStringUTFChars(env, multiaddr, NULL);
    int rc = s2_impl_multicast_v6((int)fd, (int)join, m_c, (uint32_t)ifaceIndex);
    if (m_c != NULL) (*env)->ReleaseStringUTFChars(env, multiaddr, m_c);
    return (jint)rc;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_shutdown(
    JNIEnv* env, jclass clazz, jint fd, jint how) {
    (void)env; (void)clazz;
    int sys_how = how == 0 ? s2_impl_opt_shut_rd() : (how == 1 ? s2_impl_opt_shut_wr() : s2_impl_opt_shut_rdwr());
    return (jint)s2_impl_shutdown((int)fd, sys_how);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_close(
    JNIEnv* env, jclass clazz, jint fd) {
    (void)env; (void)clazz;
    return (jint)s2_impl_close((int)fd);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_recv(
    JNIEnv* env, jclass clazz, jint fd, jbyteArray buf, jint flags) {
    (void)clazz;
    jsize len = buf != NULL ? (*env)->GetArrayLength(env, buf) : 0;
    if (len <= 0) {
        return (jint)s2_impl_recv((int)fd, NULL, 0u, (int)flags);
    }
    void* tmp = malloc((size_t)len);
    if (tmp == NULL) return -1;
    int64_t n = s2_impl_recv((int)fd, tmp, (uint64_t)len, (int)flags);
    if (n > 0) {
        (*env)->SetByteArrayRegion(env, buf, 0, (jsize)n, (const jbyte*)tmp);
    }
    free(tmp);
    return (jint)n;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_recvfrom(
    JNIEnv* env, jclass clazz, jint fd, jbyteArray buf, jint flags, jintArray metaOut, jbyteArray padOut) {
    (void)clazz;
    jsize len = buf != NULL ? (*env)->GetArrayLength(env, buf) : 0;
    Socket2AddrStorage st;
    memset(&st.storage, 0, sizeof(st.storage));
    uint32_t addrlen = (uint32_t)sizeof(st.storage);
    void* tmp = len > 0 ? malloc((size_t)len) : NULL;
    if (len > 0 && tmp == NULL) return -1;
    int64_t n = s2_impl_recvfrom((int)fd, tmp, (uint64_t)(len > 0 ? len : 0), (int)flags, &st, &addrlen);
    if (n >= 0) {
        if (n > 0 && tmp != NULL) {
            (*env)->SetByteArrayRegion(env, buf, 0, (jsize)n, (const jbyte*)tmp);
        }
        s2_jni_read_addr(env, &st, addrlen, metaOut, padOut);
    }
    free(tmp);
    return (jint)n;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_send(
    JNIEnv* env, jclass clazz, jint fd, jbyteArray buf, jint flags) {
    (void)clazz;
    jsize len = buf != NULL ? (*env)->GetArrayLength(env, buf) : 0;
    if (len <= 0) {
        return (jint)s2_impl_send((int)fd, NULL, 0u, (int)flags);
    }
    jbyte* bytes = (*env)->GetByteArrayElements(env, buf, NULL);
    if (bytes == NULL) return -1;
    int64_t n = s2_impl_send((int)fd, (const void*)bytes, (uint64_t)len, (int)flags);
    (*env)->ReleaseByteArrayElements(env, buf, bytes, JNI_ABORT);
    return (jint)n;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_sendto(
    JNIEnv* env, jclass clazz, jint fd, jbyteArray buf, jint flags, jint family, jbyteArray pad, jint addrlen) {
    (void)clazz;
    Socket2AddrStorage st;
    s2_jni_fill_addr(env, &st, family, pad, addrlen);
    jsize len = buf != NULL ? (*env)->GetArrayLength(env, buf) : 0;
    if (len <= 0) {
        return (jint)s2_impl_sendto((int)fd, NULL, 0u, (int)flags, &st, (uint32_t)addrlen);
    }
    jbyte* bytes = (*env)->GetByteArrayElements(env, buf, NULL);
    if (bytes == NULL) return -1;
    int64_t n = s2_impl_sendto((int)fd, (const void*)bytes, (uint64_t)len, (int)flags, &st, (uint32_t)addrlen);
    (*env)->ReleaseByteArrayElements(env, buf, bytes, JNI_ABORT);
    return (jint)n;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_sendmsg(
    JNIEnv* env,
    jclass clazz,
    jint fd,
    jbyteArray buf,
    jint hasAddr,
    jint family,
    jbyteArray pad,
    jint addrlen,
    jbyteArray ctrl,
    jint flags
) {
    (void)clazz;
    Socket2AddrStorage st;
    if (hasAddr) {
        s2_jni_fill_addr(env, &st, family, pad, addrlen);
    }
    jsize blen = buf != NULL ? (*env)->GetArrayLength(env, buf) : 0;
    jsize clen = ctrl != NULL ? (*env)->GetArrayLength(env, ctrl) : 0;
    jbyte* bptr = blen > 0 ? (*env)->GetByteArrayElements(env, buf, NULL) : NULL;
    jbyte* cptr = clen > 0 ? (*env)->GetByteArrayElements(env, ctrl, NULL) : NULL;
    int64_t n = s2_impl_sendmsg(
        (int)fd,
        (const void*)bptr,
        (uint64_t)(blen > 0 ? blen : 0),
        hasAddr ? &st : NULL,
        hasAddr ? (uint32_t)addrlen : 0u,
        (const void*)cptr,
        (uint32_t)(clen > 0 ? clen : 0),
        (int)flags
    );
    if (cptr != NULL) (*env)->ReleaseByteArrayElements(env, ctrl, cptr, JNI_ABORT);
    if (bptr != NULL) (*env)->ReleaseByteArrayElements(env, buf, bptr, JNI_ABORT);
    return (jint)n;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_recvmsg(
    JNIEnv* env,
    jclass clazz,
    jint fd,
    jbyteArray buf,
    jint wantAddr,
    jintArray metaOut,
    jbyteArray padOut,
    jbyteArray ctrlOut,
    jint flags
) {
    (void)clazz;
    jsize blen = buf != NULL ? (*env)->GetArrayLength(env, buf) : 0;
    jsize clen = ctrlOut != NULL ? (*env)->GetArrayLength(env, ctrlOut) : 0;
    Socket2AddrStorage st;
    memset(&st.storage, 0, sizeof(st.storage));
    uint32_t addrlen = wantAddr ? (uint32_t)sizeof(st.storage) : 0u;
    uint32_t ctrllen = clen > 0 ? (uint32_t)clen : 0u;
    void* btmp = blen > 0 ? malloc((size_t)blen) : NULL;
    void* ctmp = clen > 0 ? malloc((size_t)clen) : NULL;
    if ((blen > 0 && btmp == NULL) || (clen > 0 && ctmp == NULL)) {
        free(btmp);
        free(ctmp);
        return -1;
    }
    int msg_flags = 0;
    int64_t n = s2_impl_recvmsg(
        (int)fd,
        btmp,
        (uint64_t)(blen > 0 ? blen : 0),
        wantAddr ? &st : NULL,
        wantAddr ? &addrlen : NULL,
        ctmp,
        clen > 0 ? &ctrllen : NULL,
        (int)flags,
        &msg_flags
    );
    if (n >= 0) {
        jsize copy_b = (jsize)(n < (int64_t)blen ? n : (int64_t)blen);
        if (copy_b > 0 && btmp != NULL) {
            (*env)->SetByteArrayRegion(env, buf, 0, copy_b, (const jbyte*)btmp);
        }
        if (ctrllen > 0 && ctmp != NULL && ctrlOut != NULL) {
            jsize copy_c = (jsize)(ctrllen <= (uint32_t)clen ? ctrllen : (uint32_t)clen);
            (*env)->SetByteArrayRegion(env, ctrlOut, 0, copy_c, (const jbyte*)ctmp);
        }
        if (wantAddr) {
            s2_jni_read_addr(env, &st, addrlen, metaOut, padOut);
        }
        if (metaOut != NULL && (*env)->GetArrayLength(env, metaOut) >= 4) {
            jint extra[2] = { (jint)msg_flags, (jint)ctrllen };
            (*env)->SetIntArrayRegion(env, metaOut, 2, 2, extra);
        }
    }
    free(ctmp);
    free(btmp);
    return (jint)n;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_getErrno(
    JNIEnv* env, jclass clazz) {
    (void)env; (void)clazz;
    return (jint)s2_impl_get_errno();
}

JNIEXPORT jstring JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_strerror(
    JNIEnv* env, jclass clazz, jint errnum) {
    (void)clazz;
    const char* msg = s2_impl_get_error_string((int)errnum);
    return (*env)->NewStringUTF(env, msg != NULL ? msg : "OS socket error");
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_unlink(
    JNIEnv* env, jclass clazz, jstring path) {
    (void)clazz;
    if (path == NULL) return 0;
    const char* cpath = (*env)->GetStringUTFChars(env, path, NULL);
    if (cpath == NULL) return -1;
    int rc = s2_impl_unlink(cpath);
    (*env)->ReleaseStringUTFChars(env, path, cpath);
    return (jint)rc;
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_socket2_internal_Socket2Jni_optConst(
    JNIEnv* env, jclass clazz, jint id) {
    (void)env; (void)clazz;
    switch ((int)id) {
        case 0: return s2_impl_opt_sol_socket();
        case 1: return s2_impl_opt_so_reuseaddr();
        case 2: return s2_impl_opt_so_reuseport();
        case 3: return s2_impl_opt_so_broadcast();
        case 4: return s2_impl_opt_so_keepalive();
        case 5: return s2_impl_opt_so_sndbuf();
        case 6: return s2_impl_opt_so_rcvbuf();
        case 7: return s2_impl_opt_so_error();
        case 8: return s2_impl_opt_so_type();
        case 9: return s2_impl_opt_so_acceptconn();
        case 10: return s2_impl_opt_so_oobinline();
        case 11: return s2_impl_opt_ipproto_ip();
        case 12: return s2_impl_opt_ipproto_ipv6();
        case 13: return s2_impl_opt_ipproto_tcp();
        case 14: return s2_impl_opt_tcp_nodelay();
        case 15: return s2_impl_opt_ip_ttl();
        case 16: return s2_impl_opt_ip_tos();
        case 17: return s2_impl_opt_ip_hdrincl();
        case 18: return s2_impl_opt_ip_multicast_loop();
        case 19: return s2_impl_opt_ip_multicast_ttl();
        case 20: return s2_impl_opt_ipv6_v6only();
        case 21: return s2_impl_opt_ipv6_multicast_loop();
        case 22: return s2_impl_opt_ipv6_multicast_hops();
        case 23: return s2_impl_opt_ipv6_unicast_hops();
        case 24: return s2_impl_opt_ipv6_hdrincl();
        default: return -1;
    }
}

#ifdef __cplusplus
}
#endif
