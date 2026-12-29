package io.agentmesh.orchestrator.state.resp;

import io.agentmesh.orchestrator.state.RedisCache;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 极简 RESP2 客户端：GET / SET PX / SET NX PX / EVAL(CAS DEL) / INCR / PEXPIRE NX / DEL，
 * 零第三方坐标。每次命令一条连接，带连接 / 读取超时与显式协议错误。
 *
 * <p>与旧实现的差异：锁释放改为 Lua 脚本比对 token（旧版直接 DEL，可删掉别人的锁）；
 * 计数过期用 {@code PEXPIRE ... NX} 避免 INCR 与 PEXPIRE 之间的竞态；读取走缓冲流。
 */
public final class SocketRespClient implements RedisCache.RespClient {

    private static final int TIMEOUT_MS = 2_000;
    private static final String CAS_DELETE =
            "if redis.call('GET', KEYS[1]) == ARGV[1] then "
                    + "return redis.call('DEL', KEYS[1]) else return 0 end";

    private final String host;
    private final int port;

    public SocketRespClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    @Override
    public String get(String key) {
        Object reply = send("GET", key);
        return reply instanceof String s ? s : null;
    }

    @Override
    public boolean set(String key, String value, Duration ttl) {
        Object reply = hasTtl(ttl)
                ? send("SET", key, value, "PX", String.valueOf(ttl.toMillis()))
                : send("SET", key, value);
        return "OK".equals(reply);
    }

    @Override
    public String setIfAbsent(String key, Duration ttl) {
        String token = UUID.randomUUID().toString();
        Object reply = hasTtl(ttl)
                ? send("SET", key, token, "NX", "PX", String.valueOf(ttl.toMillis()))
                : send("SET", key, token, "NX");
        return "OK".equals(reply) ? token : null;
    }

    @Override
    public boolean compareAndDelete(String key, String token) {
        if (token == null) return false;
        Object reply = send("EVAL", CAS_DELETE, "1", key, token);
        return reply instanceof Number n && n.longValue() == 1L;
    }

    @Override
    public long incrementWithExpiry(String key, Duration window) {
        Object reply = send("INCR", key);
        if (!(reply instanceof Number n)) {
            throw new RespException("RESP error: INCR did not return an integer");
        }
        // NX = 仅在尚无 TTL 时设置，保证窗口不会被后续调用无限续期，且无 INCR/PEXPIRE 竞态。
        send("PEXPIRE", key, String.valueOf(window.toMillis()), "NX");
        return n.longValue();
    }

    private static boolean hasTtl(Duration ttl) {
        return ttl != null && !ttl.isZero() && !ttl.isNegative();
    }

    /** 同步 RESP2 请求：每个命令一条连接；失败抛 {@link RespException} 由调用方处理。 */
    private Object send(String... parts) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), TIMEOUT_MS);
            socket.setSoTimeout(TIMEOUT_MS);
            OutputStream out = new BufferedOutputStream(socket.getOutputStream());
            out.write(("*" + parts.length + "\r\n").getBytes(StandardCharsets.US_ASCII));
            for (String p : parts) {
                byte[] body = p.getBytes(StandardCharsets.UTF_8);
                out.write(("$" + body.length + "\r\n").getBytes(StandardCharsets.US_ASCII));
                out.write(body);
                out.write('\r');
                out.write('\n');
            }
            out.flush();
            return read(new BufferedInputStream(socket.getInputStream()));
        } catch (IOException e) {
            throw new RespException("RESP command failed: " + parts[0], e);
        }
    }

    private static Object read(InputStream in) throws IOException {
        int marker = in.read();
        if (marker == -1) throw new RespException("RESP connection closed");
        return switch (marker) {
            case '+' -> readLine(in);
            case ':' -> parseLong(readLine(in));
            case '$' -> readBulk(in);
            case '-' -> throw new RespException("RESP error: " + readLine(in));
            case '*' -> readArray(in);
            default -> throw new RespException("unexpected RESP reply marker: " + (char) marker);
        };
    }

    private static Object readBulk(InputStream in) throws IOException {
        int length = Integer.parseInt(readLine(in));
        if (length < 0) return null;
        byte[] body = in.readNBytes(length);
        if (body.length != length) throw new RespException("truncated RESP bulk string");
        expectCrLf(in);
        return new String(body, StandardCharsets.UTF_8);
    }

    private static List<Object> readArray(InputStream in) throws IOException {
        int length = Integer.parseInt(readLine(in));
        if (length < 0) return null;
        List<Object> items = new ArrayList<>(length);
        for (int i = 0; i < length; i++) items.add(read(in));
        return items;
    }

    private static long parseLong(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new RespException("malformed RESP integer: " + value, e);
        }
    }

    private static String readLine(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        int c;
        while ((c = in.read()) != -1 && c != '\r') sb.append((char) c);
        if (c == -1 || in.read() != '\n') throw new RespException("malformed RESP line");
        return sb.toString();
    }

    private static void expectCrLf(InputStream in) throws IOException {
        if (in.read() != '\r' || in.read() != '\n') throw new RespException("malformed RESP delimiter");
    }
}
