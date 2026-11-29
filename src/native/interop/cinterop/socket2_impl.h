#ifndef SOCKET2_IMPL_H
#define SOCKET2_IMPL_H

#include "socket2_wrapper.h"
#include <errno.h>
#include <stdlib.h>
#include <string.h>

#ifdef _WIN32
#include <io.h>
#include <mstcpip.h>
#ifndef F_OK
#define F_OK 0
#endif
#ifndef WSA_FLAG_NO_HANDLE_INHERIT
#define WSA_FLAG_NO_HANDLE_INHERIT 0x80
#endif
#ifndef WSA_FLAG_REGISTERED_IO
#define WSA_FLAG_REGISTERED_IO 0x100
#endif
#else
#include <arpa/inet.h>
#include <fcntl.h>
#include <netinet/in.h>
#include <netinet/tcp.h>
#include <poll.h>
#include <sys/time.h>
#include <sys/un.h>
#include <unistd.h>
#endif

#define S2_KOTLIN_SOCK_NONBLOCK 2048
#define S2_KOTLIN_SOCK_CLOEXEC 524288
#define S2_KOTLIN_NO_INHERIT ((int)(1u << 31))
#define S2_KOTLIN_REGISTERED_IO ((int)(1u << 30))
#define S2_KOTLIN_AF_INET6 30

static inline int s2_to_os_domain(int domain) {
    if (domain == S2_KOTLIN_AF_INET6) return AF_INET6;
    return domain;
}

static inline int s2_from_os_domain(int os_domain) {
    if (os_domain == AF_INET6) return S2_KOTLIN_AF_INET6;
    return os_domain;
}

static inline int s2_impl_wsa_init(void) {
#ifdef _WIN32
    static int initialized = 0;
    if (!initialized) {
        WSADATA wsa_data;
        if (WSAStartup(MAKEWORD(2, 2), &wsa_data) != 0) {
            return -1;
        }
        initialized = 1;
    }
#endif
    return 0;
}

static inline Socket2AddrStorage* s2_impl_addr_storage_new(void) {
    Socket2AddrStorage* addr = (Socket2AddrStorage*)malloc(sizeof(Socket2AddrStorage));
    if (addr != NULL) {
        memset(&addr->storage, 0, sizeof(addr->storage));
    }
    return addr;
}

static inline void s2_impl_addr_storage_free(Socket2AddrStorage* storage) {
    free(storage);
}

static inline uint16_t s2_impl_addr_storage_get_family(const Socket2AddrStorage* storage) {
    if (storage == NULL) return 0;
    return (uint16_t)s2_from_os_domain((int)storage->storage.ss_family);
}

static inline void s2_impl_addr_storage_set_family(Socket2AddrStorage* storage, uint16_t family, uint32_t addrlen) {
    if (storage == NULL) return;
    int os_family = s2_to_os_domain((int)family);
#ifdef __APPLE__
    storage->storage.ss_len = (uint8_t)(addrlen <= sizeof(storage->storage) ? addrlen : sizeof(storage->storage));
    storage->storage.ss_family = (sa_family_t)os_family;
#elif defined(_WIN32)
    (void)addrlen;
    storage->storage.ss_family = (ADDRESS_FAMILY)os_family;
#else
    (void)addrlen;
    storage->storage.ss_family = (sa_family_t)os_family;
#endif
}

static inline void s2_impl_addr_storage_set_padding(Socket2AddrStorage* storage, const uint8_t* padding, uint32_t len) {
    if (storage == NULL || padding == NULL) return;
    if (len > sizeof(storage->storage) - 2) {
        len = (uint32_t)(sizeof(storage->storage) - 2);
    }
    memcpy(((char*)&storage->storage) + 2, padding, len);
}

static inline void s2_impl_addr_storage_get_padding(const Socket2AddrStorage* storage, uint8_t* padding, uint32_t len) {
    if (storage == NULL || padding == NULL) return;
    if (len > sizeof(storage->storage) - 2) {
        len = (uint32_t)(sizeof(storage->storage) - 2);
    }
    memcpy(padding, ((const char*)&storage->storage) + 2, len);
}

static inline int s2_impl_set_cloexec(int sockfd, int cloexec) {
#ifdef _WIN32
    if (!SetHandleInformation((HANDLE)(intptr_t)sockfd, HANDLE_FLAG_INHERIT, cloexec ? 0 : HANDLE_FLAG_INHERIT)) {
        return -1;
    }
    return 0;
#else
    int flags = fcntl(sockfd, F_GETFD);
    if (flags < 0) return -1;
    int next = cloexec ? (flags | FD_CLOEXEC) : (flags & ~FD_CLOEXEC);
    if (next != flags && fcntl(sockfd, F_SETFD, next) < 0) return -1;
    return 0;
#endif
}

static inline int s2_impl_get_cloexec(int sockfd) {
#ifdef _WIN32
    DWORD flags = 0;
    if (!GetHandleInformation((HANDLE)(intptr_t)sockfd, &flags)) {
        return -1;
    }
    return (flags & HANDLE_FLAG_INHERIT) == 0 ? 1 : 0;
#else
    int flags = fcntl(sockfd, F_GETFD);
    if (flags < 0) return -1;
    return (flags & FD_CLOEXEC) ? 1 : 0;
#endif
}

static inline int s2_impl_set_nosigpipe(int sockfd, int nosigpipe) {
#ifdef SO_NOSIGPIPE
    int val = nosigpipe ? 1 : 0;
    return setsockopt(sockfd, SOL_SOCKET, SO_NOSIGPIPE, &val, (socklen_t)sizeof(val));
#else
    (void)sockfd;
    (void)nosigpipe;
    return 0;
#endif
}

