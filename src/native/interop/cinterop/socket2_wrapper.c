#include "socket2_impl.h"

int s2WsaInit(void) { return s2_impl_wsa_init(); }

Socket2AddrStorage* s2AddrStorageNew(void) { return s2_impl_addr_storage_new(); }
void s2AddrStorageFree(Socket2AddrStorage* storage) { s2_impl_addr_storage_free(storage); }
uint16_t s2AddrStorageGetFamily(const Socket2AddrStorage* storage) { return s2_impl_addr_storage_get_family(storage); }
void s2AddrStorageSetFamily(Socket2AddrStorage* storage, uint16_t family, uint32_t addrlen) { s2_impl_addr_storage_set_family(storage, family, addrlen); }
void s2AddrStorageSetPadding(Socket2AddrStorage* storage, const uint8_t* padding, uint32_t len) { s2_impl_addr_storage_set_padding(storage, padding, len); }
void s2AddrStorageGetPadding(const Socket2AddrStorage* storage, uint8_t* padding, uint32_t len) { s2_impl_addr_storage_get_padding(storage, padding, len); }

int s2Socket(int domain, int type, int protocol, int set_common_flags) { return s2_impl_socket(domain, type, protocol, set_common_flags); }
int s2Socketpair(int domain, int type, int protocol, int sv[2], int set_common_flags) { return s2_impl_socketpair(domain, type, protocol, sv, set_common_flags); }
int s2Bind(int sockfd, Socket2AddrStorage* addr, uint32_t addrlen) { return s2_impl_bind(sockfd, addr, addrlen); }
int s2Connect(int sockfd, Socket2AddrStorage* addr, uint32_t addrlen) { return s2_impl_connect(sockfd, addr, addrlen); }
int s2PollConnect(int sockfd, int timeout_ms) { return s2_impl_poll_connect(sockfd, timeout_ms); }
int s2Listen(int sockfd, int backlog) { return s2_impl_listen(sockfd, backlog); }
int s2Accept(int sockfd, Socket2AddrStorage* addr, uint32_t* addrlen, int set_common_flags) { return s2_impl_accept(sockfd, addr, addrlen, set_common_flags); }
int s2Getsockname(int sockfd, Socket2AddrStorage* addr, uint32_t* addrlen) { return s2_impl_getsockname(sockfd, addr, addrlen); }
int s2Getpeername(int sockfd, Socket2AddrStorage* addr, uint32_t* addrlen) { return s2_impl_getpeername(sockfd, addr, addrlen); }
int s2TryClone(int sockfd) { return s2_impl_try_clone(sockfd); }

int s2SetNonblocking(int sockfd, int nonblocking) { return s2_impl_set_nonblocking(sockfd, nonblocking); }
int s2GetNonblocking(int sockfd) { return s2_impl_get_nonblocking(sockfd); }
int s2SetCloexec(int sockfd, int cloexec) { return s2_impl_set_cloexec(sockfd, cloexec); }
int s2GetCloexec(int sockfd) { return s2_impl_get_cloexec(sockfd); }
int s2SetNosigpipe(int sockfd, int nosigpipe) { return s2_impl_set_nosigpipe(sockfd, nosigpipe); }
int s2GetNosigpipe(int sockfd) { return s2_impl_get_nosigpipe(sockfd); }
int s2GetDomain(int sockfd) { return s2_impl_get_domain(sockfd); }
int s2GetProtocol(int sockfd) { return s2_impl_get_protocol(sockfd); }

int s2Getsockopt(int sockfd, int level, int optname, void* optval, uint32_t* optlen) { return s2_impl_getsockopt(sockfd, level, optname, optval, optlen); }
int s2Setsockopt(int sockfd, int level, int optname, const void* optval, uint32_t optlen) { return s2_impl_setsockopt(sockfd, level, optname, optval, optlen); }

int s2GetLinger(int sockfd, int* onoff_out, int* linger_secs_out) { return s2_impl_get_linger(sockfd, onoff_out, linger_secs_out); }
int s2SetLinger(int sockfd, int has_linger, int linger_secs) { return s2_impl_set_linger(sockfd, has_linger, linger_secs); }
int s2GetTimeout(int sockfd, int is_write, int64_t* micros_out) { return s2_impl_get_timeout(sockfd, is_write, micros_out); }
int s2SetTimeout(int sockfd, int is_write, int64_t micros) { return s2_impl_set_timeout(sockfd, is_write, micros); }

int s2JoinMulticastV4(int sockfd, const char* multiaddr, const char* iface_addr, uint32_t iface_index, int use_index) { return s2_impl_multicast_v4(sockfd, 1, multiaddr, iface_addr, iface_index, use_index); }
int s2LeaveMulticastV4(int sockfd, const char* multiaddr, const char* iface_addr, uint32_t iface_index, int use_index) { return s2_impl_multicast_v4(sockfd, 0, multiaddr, iface_addr, iface_index, use_index); }
int s2JoinMulticastV6(int sockfd, const char* multiaddr, uint32_t iface_index) { return s2_impl_multicast_v6(sockfd, 1, multiaddr, iface_index); }
int s2LeaveMulticastV6(int sockfd, const char* multiaddr, uint32_t iface_index) { return s2_impl_multicast_v6(sockfd, 0, multiaddr, iface_index); }

