#include <napi.h>
#include "socket2_impl.h"

namespace socket2_native {

static void fill_addr_from_js(Napi::Env env, const Napi::Object& obj, Socket2AddrStorage* st, uint32_t* addrlen_out) {
    (void)env;
    memset(&st->storage, 0, sizeof(st->storage));
    int family = obj.Get("family").As<Napi::Number>().Int32Value();
    uint32_t addrlen = (uint32_t)obj.Get("len").As<Napi::Number>().Uint32Value();
    s2_impl_addr_storage_set_family(st, (uint16_t)family, addrlen);
    if (obj.Has("pad") && obj.Get("pad").IsTypedArray()) {
        Napi::Uint8Array pad = obj.Get("pad").As<Napi::Uint8Array>();
        s2_impl_addr_storage_set_padding(st, pad.Data(), (uint32_t)pad.ByteLength());
    }
    *addrlen_out = addrlen;
}

static Napi::Object encode_addr_to_js(Napi::Env env, const Socket2AddrStorage* st, uint32_t addrlen) {
    Napi::Object obj = Napi::Object::New(env);
    obj.Set("family", Napi::Number::New(env, (int)s2_impl_addr_storage_get_family(st)));
    obj.Set("len", Napi::Number::New(env, (double)addrlen));
    uint8_t pad[118];
    memset(pad, 0, sizeof(pad));
    s2_impl_addr_storage_get_padding(st, pad, sizeof(pad));
    obj.Set("pad", Napi::Buffer<uint8_t>::Copy(env, pad, sizeof(pad)));
    return obj;
}

static Napi::Value throw_errno(Napi::Env env) {
    int err = s2_impl_get_errno();
    const char* msg = s2_impl_get_error_string(err);
    Napi::Error::New(env, msg != nullptr ? msg : "OS socket error").ThrowAsJavaScriptException();
    return env.Null();
}

static Napi::Value fn_socket(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int domain = info[0].As<Napi::Number>().Int32Value();
    int type = info[1].As<Napi::Number>().Int32Value();
    int proto = info[2].As<Napi::Number>().Int32Value();
    int common_flags = info.Length() > 3 ? info[3].As<Napi::Number>().Int32Value() : 1;
    int fd = s2_impl_socket(domain, type, proto, common_flags);
    if (fd < 0) return throw_errno(env);
    return Napi::Number::New(env, fd);
}

static Napi::Value fn_socketpair(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int domain = info[0].As<Napi::Number>().Int32Value();
    int type = info[1].As<Napi::Number>().Int32Value();
    int proto = info[2].As<Napi::Number>().Int32Value();
    int common_flags = info.Length() > 3 ? info[3].As<Napi::Number>().Int32Value() : 1;
    int sv[2] = { -1, -1 };
    if (s2_impl_socketpair(domain, type, proto, sv, common_flags) < 0) return throw_errno(env);
    Napi::Array arr = Napi::Array::New(env, 2);
    arr.Set((uint32_t)0, Napi::Number::New(env, sv[0]));
    arr.Set((uint32_t)1, Napi::Number::New(env, sv[1]));
    return arr;
}

static Napi::Value fn_bind(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    Socket2AddrStorage st;
    uint32_t addrlen = 0;
    fill_addr_from_js(env, info[1].As<Napi::Object>(), &st, &addrlen);
    if (s2_impl_bind(fd, &st, addrlen) < 0) return throw_errno(env);
    return env.Undefined();
}

static Napi::Value fn_connect(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    Socket2AddrStorage st;
    uint32_t addrlen = 0;
    fill_addr_from_js(env, info[1].As<Napi::Object>(), &st, &addrlen);
    if (s2_impl_connect(fd, &st, addrlen) < 0) return throw_errno(env);
    return env.Undefined();
}

static Napi::Value fn_poll_connect(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int timeout_ms = info[1].As<Napi::Number>().Int32Value();
    int rc = s2_impl_poll_connect(fd, timeout_ms);
    if (rc == 0) {
        Napi::Error::New(env, "Connection timed out").ThrowAsJavaScriptException();
        return env.Null();
    }
    if (rc < 0) return throw_errno(env);
    return env.Undefined();
}

static Napi::Value fn_listen(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int backlog = info[1].As<Napi::Number>().Int32Value();
    if (s2_impl_listen(fd, backlog) < 0) return throw_errno(env);
    return env.Undefined();
}

static Napi::Value fn_accept(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int common_flags = info.Length() > 1 ? info[1].As<Napi::Number>().Int32Value() : 1;
    Socket2AddrStorage st;
    memset(&st.storage, 0, sizeof(st.storage));
    uint32_t addrlen = (uint32_t)sizeof(st.storage);
    int nfd = s2_impl_accept(fd, &st, &addrlen, common_flags);
    if (nfd < 0) return throw_errno(env);
    Napi::Object out = Napi::Object::New(env);
    out.Set("fd", Napi::Number::New(env, nfd));
    out.Set("address", encode_addr_to_js(env, &st, addrlen));
    return out;
}

static Napi::Value fn_getsockname(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    Socket2AddrStorage st;
    memset(&st.storage, 0, sizeof(st.storage));
    uint32_t addrlen = (uint32_t)sizeof(st.storage);
    if (s2_impl_getsockname(fd, &st, &addrlen) < 0) return throw_errno(env);
    return encode_addr_to_js(env, &st, addrlen);
}

static Napi::Value fn_getpeername(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    Socket2AddrStorage st;
    memset(&st.storage, 0, sizeof(st.storage));
    uint32_t addrlen = (uint32_t)sizeof(st.storage);
    if (s2_impl_getpeername(fd, &st, &addrlen) < 0) return throw_errno(env);
    return encode_addr_to_js(env, &st, addrlen);
}

static Napi::Value fn_try_clone(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int nfd = s2_impl_try_clone(fd);
    if (nfd < 0) return throw_errno(env);
    return Napi::Number::New(env, nfd);
}

static Napi::Value fn_set_nonblocking(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int nb = info[1].As<Napi::Number>().Int32Value();
    if (s2_impl_set_nonblocking(fd, nb) < 0) return throw_errno(env);
    return env.Undefined();
}

static Napi::Value fn_get_nonblocking(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int nb = s2_impl_get_nonblocking(fd);
    if (nb < 0) return throw_errno(env);
    return Napi::Boolean::New(env, nb != 0);
}

static Napi::Value fn_set_cloexec(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int ce = info[1].As<Napi::Number>().Int32Value();
    if (s2_impl_set_cloexec(fd, ce) < 0) return throw_errno(env);
    return env.Undefined();
}

static Napi::Value fn_get_cloexec(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int ce = s2_impl_get_cloexec(fd);
    if (ce < 0) return throw_errno(env);
    return Napi::Boolean::New(env, ce != 0);
}

static Napi::Value fn_set_nosigpipe(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int v = info[1].As<Napi::Number>().Int32Value();
    if (s2_impl_set_nosigpipe(fd, v) < 0) return throw_errno(env);
    return env.Undefined();
}

static Napi::Value fn_get_nosigpipe(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int v = s2_impl_get_nosigpipe(fd);
    if (v < 0) return throw_errno(env);
    return Napi::Boolean::New(env, v != 0);
}

static Napi::Value fn_get_domain(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int v = s2_impl_get_domain(fd);
    if (v < 0) return throw_errno(env);
    return Napi::Number::New(env, v);
}

static Napi::Value fn_get_protocol(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int v = s2_impl_get_protocol(fd);
    if (v < 0) return throw_errno(env);
    return Napi::Number::New(env, v);
}

static Napi::Value fn_getsockopt_int(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int level = info[1].As<Napi::Number>().Int32Value();
    int optname = info[2].As<Napi::Number>().Int32Value();
    if (optname < 0) {
        Napi::Error::New(env, "Socket option not supported on this platform").ThrowAsJavaScriptException();
        return env.Null();
    }
    int val = 0;
    uint32_t len = (uint32_t)sizeof(val);
    if (s2_impl_getsockopt(fd, level, optname, &val, &len) < 0) return throw_errno(env);
    return Napi::Number::New(env, val);
}

static Napi::Value fn_setsockopt_int(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int level = info[1].As<Napi::Number>().Int32Value();
    int optname = info[2].As<Napi::Number>().Int32Value();
    int val = info[3].As<Napi::Number>().Int32Value();
    if (optname < 0) {
        Napi::Error::New(env, "Socket option not supported on this platform").ThrowAsJavaScriptException();
        return env.Null();
    }
    if (s2_impl_setsockopt(fd, level, optname, &val, (uint32_t)sizeof(val)) < 0) return throw_errno(env);
    return env.Undefined();
}

static Napi::Value fn_get_linger(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int onoff = 0, secs = 0;
    if (s2_impl_get_linger(fd, &onoff, &secs) < 0) return throw_errno(env);
    Napi::Array arr = Napi::Array::New(env, 2);
    arr.Set((uint32_t)0, Napi::Number::New(env, onoff));
    arr.Set((uint32_t)1, Napi::Number::New(env, secs));
    return arr;
}

static Napi::Value fn_set_linger(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int has_linger = info[1].As<Napi::Number>().Int32Value();
    int secs = info[2].As<Napi::Number>().Int32Value();
    if (s2_impl_set_linger(fd, has_linger, secs) < 0) return throw_errno(env);
    return env.Undefined();
}

static Napi::Value fn_get_timeout(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int is_write = info[1].As<Napi::Number>().Int32Value();
    int64_t us = 0;
    if (s2_impl_get_timeout(fd, is_write, &us) < 0) return throw_errno(env);
    return Napi::Number::New(env, (double)us);
}

static Napi::Value fn_set_timeout(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int is_write = info[1].As<Napi::Number>().Int32Value();
    int64_t us = (int64_t)info[2].As<Napi::Number>().DoubleValue();
    if (s2_impl_set_timeout(fd, is_write, us) < 0) return throw_errno(env);
    return env.Undefined();
}

static Napi::Value fn_set_tcp_keepalive_params(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int64_t time_ms = (int64_t)info[1].As<Napi::Number>().DoubleValue();
    int64_t interval_ms = (int64_t)info[2].As<Napi::Number>().DoubleValue();
    int32_t retries = info[3].As<Napi::Number>().Int32Value();
    if (s2_impl_set_tcp_keepalive_params(fd, time_ms, interval_ms, retries) < 0) return throw_errno(env);
    return env.Undefined();
}

static Napi::Value fn_get_tcp_keepalive_info(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int which = info[1].As<Napi::Number>().Int32Value();
    int v = which == 0
        ? s2_impl_get_tcp_keepalive_time_secs(fd)
        : (which == 1 ? s2_impl_get_tcp_keepalive_interval_secs(fd) : s2_impl_get_tcp_keepalive_retries(fd));
    if (v < 0) return throw_errno(env);
    return Napi::Number::New(env, v);
}

static Napi::Value fn_multicast_v4(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int join = info[1].As<Napi::Number>().Int32Value();
    std::string multi = info[2].As<Napi::String>().Utf8Value();
    std::string iface = info[3].IsString() ? info[3].As<Napi::String>().Utf8Value() : "";
    uint32_t idx = (uint32_t)info[4].As<Napi::Number>().Uint32Value();
    int use_idx = info[5].As<Napi::Number>().Int32Value();
    if (s2_impl_multicast_v4(fd, join, multi.c_str(), iface.empty() ? nullptr : iface.c_str(), idx, use_idx) < 0) {
        return throw_errno(env);
    }
    return env.Undefined();
}

static Napi::Value fn_multicast_v6(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int join = info[1].As<Napi::Number>().Int32Value();
    std::string multi = info[2].As<Napi::String>().Utf8Value();
    uint32_t idx = (uint32_t)info[3].As<Napi::Number>().Uint32Value();
    if (s2_impl_multicast_v6(fd, join, multi.c_str(), idx) < 0) return throw_errno(env);
    return env.Undefined();
}

static Napi::Value fn_shutdown(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int how = info[1].As<Napi::Number>().Int32Value();
    int sys_how = how == 0 ? s2_impl_opt_shut_rd() : (how == 1 ? s2_impl_opt_shut_wr() : s2_impl_opt_shut_rdwr());
    if (s2_impl_shutdown(fd, sys_how) < 0) return throw_errno(env);
    return env.Undefined();
}

static Napi::Value fn_close(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    if (s2_impl_close(fd) < 0) return throw_errno(env);
    return env.Undefined();
}

static Napi::Value fn_recv(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int len = info[1].As<Napi::Number>().Int32Value();
    int flags = info[2].As<Napi::Number>().Int32Value();
    void* tmp = len > 0 ? malloc((size_t)len) : nullptr;
    int64_t n = s2_impl_recv(fd, tmp, (uint64_t)(len > 0 ? len : 0), flags);
    if (n < 0) {
        free(tmp);
        return throw_errno(env);
    }
    Napi::Buffer<uint8_t> out = Napi::Buffer<uint8_t>::Copy(env, (const uint8_t*)(tmp != nullptr ? tmp : ""), (size_t)n);
    free(tmp);
    return out;
}

static Napi::Value fn_recvfrom(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int len = info[1].As<Napi::Number>().Int32Value();
    int flags = info[2].As<Napi::Number>().Int32Value();
    Socket2AddrStorage st;
    memset(&st.storage, 0, sizeof(st.storage));
    uint32_t addrlen = (uint32_t)sizeof(st.storage);
    void* tmp = len > 0 ? malloc((size_t)len) : nullptr;
    int64_t n = s2_impl_recvfrom(fd, tmp, (uint64_t)(len > 0 ? len : 0), flags, &st, &addrlen);
    if (n < 0) {
        free(tmp);
        return throw_errno(env);
    }
    Napi::Object res = Napi::Object::New(env);
    res.Set("data", Napi::Buffer<uint8_t>::Copy(env, (const uint8_t*)(tmp != nullptr ? tmp : ""), (size_t)n));
    res.Set("address", encode_addr_to_js(env, &st, addrlen));
    free(tmp);
    return res;
}

static Napi::Value fn_send(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    Napi::Uint8Array buf = info[1].As<Napi::Uint8Array>();
    int flags = info[2].As<Napi::Number>().Int32Value();
    int64_t n = s2_impl_send(fd, buf.Data(), (uint64_t)buf.ByteLength(), flags);
    if (n < 0) return throw_errno(env);
    return Napi::Number::New(env, (double)n);
}

static Napi::Value fn_sendto(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    Napi::Uint8Array buf = info[1].As<Napi::Uint8Array>();
    int flags = info[2].As<Napi::Number>().Int32Value();
    Socket2AddrStorage st;
    uint32_t addrlen = 0;
    fill_addr_from_js(env, info[3].As<Napi::Object>(), &st, &addrlen);
    int64_t n = s2_impl_sendto(fd, buf.Data(), (uint64_t)buf.ByteLength(), flags, &st, addrlen);
    if (n < 0) return throw_errno(env);
    return Napi::Number::New(env, (double)n);
}

static Napi::Value fn_sendmsg(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    Napi::Uint8Array buf = info[1].As<Napi::Uint8Array>();
    bool has_addr = info[2].IsObject();
    Socket2AddrStorage st;
    uint32_t addrlen = 0;
    if (has_addr) {
        fill_addr_from_js(env, info[2].As<Napi::Object>(), &st, &addrlen);
    }
    const void* cptr = nullptr;
    uint32_t clen = 0;
    if (info[3].IsTypedArray()) {
        Napi::Uint8Array ctrl = info[3].As<Napi::Uint8Array>();
        cptr = ctrl.Data();
        clen = (uint32_t)ctrl.ByteLength();
    }
    int flags = info[4].As<Napi::Number>().Int32Value();
    int64_t n = s2_impl_sendmsg(fd, buf.Data(), (uint64_t)buf.ByteLength(), has_addr ? &st : nullptr, addrlen, cptr, clen, flags);
    if (n < 0) return throw_errno(env);
    return Napi::Number::New(env, (double)n);
}

static Napi::Value fn_recvmsg(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int fd = info[0].As<Napi::Number>().Int32Value();
    int len = info[1].As<Napi::Number>().Int32Value();
    bool want_addr = info[2].ToBoolean().Value();
    int clen = info[3].As<Napi::Number>().Int32Value();
    int flags = info[4].As<Napi::Number>().Int32Value();
    Socket2AddrStorage st;
    memset(&st.storage, 0, sizeof(st.storage));
    uint32_t addrlen = want_addr ? (uint32_t)sizeof(st.storage) : 0u;
    uint32_t ctrllen = clen > 0 ? (uint32_t)clen : 0u;
    void* btmp = len > 0 ? malloc((size_t)len) : nullptr;
    void* ctmp = clen > 0 ? malloc((size_t)clen) : nullptr;
    int msg_flags = 0;
    int64_t n = s2_impl_recvmsg(
        fd,
        btmp,
        (uint64_t)(len > 0 ? len : 0),
        want_addr ? &st : nullptr,
        want_addr ? &addrlen : nullptr,
        ctmp,
        clen > 0 ? &ctrllen : nullptr,
        flags,
        &msg_flags
    );
    if (n < 0) {
        free(ctmp);
        free(btmp);
        return throw_errno(env);
    }
    size_t copy_b = (size_t)(n < (int64_t)len ? n : (int64_t)len);
    Napi::Object res = Napi::Object::New(env);
    res.Set("bytesRead", Napi::Number::New(env, (double)n));
    res.Set("msgFlags", Napi::Number::New(env, msg_flags));
    res.Set("controlLen", Napi::Number::New(env, (double)ctrllen));
    res.Set("data", Napi::Buffer<uint8_t>::Copy(env, (const uint8_t*)(btmp != nullptr ? btmp : ""), copy_b));
    if (clen > 0 && ctmp != nullptr) {
        size_t copy_c = ctrllen <= (uint32_t)clen ? (size_t)ctrllen : (size_t)clen;
        res.Set("control", Napi::Buffer<uint8_t>::Copy(env, (const uint8_t*)ctmp, copy_c));
    }
    if (want_addr) {
        res.Set("address", encode_addr_to_js(env, &st, addrlen));
    }
    free(ctmp);
    free(btmp);
    return res;
}

static Napi::Value fn_opt_const(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int id = info[0].As<Napi::Number>().Int32Value();
    int v = -1;
    switch (id) {
        case 0: v = s2_impl_opt_sol_socket(); break;
        case 1: v = s2_impl_opt_so_reuseaddr(); break;
        case 2: v = s2_impl_opt_so_reuseport(); break;
        case 3: v = s2_impl_opt_so_broadcast(); break;
        case 4: v = s2_impl_opt_so_keepalive(); break;
        case 5: v = s2_impl_opt_so_sndbuf(); break;
        case 6: v = s2_impl_opt_so_rcvbuf(); break;
        case 7: v = s2_impl_opt_so_error(); break;
        case 8: v = s2_impl_opt_so_type(); break;
        case 9: v = s2_impl_opt_so_acceptconn(); break;
        case 10: v = s2_impl_opt_so_oobinline(); break;
        case 11: v = s2_impl_opt_ipproto_ip(); break;
        case 12: v = s2_impl_opt_ipproto_ipv6(); break;
        case 13: v = s2_impl_opt_ipproto_tcp(); break;
        case 14: v = s2_impl_opt_tcp_nodelay(); break;
        case 15: v = s2_impl_opt_ip_ttl(); break;
        case 16: v = s2_impl_opt_ip_tos(); break;
        case 17: v = s2_impl_opt_ip_hdrincl(); break;
        case 18: v = s2_impl_opt_ip_multicast_loop(); break;
        case 19: v = s2_impl_opt_ip_multicast_ttl(); break;
        case 20: v = s2_impl_opt_ipv6_v6only(); break;
        case 21: v = s2_impl_opt_ipv6_multicast_loop(); break;
        case 22: v = s2_impl_opt_ipv6_multicast_hops(); break;
        case 23: v = s2_impl_opt_ipv6_unicast_hops(); break;
        case 24: v = s2_impl_opt_ipv6_hdrincl(); break;
        default: v = -1; break;
    }
    return Napi::Number::New(env, v);
}

static Napi::Object Init(Napi::Env env, Napi::Object exports) {
    exports.Set("socket", Napi::Function::New(env, fn_socket));
    exports.Set("socketpair", Napi::Function::New(env, fn_socketpair));
    exports.Set("bind", Napi::Function::New(env, fn_bind));
    exports.Set("connect", Napi::Function::New(env, fn_connect));
    exports.Set("pollConnect", Napi::Function::New(env, fn_poll_connect));
    exports.Set("listen", Napi::Function::New(env, fn_listen));
    exports.Set("accept", Napi::Function::New(env, fn_accept));
    exports.Set("getsockname", Napi::Function::New(env, fn_getsockname));
    exports.Set("getpeername", Napi::Function::New(env, fn_getpeername));
    exports.Set("tryClone", Napi::Function::New(env, fn_try_clone));
    exports.Set("setNonblocking", Napi::Function::New(env, fn_set_nonblocking));
    exports.Set("getNonblocking", Napi::Function::New(env, fn_get_nonblocking));
    exports.Set("setCloexec", Napi::Function::New(env, fn_set_cloexec));
    exports.Set("getCloexec", Napi::Function::New(env, fn_get_cloexec));
    exports.Set("setNosigpipe", Napi::Function::New(env, fn_set_nosigpipe));
    exports.Set("getNosigpipe", Napi::Function::New(env, fn_get_nosigpipe));
    exports.Set("getDomain", Napi::Function::New(env, fn_get_domain));
    exports.Set("getProtocol", Napi::Function::New(env, fn_get_protocol));
    exports.Set("getsockoptInt", Napi::Function::New(env, fn_getsockopt_int));
    exports.Set("setsockoptInt", Napi::Function::New(env, fn_setsockopt_int));
    exports.Set("getLinger", Napi::Function::New(env, fn_get_linger));
    exports.Set("setLinger", Napi::Function::New(env, fn_set_linger));
    exports.Set("getTimeout", Napi::Function::New(env, fn_get_timeout));
    exports.Set("setTimeout", Napi::Function::New(env, fn_set_timeout));
    exports.Set("setTcpKeepaliveParams", Napi::Function::New(env, fn_set_tcp_keepalive_params));
    exports.Set("getTcpKeepaliveInfo", Napi::Function::New(env, fn_get_tcp_keepalive_info));
    exports.Set("multicastV4", Napi::Function::New(env, fn_multicast_v4));
    exports.Set("multicastV6", Napi::Function::New(env, fn_multicast_v6));
    exports.Set("shutdown", Napi::Function::New(env, fn_shutdown));
    exports.Set("close", Napi::Function::New(env, fn_close));
    exports.Set("recv", Napi::Function::New(env, fn_recv));
    exports.Set("recvfrom", Napi::Function::New(env, fn_recvfrom));
    exports.Set("send", Napi::Function::New(env, fn_send));
    exports.Set("sendto", Napi::Function::New(env, fn_sendto));
    exports.Set("sendmsg", Napi::Function::New(env, fn_sendmsg));
    exports.Set("recvmsg", Napi::Function::New(env, fn_recvmsg));
    exports.Set("optConst", Napi::Function::New(env, fn_opt_const));
    return exports;
}

NODE_API_MODULE(socket2_native, Init)

} // namespace socket2_native