static inline int s2_impl_get_nosigpipe(int sockfd) {
#ifdef SO_NOSIGPIPE
    int val = 0;
    socklen_t len = (socklen_t)sizeof(val);
    if (getsockopt(sockfd, SOL_SOCKET, SO_NOSIGPIPE, &val, &len) < 0) return -1;
    return val != 0 ? 1 : 0;
#else
    (void)sockfd;
    return 0;
#endif
}

static inline int s2_impl_get_domain(int sockfd) {
#ifdef _WIN32
    WSAPROTOCOL_INFOW info;
    int len = (int)sizeof(info);
    if (getsockopt((SOCKET)sockfd, SOL_SOCKET, SO_PROTOCOL_INFOW, (char*)&info, &len) != 0) return -1;
    return s2_from_os_domain((int)info.iAddressFamily);
#elif defined(SO_DOMAIN)
    int val = 0;
    socklen_t len = (socklen_t)sizeof(val);
    if (getsockopt(sockfd, SOL_SOCKET, SO_DOMAIN, &val, &len) < 0) return -1;
    return s2_from_os_domain(val);
#else
    struct sockaddr_storage ss;
    memset(&ss, 0, sizeof(ss));
    socklen_t len = (socklen_t)sizeof(ss);
    if (getsockname(sockfd, (struct sockaddr*)&ss, &len) < 0) return -1;
    if (ss.ss_family == 0) {
        errno = ENOPROTOOPT;
        return -1;
    }
    return s2_from_os_domain((int)ss.ss_family);
#endif
}

static inline int s2_impl_get_protocol(int sockfd) {
#ifdef _WIN32
    WSAPROTOCOL_INFOW info;
    int len = (int)sizeof(info);
    if (getsockopt((SOCKET)sockfd, SOL_SOCKET, SO_PROTOCOL_INFOW, (char*)&info, &len) != 0) return -1;
    return (int)info.iProtocol;
#elif defined(SO_PROTOCOL)
    int val = 0;
    socklen_t len = (socklen_t)sizeof(val);
    if (getsockopt(sockfd, SOL_SOCKET, SO_PROTOCOL, &val, &len) < 0) return -1;
    return val;
#elif defined(SO_PROTOTYPE)
    int val = 0;
    socklen_t len = (socklen_t)sizeof(val);
    if (getsockopt(sockfd, SOL_SOCKET, SO_PROTOTYPE, &val, &len) < 0) return -1;
    return val;
#else
    (void)sockfd;
    errno = ENOPROTOOPT;
    return -1;
#endif
}

static inline int s2_impl_set_nonblocking(int sockfd, int nonblocking) {
#ifdef _WIN32
    u_long mode = nonblocking ? 1 : 0;
    return ioctlsocket((SOCKET)sockfd, FIONBIO, &mode);
#else
    int flags = fcntl(sockfd, F_GETFL, 0);
    if (flags == -1) return -1;
    if (nonblocking) {
        flags |= O_NONBLOCK;
    } else {
        flags &= ~O_NONBLOCK;
    }
    return fcntl(sockfd, F_SETFL, flags);
#endif
}

static inline int s2_impl_get_nonblocking(int sockfd) {
#ifdef _WIN32
    (void)sockfd;
    return -1;
#else
    int flags = fcntl(sockfd, F_GETFL, 0);
    if (flags == -1) return -1;
    return (flags & O_NONBLOCK) ? 1 : 0;
#endif
}

static inline int s2_impl_socket(int domain, int type, int protocol, int set_common_flags) {
    if (s2_impl_wsa_init() != 0) return -1;
    int os_domain = s2_to_os_domain(domain);
    int want_nonblock = (type & S2_KOTLIN_SOCK_NONBLOCK) != 0;
    int want_cloexec = set_common_flags || ((type & S2_KOTLIN_SOCK_CLOEXEC) != 0) || ((type & S2_KOTLIN_NO_INHERIT) != 0);
    int want_rio = (type & S2_KOTLIN_REGISTERED_IO) != 0;
    int base_type = type & ~(S2_KOTLIN_SOCK_NONBLOCK | S2_KOTLIN_SOCK_CLOEXEC | S2_KOTLIN_NO_INHERIT | S2_KOTLIN_REGISTERED_IO);
#ifdef _WIN32
    DWORD flags = WSA_FLAG_OVERLAPPED;
    if (want_cloexec) flags |= WSA_FLAG_NO_HANDLE_INHERIT;
    if (want_rio) flags |= WSA_FLAG_REGISTERED_IO;
    SOCKET s = WSASocketW(os_domain, base_type, protocol, NULL, 0, flags);
    if (s == INVALID_SOCKET) return -1;
    int fd = (int)s;
    if (want_nonblock && s2_impl_set_nonblocking(fd, 1) != 0) {
        closesocket(s);
        return -1;
    }
    return fd;
#else
    (void)want_rio;
    int sys_type = base_type;
#if defined(SOCK_CLOEXEC) && !defined(__APPLE__)
    if (want_cloexec) sys_type |= SOCK_CLOEXEC;
#endif
#if defined(SOCK_NONBLOCK) && !defined(__APPLE__)
    if (want_nonblock) sys_type |= SOCK_NONBLOCK;
#endif
    int fd = socket(os_domain, sys_type, protocol);
    if (fd < 0) return -1;
#if !defined(SOCK_CLOEXEC) || defined(__APPLE__)
    if (want_cloexec && s2_impl_set_cloexec(fd, 1) < 0) {
        close(fd);
        return -1;
    }
#endif
#if !defined(SOCK_NONBLOCK) || defined(__APPLE__)
    if (want_nonblock && s2_impl_set_nonblocking(fd, 1) < 0) {
        close(fd);
        return -1;
    }
#endif
    if (set_common_flags) {
        (void)s2_impl_set_nosigpipe(fd, 1);
    }
    return fd;
#endif
}