int s2SetTcpKeepaliveParams(int sockfd, int64_t time_ms, int64_t interval_ms, int32_t retries) { return s2_impl_set_tcp_keepalive_params(sockfd, time_ms, interval_ms, retries); }
int s2GetTcpKeepaliveTimeSecs(int sockfd) { return s2_impl_get_tcp_keepalive_time_secs(sockfd); }
int s2GetTcpKeepaliveIntervalSecs(int sockfd) { return s2_impl_get_tcp_keepalive_interval_secs(sockfd); }
int s2GetTcpKeepaliveRetries(int sockfd) { return s2_impl_get_tcp_keepalive_retries(sockfd); }

int s2Shutdown(int sockfd, int how) { return s2_impl_shutdown(sockfd, how); }
int s2Close(int fd) { return s2_impl_close(fd); }

int64_t s2Recv(int sockfd, void* buf, uint64_t len, int flags) { return s2_impl_recv(sockfd, buf, len, flags); }
int64_t s2Recvfrom(int sockfd, void* buf, uint64_t len, int flags, Socket2AddrStorage* addr, uint32_t* addrlen) { return s2_impl_recvfrom(sockfd, buf, len, flags, addr, addrlen); }
int64_t s2Send(int sockfd, const void* buf, uint64_t len, int flags) { return s2_impl_send(sockfd, buf, len, flags); }
int64_t s2Sendto(int sockfd, const void* buf, uint64_t len, int flags, const Socket2AddrStorage* addr, uint32_t addrlen) { return s2_impl_sendto(sockfd, buf, len, flags, addr, addrlen); }
int64_t s2Sendmsg(int sockfd, const void* buf, uint64_t len, const Socket2AddrStorage* addr, uint32_t addrlen, const void* ctrl, uint32_t ctrllen, int flags) {
    return s2_impl_sendmsg(sockfd, buf, len, addr, addrlen, ctrl, ctrllen, flags);
}
int64_t s2Recvmsg(int sockfd, void* buf, uint64_t len, Socket2AddrStorage* addr_out, uint32_t* addrlen_inout, void* ctrl_out, uint32_t* ctrllen_inout, int flags, int* msg_flags_out) {
    return s2_impl_recvmsg(sockfd, buf, len, addr_out, addrlen_inout, ctrl_out, ctrllen_inout, flags, msg_flags_out);
}

int s2GetErrno(void) { return s2_impl_get_errno(); }
const char* s2GetErrorString(int errnum) { return s2_impl_get_error_string(errnum); }
int s2SocketExists(const char* socket_path) { return s2_impl_socket_exists(socket_path); }
const char* s2GetTempDir(void) { return s2_impl_get_temp_dir(); }
int s2Unlink(const char* socket_path) { return s2_impl_unlink(socket_path); }

int s2OptSolSocket(void) { return s2_impl_opt_sol_socket(); }
int s2OptSoReuseaddr(void) { return s2_impl_opt_so_reuseaddr(); }
int s2OptSoReuseport(void) { return s2_impl_opt_so_reuseport(); }
int s2OptSoBroadcast(void) { return s2_impl_opt_so_broadcast(); }
int s2OptSoKeepalive(void) { return s2_impl_opt_so_keepalive(); }
int s2OptSoSndbuf(void) { return s2_impl_opt_so_sndbuf(); }
int s2OptSoRcvbuf(void) { return s2_impl_opt_so_rcvbuf(); }
int s2OptSoError(void) { return s2_impl_opt_so_error(); }
int s2OptSoType(void) { return s2_impl_opt_so_type(); }
int s2OptSoAcceptconn(void) { return s2_impl_opt_so_acceptconn(); }
int s2OptSoOobinline(void) { return s2_impl_opt_so_oobinline(); }
int s2OptIpprotoIp(void) { return s2_impl_opt_ipproto_ip(); }
int s2OptIpprotoIpv6(void) { return s2_impl_opt_ipproto_ipv6(); }
int s2OptIpprotoTcp(void) { return s2_impl_opt_ipproto_tcp(); }
int s2OptTcpNodelay(void) { return s2_impl_opt_tcp_nodelay(); }
int s2OptIpTtl(void) { return s2_impl_opt_ip_ttl(); }
int s2OptIpTos(void) { return s2_impl_opt_ip_tos(); }
int s2OptIpHdrincl(void) { return s2_impl_opt_ip_hdrincl(); }
int s2OptIpMulticastLoop(void) { return s2_impl_opt_ip_multicast_loop(); }
int s2OptIpMulticastTtl(void) { return s2_impl_opt_ip_multicast_ttl(); }
int s2OptIpv6V6only(void) { return s2_impl_opt_ipv6_v6only(); }
int s2OptIpv6MulticastLoop(void) { return s2_impl_opt_ipv6_multicast_loop(); }
int s2OptIpv6MulticastHops(void) { return s2_impl_opt_ipv6_multicast_hops(); }
int s2OptIpv6UnicastHops(void) { return s2_impl_opt_ipv6_unicast_hops(); }
int s2OptIpv6Hdrincl(void) { return s2_impl_opt_ipv6_hdrincl(); }
int s2OptShutRd(void) { return s2_impl_opt_shut_rd(); }
int s2OptShutWr(void) { return s2_impl_opt_shut_wr(); }
int s2OptShutRdwr(void) { return s2_impl_opt_shut_rdwr(); }
uint32_t s2OptWsaFlagOverlapped(void) { return s2_impl_opt_wsa_flag_overlapped(); }
uint32_t s2OptWsaFlagNoHandleInherit(void) { return s2_impl_opt_wsa_flag_no_handle_inherit(); }
uint32_t s2OptWsaFlagRegisteredIo(void) { return s2_impl_opt_wsa_flag_registered_io(); }
uint32_t s2OptSioKeepaliveVals(void) { return s2_impl_opt_sio_keepalive_vals(); }
