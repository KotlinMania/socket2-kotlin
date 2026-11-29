#ifndef SOCKET2_WRAPPER_H
#define SOCKET2_WRAPPER_H

#include <stdint.h>

#ifdef _WIN32
#include <winsock2.h>
#include <ws2tcpip.h>
#else
#include <sys/socket.h>
#include <sys/types.h>
#endif

#ifdef __cplusplus
extern "C" {
#endif

typedef int Socket2OwnedFd;
typedef int Socket2RawSocket;

typedef struct Socket2AddrStorage {
    struct sockaddr_storage storage;
} Socket2AddrStorage;

int s2WsaInit(void);

Socket2AddrStorage* s2AddrStorageNew(void);
void s2AddrStorageFree(Socket2AddrStorage* storage);
uint16_t s2AddrStorageGetFamily(const Socket2AddrStorage* storage);
void s2AddrStorageSetFamily(Socket2AddrStorage* storage, uint16_t family, uint32_t addrlen);
void s2AddrStorageSetPadding(Socket2AddrStorage* storage, const uint8_t* padding, uint32_t len);
void s2AddrStorageGetPadding(const Socket2AddrStorage* storage, uint8_t* padding, uint32_t len);

int s2Socket(int domain, int type, int protocol, int setCommonFlags);
int s2Socketpair(int domain, int type, int protocol, int sv[2], int setCommonFlags);
int s2Bind(int sockfd, Socket2AddrStorage* addr, uint32_t addrlen);
int s2Connect(int sockfd, Socket2AddrStorage* addr, uint32_t addrlen);
int s2PollConnect(int sockfd, int timeoutMs);
int s2Listen(int sockfd, int backlog);
int s2Accept(int sockfd, Socket2AddrStorage* addr, uint32_t* addrlen, int setCommonFlags);
int s2Getsockname(int sockfd, Socket2AddrStorage* addr, uint32_t* addrlen);
int s2Getpeername(int sockfd, Socket2AddrStorage* addr, uint32_t* addrlen);
int s2TryClone(int sockfd);

int s2SetNonblocking(int sockfd, int nonblocking);
int s2GetNonblocking(int sockfd);
int s2SetCloexec(int sockfd, int cloexec);
int s2GetCloexec(int sockfd);
int s2SetNosigpipe(int sockfd, int nosigpipe);
int s2GetNosigpipe(int sockfd);
int s2GetDomain(int sockfd);
int s2GetProtocol(int sockfd);

int s2Getsockopt(int sockfd, int level, int optname, void* optval, uint32_t* optlen);
int s2Setsockopt(int sockfd, int level, int optname, const void* optval, uint32_t optlen);

int s2GetLinger(int sockfd, int* onoffOut, int* lingerSecsOut);
int s2SetLinger(int sockfd, int hasLinger, int lingerSecs);
int s2GetTimeout(int sockfd, int isWrite, int64_t* microsOut);
int s2SetTimeout(int sockfd, int isWrite, int64_t micros);

int s2JoinMulticastV4(int sockfd, const char* multiaddr, const char* ifaceAddr, uint32_t ifaceIndex, int useIndex);
int s2LeaveMulticastV4(int sockfd, const char* multiaddr, const char* ifaceAddr, uint32_t ifaceIndex, int useIndex);
int s2JoinMulticastV6(int sockfd, const char* multiaddr, uint32_t ifaceIndex);
int s2LeaveMulticastV6(int sockfd, const char* multiaddr, uint32_t ifaceIndex);

int s2SetTcpKeepaliveParams(int sockfd, int64_t timeMs, int64_t intervalMs, int32_t retries);
int s2GetTcpKeepaliveTimeSecs(int sockfd);
int s2GetTcpKeepaliveIntervalSecs(int sockfd);
int s2GetTcpKeepaliveRetries(int sockfd);

int s2Shutdown(int sockfd, int how);
int s2Close(int fd);

int64_t s2Recv(int sockfd, void* buf, uint64_t len, int flags);
int64_t s2Recvfrom(int sockfd, void* buf, uint64_t len, int flags, Socket2AddrStorage* addr, uint32_t* addrlen);
int64_t s2Send(int sockfd, const void* buf, uint64_t len, int flags);
int64_t s2Sendto(int sockfd, const void* buf, uint64_t len, int flags, const Socket2AddrStorage* addr, uint32_t addrlen);
int64_t s2Sendmsg(
    int sockfd,
    const void* buf,
    uint64_t len,
    const Socket2AddrStorage* addr,
    uint32_t addrlen,
    const void* ctrl,
    uint32_t ctrllen,
    int flags
);
int64_t s2Recvmsg(
    int sockfd,
    void* buf,
    uint64_t len,
    Socket2AddrStorage* addrOut,
    uint32_t* addrlenInout,
    void* ctrlOut,
    uint32_t* ctrllenInout,
    int flags,
    int* msgFlagsOut
);

int s2GetErrno(void);
const char* s2GetErrorString(int errnum);
int s2SocketExists(const char* socketPath);
const char* s2GetTempDir(void);
int s2Unlink(const char* socketPath);

int s2OptSolSocket(void);
int s2OptSoReuseaddr(void);
int s2OptSoReuseport(void);
int s2OptSoBroadcast(void);
int s2OptSoKeepalive(void);
int s2OptSoSndbuf(void);
int s2OptSoRcvbuf(void);
int s2OptSoError(void);
int s2OptSoType(void);
int s2OptSoAcceptconn(void);
int s2OptSoOobinline(void);
int s2OptIpprotoIp(void);
int s2OptIpprotoIpv6(void);
int s2OptIpprotoTcp(void);
int s2OptTcpNodelay(void);
int s2OptIpTtl(void);
int s2OptIpTos(void);
int s2OptIpHdrincl(void);
int s2OptIpMulticastLoop(void);
int s2OptIpMulticastTtl(void);
int s2OptIpv6V6only(void);
int s2OptIpv6MulticastLoop(void);
int s2OptIpv6MulticastHops(void);
int s2OptIpv6UnicastHops(void);
int s2OptIpv6Hdrincl(void);
int s2OptShutRd(void);
int s2OptShutWr(void);
int s2OptShutRdwr(void);
uint32_t s2OptWsaFlagOverlapped(void);
uint32_t s2OptWsaFlagNoHandleInherit(void);
uint32_t s2OptWsaFlagRegisteredIo(void);
uint32_t s2OptSioKeepaliveVals(void);

#ifdef __cplusplus
}
#endif

#endif