static inline int s2_impl_socketpair(int domain, int type, int protocol, int sv[2], int set_common_flags) {
#ifdef _WIN32
    (void)domain;
    (void)type;
    (void)protocol;
    (void)sv;
    (void)set_common_flags;
    errno = ENOSYS;
    return -1;
#else
    int want_nonblock = (type & S2_KOTLIN_SOCK_NONBLOCK) != 0;
    int want_cloexec = set_common_flags || ((type & S2_KOTLIN_SOCK_CLOEXEC) != 0);
    int base_type = type & ~(S2_KOTLIN_SOCK_NONBLOCK | S2_KOTLIN_SOCK_CLOEXEC | S2_KOTLIN_NO_INHERIT | S2_KOTLIN_REGISTERED_IO);
    int sys_type = base_type;
#if defined(SOCK_CLOEXEC) && !defined(__APPLE__)
    if (want_cloexec) sys_type |= SOCK_CLOEXEC;
#endif
#if defined(SOCK_NONBLOCK) && !defined(__APPLE__)
    if (want_nonblock) sys_type |= SOCK_NONBLOCK;
#endif
    int os_domain = s2_to_os_domain(domain);
    if (socketpair(os_domain, sys_type, protocol, sv) < 0) return -1;
    for (int i = 0; i < 2; i++) {
#if !defined(SOCK_CLOEXEC) || defined(__APPLE__)
        if (want_cloexec && s2_impl_set_cloexec(sv[i], 1) < 0) {
            close(sv[0]);
            close(sv[1]);
            return -1;
        }
#endif
#if !defined(SOCK_NONBLOCK) || defined(__APPLE__)
        if (want_nonblock && s2_impl_set_nonblocking(sv[i], 1) < 0) {
            close(sv[0]);
            close(sv[1]);
            return -1;
        }
#endif
        if (set_common_flags) {
            (void)s2_impl_set_nosigpipe(sv[i], 1);
        }
    }
    return 0;
#endif
}

static inline int s2_impl_bind(int sockfd, Socket2AddrStorage* addr, uint32_t addrlen) {
#ifdef _WIN32
    if (addr->storage.ss_family == AF_UNIX) {
        const char* sun_path = ((const char*)&addr->storage) + 2;
        if (sun_path[0] != '\0') {
            (void)_unlink(sun_path);
        }
    }
    return bind((SOCKET)sockfd, (struct sockaddr*)&addr->storage, (int)addrlen);
#else
    if (addr->storage.ss_family == AF_UNIX) {
        const struct sockaddr_un* sun = (const struct sockaddr_un*)&addr->storage;
        if (sun->sun_path[0] != '\0') {
            (void)unlink(sun->sun_path);
        }
    }
    return bind(sockfd, (struct sockaddr*)&addr->storage, (socklen_t)addrlen);
#endif
}

static inline int s2_impl_connect(int sockfd, Socket2AddrStorage* addr, uint32_t addrlen) {
#ifdef _WIN32
    return connect((SOCKET)sockfd, (struct sockaddr*)&addr->storage, (int)addrlen);
#else
    return connect(sockfd, (struct sockaddr*)&addr->storage, (socklen_t)addrlen);
#endif
}

static inline int s2_impl_poll_connect(int sockfd, int timeout_ms) {
#ifdef _WIN32
    WSAPOLLFD pfd;
    pfd.fd = (SOCKET)sockfd;
    pfd.events = POLLRDNORM | POLLWRNORM;
    pfd.revents = 0;
    int res = WSAPoll(&pfd, 1, timeout_ms);
    if (res == 0) return 0;
    if (res < 0) return -1;
    if (pfd.revents & (POLLHUP | POLLERR)) return -2;
    return 1;
#else
    struct pollfd pfd;
    pfd.fd = sockfd;
    pfd.events = POLLIN | POLLOUT;
    pfd.revents = 0;
    int res;
    do {
        res = poll(&pfd, 1, timeout_ms);
    } while (res < 0 && errno == EINTR);
    if (res == 0) return 0;
    if (res < 0) return -1;
    if (pfd.revents & (POLLHUP | POLLERR)) return -2;
    int so_err = 0;
    socklen_t slen = (socklen_t)sizeof(so_err);
    if (getsockopt(sockfd, SOL_SOCKET, SO_ERROR, &so_err, &slen) == 0 && so_err != 0) {
        errno = so_err;
        return -2;
    }
    return 1;
#endif
}

static inline int s2_impl_listen(int sockfd, int backlog) {
#ifdef _WIN32
    return listen((SOCKET)sockfd, backlog);
#else
    return listen(sockfd, backlog);
#endif
}

static inline int s2_impl_accept(int sockfd, Socket2AddrStorage* addr, uint32_t* addrlen, int set_common_flags) {
#ifdef _WIN32
    int len = addrlen ? (int)(*addrlen) : 0;
    SOCKET s = accept((SOCKET)sockfd, addr ? (struct sockaddr*)&addr->storage : NULL, addrlen ? &len : NULL);
    if (s == INVALID_SOCKET) return -1;
    if (addrlen) *addrlen = (uint32_t)len;
    int fd = (int)s;
    if (set_common_flags) {
        (void)s2_impl_set_cloexec(fd, 1);
    }
    return fd;
#else
    socklen_t len = addrlen ? (socklen_t)(*addrlen) : 0;
    int fd = accept(sockfd, addr ? (struct sockaddr*)&addr->storage : NULL, addrlen ? &len : NULL);
    if (fd < 0) return -1;
    if (addrlen) *addrlen = (uint32_t)len;
    if (set_common_flags) {
        if (s2_impl_set_cloexec(fd, 1) < 0) {
            close(fd);
            return -1;
        }
        (void)s2_impl_set_nosigpipe(fd, 1);
    }
    return fd;
#endif
}

