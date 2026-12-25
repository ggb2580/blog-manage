package com.blog.utils;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.HexFormat;

/**
 * @author Say my name
 */
@Component
public class JwtUtil {

    private final SecretKey key;
    private final long expiration;

    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.expiration}") long expiration) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiration = expiration;
    }

    public static final String TOKEN_VERSION_CLAIM = "ver";

    public String generateToken(Long userId, String username) {
        return generateToken(userId, username, null);
    }

    /** 绑定密码摘要版本，修改密码后旧令牌自动失效 */
    public String generateToken(Long userId, String username, String tokenVersion) {
        Date now = new Date();
        var builder = Jwts.builder()
                .subject(userId.toString())
                .claim("username", username)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expiration));
        if (tokenVersion != null && !tokenVersion.isEmpty()) {
            builder.claim(TOKEN_VERSION_CLAIM, tokenVersion);
        }
        return builder.signWith(key).compact();
    }

    /** 由密码哈希派生稳定的令牌版本（不直接暴露密码哈希） */
    public static String tokenVersion(String passwordHash) {
        if (passwordHash == null) return "";
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(passwordHash.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest).substring(0, 12);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public String getTokenVersion(String token) {
        Object ver = parseToken(token).get(TOKEN_VERSION_CLAIM);
        return ver == null ? null : String.valueOf(ver);
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public Long getUserId(String token) {
        return Long.parseLong(parseToken(token).getSubject());
    }
}
