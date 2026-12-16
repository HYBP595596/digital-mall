package org.example.biyeshejibackend.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

/**
 * JWT 工具类（jjwt 0.11.x）。
 * <p>
 * 说明：密钥固定写死是为了让<b>重启服务后旧 token 仍然有效</b>；
 * 生产环境请改为从环境变量 / 配置中心注入（这里已支持 {@code JWT_SECRET} 环境变量覆盖）。
 * HS256 要求密钥长度 ≥ 32 字节。
 * <p>
 * token 中携带 userId、username、role 三个 claim，后端据此做无状态鉴权；
 * 角色变更后需要重新登录才能生效。
 */
public final class JwtUtil {

    /** 密钥：优先读环境变量 JWT_SECRET，否则用下面这个默认值（至少 32 字节） */
    private static final String SECRET = System.getenv()
            .getOrDefault("JWT_SECRET", "digital-mall-jwt-secret-key-change-me-2026");

    private static final Key KEY = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));

    /** 有效期：24 小时 */
    private static final long EXPIRE_MILLIS = 1000L * 60 * 60 * 24;

    private JwtUtil() {
    }

    /** 生成 token，Payload 里带 userId、username 和 role（ADMIN / MERCHANT / USER） */
    public static String createToken(Long userId, String username, String role) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .claim("userId", userId)
                .claim("username", username)
                .claim("role", role)
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(now + EXPIRE_MILLIS))
                .signWith(KEY, SignatureAlgorithm.HS256)
                .compact();
    }

    /** 解析 token，失败（过期/伪造/格式错）会抛异常 */
    public static Claims parseToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(KEY)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /** 从 token 里取 userId */
    public static Long getUserId(String token) {
        Object value = parseToken(token).get("userId");
        return value == null ? null : Long.valueOf(value.toString());
    }
}