static inline int s2_impl_getsockname(int sockfd, Socket2AddrStorage* addr, uint32_t* addrlen) {
#ifdef _WIN32
    int len = (int)(*addrlen);
    int res = getsockname((SOCKET)sockfd, (struct sockaddr*)&addr->storage, &len);
    *addrlen = (uint32_t)len;
    return res;
#else
    socklen_t len = (socklen_t)(*addrlen);
    int res = getsockname(sockfd, (struct sockaddr*)&addr->storage, &len);
    *addrlen = (uint32_t)len;
    return res;
#endif
}

static inline int s2_impl_getpeername(int sockfd, Socket2AddrStorage* addr, uint32_t* addrlen) {
#ifdef _WIN32
    int len = (int)(*addrlen);
    int res = getpeername((SOCKET)sockfd, (struct sockaddr*)&addr->storage, &len);
    *addrlen = (uint32_t)len;
    return res;
#else
    socklen_t len = (socklen_t)(*addrlen);
    int res = getpeername(sockfd, (struct sockaddr*)&addr->storage, &len);
    *addrlen = (uint32_t)len;
    return res;
#endif
}

static inline int s2_impl_try_clone(int sockfd) {
#ifdef _WIN32
    WSAPROTOCOL_INFOW info;
    if (WSADuplicateSocketW((SOCKET)sockfd, GetCurrentProcessId(), &info) != 0) {
        return -1;
    }
    SOCKET dup_sock = WSASocketW(
        FROM_PROTOCOL_INFO,
        FROM_PROTOCOL_INFO,
        FROM_PROTOCOL_INFO,
        &info,
        0,
        WSA_FLAG_OVERLAPPED | WSA_FLAG_NO_HANDLE_INHERIT
    );
    return dup_sock == INVALID_SOCKET ? -1 : (int)dup_sock;
#else
#ifdef F_DUPFD_CLOEXEC
    int fd = fcntl(sockfd, F_DUPFD_CLOEXEC, 0);
    if (fd >= 0) {
        (void)s2_impl_set_nosigpipe(fd, 1);
    }
    return fd;
#else
    int fd = dup(sockfd);
    if (fd >= 0) {
        (void)s2_impl_set_cloexec(fd, 1);
        (void)s2_impl_set_nosigpipe(fd, 1);
    }
    return fd;
#endif
#endif
}

static inline int s2_impl_getsockopt(int sockfd, int level, int optname, void* optval, uint32_t* optlen) {
#ifdef _WIN32
    int len = (int)(*optlen);
    int res = getsockopt((SOCKET)sockfd, level, optname, (char*)optval, &len);
    *optlen = (uint32_t)len;
    return res;
#else
    socklen_t len = (socklen_t)(*optlen);
    int res = getsockopt(sockfd, level, optname, optval, &len);
    *optlen = (uint32_t)len;
    return res;
#endif
}

static inline int s2_impl_setsockopt(int sockfd, int level, int optname, const void* optval, uint32_t optlen) {
#ifdef _WIN32
    return setsockopt((SOCKET)sockfd, level, optname, (const char*)optval, (int)optlen);
#else
    return setsockopt(sockfd, level, optname, optval, (socklen_t)optlen);
#endif
}

static inline int s2_impl_get_linger(int sockfd, int* onoff_out, int* linger_secs_out) {
    struct linger lg;
    memset(&lg, 0, sizeof(lg));
#ifdef _WIN32
    int len = (int)sizeof(lg);
    if (getsockopt((SOCKET)sockfd, SOL_SOCKET, SO_LINGER, (char*)&lg, &len) != 0) return -1;
#else
    socklen_t len = (socklen_t)sizeof(lg);
    if (getsockopt(sockfd, SOL_SOCKET, SO_LINGER, &lg, &len) < 0) return -1;
#endif
    *onoff_out = (int)lg.l_onoff;
    *linger_secs_out = (int)lg.l_linger;
    return 0;
}

static inline int s2_impl_set_linger(int sockfd, int has_linger, int linger_secs) {
    struct linger lg;
    memset(&lg, 0, sizeof(lg));
#ifdef _WIN32
    lg.l_onoff = (u_short)(has_linger ? 1 : 0);
    lg.l_linger = (u_short)(has_linger ? linger_secs : 0);
    return setsockopt((SOCKET)sockfd, SOL_SOCKET, SO_LINGER, (const char*)&lg, (int)sizeof(lg));
#else
    lg.l_onoff = has_linger ? 1 : 0;
    lg.l_linger = has_linger ? linger_secs : 0;
    return setsockopt(sockfd, SOL_SOCKET, SO_LINGER, &lg, (socklen_t)sizeof(lg));
#endif
}

static inline int s2_impl_get_timeout(int sockfd, int is_write, int64_t* micros_out) {
    int opt = is_write ? SO_SNDTIMEO : SO_RCVTIMEO;
#ifdef _WIN32
    DWORD ms = 0;
    int len = (int)sizeof(ms);
    if (getsockopt((SOCKET)sockfd, SOL_SOCKET, opt, (char*)&ms, &len) != 0) return -1;
    *micros_out = ((int64_t)ms) * 1000LL;
    return 0;
#else
    struct timeval tv;
    memset(&tv, 0, sizeof(tv));
    socklen_t len = (socklen_t)sizeof(tv);
    if (getsockopt(sockfd, SOL_SOCKET, opt, &tv, &len) < 0) return -1;
    *micros_out = ((int64_t)tv.tv_sec) * 1000000LL + (int64_t)tv.tv_usec;
    return 0;
#endif
}

static inline int s2_impl_set_timeout(int sockfd, int is_write, int64_t micros) {
    int opt = is_write ? SO_SNDTIMEO : SO_RCVTIMEO;
#ifdef _WIN32
    DWORD ms = micros <= 0 ? 0 : (DWORD)((micros + 999LL) / 1000LL);
    if (micros > 0 && ms == 0) ms = 1;
    return setsockopt((SOCKET)sockfd, SOL_SOCKET, opt, (const char*)&ms, (int)sizeof(ms));
#else
    struct timeval tv;
    memset(&tv, 0, sizeof(tv));
    if (micros > 0) {
        tv.tv_sec = (time_t)(micros / 1000000LL);
        tv.tv_usec = (suseconds_t)(micros % 1000000LL);
        if (tv.tv_sec == 0 && tv.tv_usec == 0) tv.tv_usec = 1;
    }
    return setsockopt(sockfd, SOL_SOCKET, opt, &tv, (socklen_t)sizeof(tv));
#endif
}

static inline int s2_impl_multicast_v4(int sockfd, int join, const char* multiaddr, const char* iface_addr, uint32_t iface_index, int use_index) {
    if (multiaddr == NULL) return -1;
#if defined(IP_ADD_MEMBERSHIP) && defined(IP_DROP_MEMBERSHIP)
    int opt = join ? IP_ADD_MEMBERSHIP : IP_DROP_MEMBERSHIP;
#if !defined(_WIN32) && defined(IP_MREQN)
    (void)use_index;
    (void)iface_index;
#endif
#ifdef _WIN32
    struct ip_mreq mreq;
    memset(&mreq, 0, sizeof(mreq));
    if (inet_pton(AF_INET, multiaddr, &mreq.imr_multiaddr) != 1) return -1;
    if (use_index) {
        mreq.imr_interface.s_addr = htonl(iface_index);
    } else if (iface_addr != NULL && inet_pton(AF_INET, iface_addr, &mreq.imr_interface) != 1) {
        return -1;
    }
    return setsockopt((SOCKET)sockfd, IPPROTO_IP, opt, (const char*)&mreq, (int)sizeof(mreq));
#else
    (void)use_index;
    (void)iface_index;
    struct ip_mreq mreq;
    memset(&mreq, 0, sizeof(mreq));
    if (inet_pton(AF_INET, multiaddr, &mreq.imr_multiaddr) != 1) return -1;
    if (iface_addr != NULL && iface_addr[0] != '\0') {
        if (inet_pton(AF_INET, iface_addr, &mreq.imr_interface) != 1) return -1;
    } else {
        mreq.imr_interface.s_addr = htonl(INADDR_ANY);
    }
    return setsockopt(sockfd, IPPROTO_IP, opt, &mreq, (socklen_t)sizeof(mreq));
#endif
#else
    (void)sockfd;
    (void)join;
    (void)iface_addr;
    (void)iface_index;
    (void)use_index;
    return -1;
#endif
}

static inline int s2_impl_multicast_v6(int sockfd, int join, const char* multiaddr, uint32_t iface_index) {
    if (multiaddr == NULL) return -1;
#ifdef IPV6_ADD_MEMBERSHIP
    int opt = join ? IPV6_ADD_MEMBERSHIP : IPV6_DROP_MEMBERSHIP;
#elif defined(IPV6_JOIN_GROUP)
    int opt = join ? IPV6_JOIN_GROUP : IPV6_LEAVE_GROUP;
#else
    (void)sockfd;
    (void)join;
    (void)iface_index;
    return -1;
#endif
#if defined(IPV6_ADD_MEMBERSHIP) || defined(IPV6_JOIN_GROUP)
    struct ipv6_mreq mreq6;
    memset(&mreq6, 0, sizeof(mreq6));
    if (inet_pton(AF_INET6, multiaddr, &mreq6.ipv6mr_multiaddr) != 1) return -1;
    mreq6.ipv6mr_interface = iface_index;
#ifdef _WIN32
    return setsockopt((SOCKET)sockfd, IPPROTO_IPV6, opt, (const char*)&mreq6, (int)sizeof(mreq6));
#else
    return setsockopt(sockfd, IPPROTO_IPV6, opt, &mreq6, (socklen_t)sizeof(mreq6));
#endif
#endif
}

static inline int s2_impl_set_tcp_keepalive_params(int sockfd, int64_t time_ms, int64_t interval_ms, int32_t retries) {
    int on = 1;
#ifdef _WIN32
    if (setsockopt((SOCKET)sockfd, SOL_SOCKET, SO_KEEPALIVE, (const char*)&on, (int)sizeof(on)) != 0) {
        return -1;
    }
    struct tcp_keepalive ka;
    ka.onoff = 1;
    ka.keepalivetime = time_ms > 0 ? (ULONG)time_ms : 7200000UL;
    ka.keepaliveinterval = interval_ms > 0 ? (ULONG)interval_ms : 1000UL;
    DWORD bytes_ret = 0;
    if (WSAIoctl((SOCKET)sockfd, SIO_KEEPALIVE_VALS, &ka, (DWORD)sizeof(ka), NULL, 0, &bytes_ret, NULL, NULL) != 0) {
        return -1;
    }
#ifdef TCP_KEEPCNT
    if (retries > 0) {
        DWORD cnt = (DWORD)retries;
        if (setsockopt((SOCKET)sockfd, IPPROTO_TCP, TCP_KEEPCNT, (const char*)&cnt, (int)sizeof(cnt)) != 0) {
            return -1;
        }
    }
#else
    (void)retries;
#endif
    return 0;
#else
    if (setsockopt(sockfd, SOL_SOCKET, SO_KEEPALIVE, &on, (socklen_t)sizeof(on)) < 0) {
        return -1;
    }
    if (time_ms >= 0) {
        int secs = (int)(time_ms / 1000LL);
        if (secs <= 0) secs = 1;
#ifdef TCP_KEEPALIVE
        if (setsockopt(sockfd, IPPROTO_TCP, TCP_KEEPALIVE, &secs, (socklen_t)sizeof(secs)) < 0) return -1;
#elif defined(TCP_KEEPIDLE)
        if (setsockopt(sockfd, IPPROTO_TCP, TCP_KEEPIDLE, &secs, (socklen_t)sizeof(secs)) < 0) return -1;
#endif
    }
    if (interval_ms >= 0) {
        int secs = (int)(interval_ms / 1000LL);
        if (secs <= 0) secs = 1;
#ifdef TCP_KEEPINTVL
        if (setsockopt(sockfd, IPPROTO_TCP, TCP_KEEPINTVL, &secs, (socklen_t)sizeof(secs)) < 0) return -1;
#endif
    }
    if (retries >= 0) {
        int cnt = (int)retries;
        if (cnt <= 0) cnt = 1;
#ifdef TCP_KEEPCNT
        if (setsockopt(sockfd, IPPROTO_TCP, TCP_KEEPCNT, &cnt, (socklen_t)sizeof(cnt)) < 0) return -1;
#endif
    }
    return 0;
#endif
}

static inline int s2_impl_get_tcp_keepalive_time_secs(int sockfd) {
#if !defined(_WIN32) && defined(TCP_KEEPALIVE)
    int v = 0;
    socklen_t l = (socklen_t)sizeof(v);
    if (getsockopt(sockfd, IPPROTO_TCP, TCP_KEEPALIVE, &v, &l) < 0) return -1;
    return v;
#elif !defined(_WIN32) && defined(TCP_KEEPIDLE)
    int v = 0;
    socklen_t l = (socklen_t)sizeof(v);
    if (getsockopt(sockfd, IPPROTO_TCP, TCP_KEEPIDLE, &v, &l) < 0) return -1;
    return v;
#else
    (void)sockfd;
    return -1;
#endif
}

static inline int s2_impl_get_tcp_keepalive_interval_secs(int sockfd) {
#if !defined(_WIN32) && defined(TCP_KEEPINTVL)
    int v = 0;
    socklen_t l = (socklen_t)sizeof(v);
    if (getsockopt(sockfd, IPPROTO_TCP, TCP_KEEPINTVL, &v, &l) < 0) return -1;
    return v;
#else
    (void)sockfd;
    return -1;
#endif
}

static inline int s2_impl_get_tcp_keepalive_retries(int sockfd) {
#if !defined(_WIN32) && defined(TCP_KEEPCNT)
    int v = 0;
    socklen_t l = (socklen_t)sizeof(v);
    if (getsockopt(sockfd, IPPROTO_TCP, TCP_KEEPCNT, &v, &l) < 0) return -1;
    return v;
#else
    (void)sockfd;
    return -1;
#endif
}

static inline int s2_impl_shutdown(int sockfd, int how) {
#ifdef _WIN32
    return shutdown((SOCKET)sockfd, how);
#else
    return shutdown(sockfd, how);
#endif
}

static inline int s2_impl_close(int fd) {
#ifdef _WIN32
    return closesocket((SOCKET)fd);
#else
    return close(fd);
#endif
}

static inline int64_t s2_impl_recv(int sockfd, void* buf, uint64_t len, int flags) {
    char dummy = 0;
    void* ptr = buf != NULL ? buf : &dummy;
#ifdef _WIN32
    return (int64_t)recv((SOCKET)sockfd, (char*)ptr, (int)len, flags);
#else
    return (int64_t)recv(sockfd, ptr, (size_t)len, flags);
#endif
}

static inline int64_t s2_impl_recvfrom(int sockfd, void* buf, uint64_t len, int flags, Socket2AddrStorage* addr, uint32_t* addrlen) {
    char dummy = 0;
    void* ptr = buf != NULL ? buf : &dummy;
#ifdef _WIN32
    int slen = addrlen ? (int)(*addrlen) : 0;
    int res = recvfrom(
        (SOCKET)sockfd,
        (char*)ptr,
        (int)len,
        flags,
        addr ? (struct sockaddr*)&addr->storage : NULL,
        addrlen ? &slen : NULL
    );
    if (addrlen) *addrlen = (uint32_t)slen;
    return (int64_t)res;
#else
    socklen_t slen = addrlen ? (socklen_t)(*addrlen) : 0;
    ssize_t res = recvfrom(
        sockfd,
        ptr,
        (size_t)len,
        flags,
        addr ? (struct sockaddr*)&addr->storage : NULL,
        addrlen ? &slen : NULL
    );
    if (addrlen) *addrlen = (uint32_t)slen;
    return (int64_t)res;
#endif
}

static inline int64_t s2_impl_send(int sockfd, const void* buf, uint64_t len, int flags) {
    char dummy = 0;
    const void* ptr = buf != NULL ? buf : &dummy;
#ifdef _WIN32
    return (int64_t)send((SOCKET)sockfd, (const char*)ptr, (int)len, flags);
#else
    int send_flags = flags;
#ifdef MSG_NOSIGNAL
    send_flags |= MSG_NOSIGNAL;
#endif
    return (int64_t)send(sockfd, ptr, (size_t)len, send_flags);
#endif
}

static inline int64_t s2_impl_sendto(int sockfd, const void* buf, uint64_t len, int flags, const Socket2AddrStorage* addr, uint32_t addrlen) {
    char dummy = 0;
    const void* ptr = buf != NULL ? buf : &dummy;
#ifdef _WIN32
    return (int64_t)sendto(
        (SOCKET)sockfd,
        (const char*)ptr,
        (int)len,
        flags,
        addr ? (const struct sockaddr*)&addr->storage : NULL,
        (int)addrlen
    );
#else
    int send_flags = flags;
#ifdef MSG_NOSIGNAL
    send_flags |= MSG_NOSIGNAL;
#endif
    return (int64_t)sendto(
        sockfd,
        ptr,
        (size_t)len,
        send_flags,
        addr ? (const struct sockaddr*)&addr->storage : NULL,
        (socklen_t)addrlen
    );
#endif
}

static inline int s2_impl_normalize_recv_flags(int raw_flags) {
    int out = 0;
#ifdef MSG_OOB
    if (raw_flags & MSG_OOB) out |= 0x1;
#endif
#ifdef MSG_DONTROUTE
    if (raw_flags & MSG_DONTROUTE) out |= 0x4;
#endif
#ifdef MSG_EOR
    if (raw_flags & MSG_EOR) out |= 0x8;
#endif
#ifdef MSG_TRUNC
    if (raw_flags & MSG_TRUNC) out |= 0x10;
#endif
#ifdef MSG_CONFIRM
    if (raw_flags & MSG_CONFIRM) out |= 0x800;
#endif
    return out;
}

static inline int64_t s2_impl_sendmsg(
    int sockfd,
    const void* buf,
    uint64_t len,
    const Socket2AddrStorage* addr,
    uint32_t addrlen,
    const void* ctrl,
    uint32_t ctrllen,
    int flags
) {
    char dummy = 0;
    void* ptr = (void*)(buf != NULL ? buf : &dummy);
#ifdef _WIN32
    (void)ctrl;
    (void)ctrllen;
    WSABUF wbuf;
    wbuf.buf = (CHAR*)ptr;
    wbuf.len = (ULONG)len;
    DWORD sent = 0;
    int rc = WSASendTo(
        (SOCKET)sockfd,
        &wbuf,
        1,
        &sent,
        (DWORD)flags,
        (addr != NULL && addrlen > 0) ? (const struct sockaddr*)&addr->storage : NULL,
        (addr != NULL && addrlen > 0) ? (int)addrlen : 0,
        NULL,
        NULL
    );
    if (rc == SOCKET_ERROR) return -1;
    return (int64_t)sent;
#else
    struct iovec iov;
    iov.iov_base = ptr;
    iov.iov_len = (size_t)len;
    struct msghdr msg;
    memset(&msg, 0, sizeof(msg));
    if (addr != NULL && addrlen > 0) {
        msg.msg_name = (void*)&addr->storage;
        msg.msg_namelen = (socklen_t)addrlen;
    }
    msg.msg_iov = &iov;
    msg.msg_iovlen = 1;
    if (ctrl != NULL && ctrllen > 0) {
        msg.msg_control = (void*)ctrl;
        msg.msg_controllen = (socklen_t)ctrllen;
    }
    int send_flags = flags;
#ifdef MSG_NOSIGNAL
    send_flags |= MSG_NOSIGNAL;
#endif
    return (int64_t)sendmsg(sockfd, &msg, send_flags);
#endif
}

static inline int64_t s2_impl_recvmsg(
    int sockfd,
    void* buf,
    uint64_t len,
    Socket2AddrStorage* addr_out,
    uint32_t* addrlen_inout,
    void* ctrl_out,
    uint32_t* ctrllen_inout,
    int flags,
    int* msg_flags_out
) {
    char dummy = 0;
    void* ptr = buf != NULL ? buf : &dummy;
    if (msg_flags_out != NULL) *msg_flags_out = 0;
#ifdef _WIN32
    (void)ctrl_out;
    if (ctrllen_inout != NULL) *ctrllen_inout = 0;
    WSABUF wbuf;
    wbuf.buf = (CHAR*)ptr;
    wbuf.len = (ULONG)len;
    DWORD recvd = 0;
    DWORD wflags = (DWORD)flags;
    INT fromlen = (addr_out != NULL && addrlen_inout != NULL) ? (INT)(*addrlen_inout) : 0;
    int rc = WSARecvFrom(
        (SOCKET)sockfd,
        &wbuf,
        1,
        &recvd,
        &wflags,
        (addr_out != NULL && addrlen_inout != NULL && *addrlen_inout > 0) ? (struct sockaddr*)&addr_out->storage : NULL,
        (addr_out != NULL && addrlen_inout != NULL && *addrlen_inout > 0) ? &fromlen : NULL,
        NULL,
        NULL
    );
    if (addrlen_inout != NULL) *addrlen_inout = (uint32_t)fromlen;
    if (rc == SOCKET_ERROR) {
        if (WSAGetLastError() == WSAEMSGSIZE) {
            if (msg_flags_out != NULL) *msg_flags_out = 0x10;
            return (int64_t)len;
        }
        return -1;
    }
    if (msg_flags_out != NULL) *msg_flags_out = s2_impl_normalize_recv_flags((int)wflags);
    return (int64_t)recvd;
#else
    struct iovec iov;
    iov.iov_base = ptr;
    iov.iov_len = (size_t)len;
    struct msghdr msg;
    memset(&msg, 0, sizeof(msg));
    if (addr_out != NULL && addrlen_inout != NULL && *addrlen_inout > 0) {
        msg.msg_name = (void*)&addr_out->storage;
        msg.msg_namelen = (socklen_t)(*addrlen_inout);
    }
    msg.msg_iov = &iov;
    msg.msg_iovlen = 1;
    if (ctrl_out != NULL && ctrllen_inout != NULL && *ctrllen_inout > 0) {
        msg.msg_control = ctrl_out;
        msg.msg_controllen = (socklen_t)(*ctrllen_inout);
    }
    ssize_t n = recvmsg(sockfd, &msg, flags);
    if (n < 0) return -1;
    if (addrlen_inout != NULL) *addrlen_inout = (uint32_t)msg.msg_namelen;
    if (ctrllen_inout != NULL) *ctrllen_inout = (uint32_t)msg.msg_controllen;
    if (msg_flags_out != NULL) *msg_flags_out = s2_impl_normalize_recv_flags(msg.msg_flags);
    return (int64_t)n;
#endif
}

static inline int s2_impl_get_errno(void) {
#ifdef _WIN32
    return WSAGetLastError();
#else
    return errno;
#endif
}

static inline const char* s2_impl_get_error_string(int errnum) {
    return strerror(errnum);
}

static inline int s2_impl_socket_exists(const char* socket_path) {
    if (socket_path == NULL) return 0;
#ifdef _WIN32
    return _access(socket_path, 0) == 0 ? 1 : 0;
#else
    return access(socket_path, F_OK) == 0 ? 1 : 0;
#endif
}

static inline const char* s2_impl_get_temp_dir(void) {
#ifdef _WIN32
    static char win_tmp[260];
    DWORD n = GetTempPathA((DWORD)sizeof(win_tmp), win_tmp);
    if (n > 0 && n < sizeof(win_tmp)) {
        return win_tmp;
    }
    return ".";
#elif defined(__ANDROID__)
    const char* env = getenv("TMPDIR");
    if (env != NULL && env[0] != '\0' && strlen(env) < 75) {
        return env;
    }
    return "/data/local/tmp";
#else
    const char* env = getenv("TMPDIR");
    if (env != NULL && env[0] != '\0' && strlen(env) < 75) {
        return env;
    }
    return "/tmp";
#endif
}

static inline int s2_impl_unlink(const char* socket_path) {
    if (socket_path == NULL || socket_path[0] == '\0') return 0;
#ifdef _WIN32
    return _unlink(socket_path);
#else
    return unlink(socket_path);
#endif
}

static inline int s2_impl_opt_sol_socket(void) { return SOL_SOCKET; }
static inline int s2_impl_opt_so_reuseaddr(void) { return SO_REUSEADDR; }
static inline int s2_impl_opt_so_reuseport(void) {
#ifdef SO_REUSEPORT
    return SO_REUSEPORT;
#else
    return -1;
#endif
}
static inline int s2_impl_opt_so_broadcast(void) { return SO_BROADCAST; }
static inline int s2_impl_opt_so_keepalive(void) { return SO_KEEPALIVE; }
static inline int s2_impl_opt_so_sndbuf(void) { return SO_SNDBUF; }
static inline int s2_impl_opt_so_rcvbuf(void) { return SO_RCVBUF; }
static inline int s2_impl_opt_so_error(void) { return SO_ERROR; }
static inline int s2_impl_opt_so_type(void) { return SO_TYPE; }
static inline int s2_impl_opt_so_acceptconn(void) {
#if defined(SO_ACCEPTCONN) && !defined(__APPLE__)
    return SO_ACCEPTCONN;
#else
    return -1;
#endif
}
static inline int s2_impl_opt_so_oobinline(void) { return SO_OOBINLINE; }
static inline int s2_impl_opt_ipproto_ip(void) { return IPPROTO_IP; }
static inline int s2_impl_opt_ipproto_ipv6(void) { return IPPROTO_IPV6; }
static inline int s2_impl_opt_ipproto_tcp(void) { return IPPROTO_TCP; }
static inline int s2_impl_opt_tcp_nodelay(void) { return TCP_NODELAY; }
static inline int s2_impl_opt_ip_ttl(void) { return IP_TTL; }
static inline int s2_impl_opt_ip_tos(void) {
#ifdef IP_TOS
    return IP_TOS;
#else
    return -1;
#endif
}
static inline int s2_impl_opt_ip_hdrincl(void) {
#ifdef IP_HDRINCL
    return IP_HDRINCL;
#else
    return -1;
#endif
}
static inline int s2_impl_opt_ip_multicast_loop(void) {
#ifdef IP_MULTICAST_LOOP
    return IP_MULTICAST_LOOP;
#else
    return -1;
#endif
}
static inline int s2_impl_opt_ip_multicast_ttl(void) {
#ifdef IP_MULTICAST_TTL
    return IP_MULTICAST_TTL;
#else
    return -1;
#endif
}
static inline int s2_impl_opt_ipv6_v6only(void) {
#ifdef IPV6_V6ONLY
    return IPV6_V6ONLY;
#else
    return -1;
#endif
}
static inline int s2_impl_opt_ipv6_multicast_loop(void) {
#ifdef IPV6_MULTICAST_LOOP
    return IPV6_MULTICAST_LOOP;
#else
    return -1;
#endif
}
static inline int s2_impl_opt_ipv6_multicast_hops(void) {
#ifdef IPV6_MULTICAST_HOPS
    return IPV6_MULTICAST_HOPS;
#else
    return -1;
#endif
}
static inline int s2_impl_opt_ipv6_unicast_hops(void) {
#ifdef IPV6_UNICAST_HOPS
    return IPV6_UNICAST_HOPS;
#else
    return -1;
#endif
}
static inline int s2_impl_opt_ipv6_hdrincl(void) {
#ifdef IPV6_HDRINCL
    return IPV6_HDRINCL;
#else
    return -1;
#endif
}
static inline int s2_impl_opt_shut_rd(void) {
#ifdef _WIN32
    return SD_RECEIVE;
#else
    return SHUT_RD;
#endif
}
static inline int s2_impl_opt_shut_wr(void) {
#ifdef _WIN32
    return SD_SEND;
#else
    return SHUT_WR;
#endif
}
static inline int s2_impl_opt_shut_rdwr(void) {
#ifdef _WIN32
    return SD_BOTH;
#else
    return SHUT_RDWR;
#endif
}
static inline uint32_t s2_impl_opt_wsa_flag_overlapped(void) {
#ifdef _WIN32
    return (uint32_t)WSA_FLAG_OVERLAPPED;
#else
    return 0u;
#endif
}
static inline uint32_t s2_impl_opt_wsa_flag_no_handle_inherit(void) {
#ifdef _WIN32
    return (uint32_t)WSA_FLAG_NO_HANDLE_INHERIT;
#else
    return 0u;
#endif
}
static inline uint32_t s2_impl_opt_wsa_flag_registered_io(void) {
#ifdef _WIN32
    return (uint32_t)WSA_FLAG_REGISTERED_IO;
#else
    return 0u;
#endif
}
static inline uint32_t s2_impl_opt_sio_keepalive_vals(void) {
#ifdef _WIN32
    return (uint32_t)SIO_KEEPALIVE_VALS;
#else
    return 0u;
#endif
}

#endif
