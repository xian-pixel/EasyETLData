package com.sched.admin.security;

import com.sched.core.support.BizException;
import com.sched.enmu.ResultValue;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

/**
 * Token 签发与校验。
 * <p>
 * Token 结构：base64url(userId|expireAt|nonce).base64url(HMAC-SHA256签名)
 * Redis 中保存 sched:token:{nonce} -> userId，用于主动失效。
 */
@Service
@RequiredArgsConstructor
public class TokenService {

    private static final String REDIS_KEY_PREFIX = "sched:token:";
    private static final String ALGORITHM = "HmacSHA256";

    private final SecurityProperties properties;
    private final StringRedisTemplate redisTemplate;

    /** 签发 Token */
    public String issue(Long userId) {
        if (userId == null) {
            throw new BizException(ResultValue.NOT_LOGGED_IN, "用户ID不能为空");
        }

        long expireAt = System.currentTimeMillis() + properties.getTtlSeconds() * 1000;
        String nonce = UUID.randomUUID().toString().replace("-", "");

        String payload = userId + "|" + expireAt + "|" + nonce;
        String signature = sign(payload);

        String token = encode(payload) + "." + encode(signature);

        redisTemplate.opsForValue().set(
                REDIS_KEY_PREFIX + nonce,
                String.valueOf(userId),
                Duration.ofSeconds(properties.getTtlSeconds())
        );
        return token;
    }

    /** 校验 Token，返回 userId；失败抛 BizException */
    public Long verify(String token) {
        if (!StringUtils.hasText(token)) {
            throw new BizException(ResultValue.TOKEN_INVALID);
        }

        String[] parts = token.split("\\.", 2);
        if (parts.length != 2) {
            throw new BizException(ResultValue.TOKEN_INVALID);
        }

        String payload = decode(parts[0]);
        String expectedSign = sign(payload);
        if (!MessageDigest.isEqual(
                expectedSign.getBytes(StandardCharsets.UTF_8),
                parts[1].getBytes(StandardCharsets.UTF_8))) {
            throw new BizException(ResultValue.TOKEN_INVALID);
        }

        String[] claims = payload.split("\\|", 3);
        if (claims.length != 3) {
            throw new BizException(ResultValue.TOKEN_INVALID);
        }

        Long userId;
        long expireAt;
        try {
            userId = Long.valueOf(claims[0]);
            expireAt = Long.parseLong(claims[1]);
        } catch (NumberFormatException e) {
            throw new BizException(ResultValue.TOKEN_INVALID);
        }

        if (expireAt <= System.currentTimeMillis()) {
            throw new BizException(ResultValue.TOKEN_EXPIRED);
        }

        // Redis 中没有说明已被登出或被清理
        if (!Boolean.TRUE.equals(redisTemplate.hasKey(REDIS_KEY_PREFIX + claims[2]))) {
            throw new BizException(ResultValue.TOKEN_INVALID);
        }

        return userId;
    }

    /** 主动失效 Token */
    public void revoke(String token) {
        if (!StringUtils.hasText(token)) {
            return;
        }
        String[] parts = token.split("\\.", 2);
        if (parts.length != 2) {
            return;
        }
        try {
            String payload = decode(parts[0]);
            String[] claims = payload.split("\\|", 3);
            if (claims.length == 3) {
                redisTemplate.delete(REDIS_KEY_PREFIX + claims[2]);
            }
        } catch (IllegalArgumentException ignored) {
            // 非法 Token 的登出请求直接忽略
        }
    }

    /** 从请求头的完整值中提取纯 Token */
    public String extract(String headerValue) {
        String prefix = properties.getPrefix();
        if (!StringUtils.hasText(headerValue) || !headerValue.startsWith(prefix)) {
            return null;
        }
        String token = headerValue.substring(prefix.length()).trim();
        return token.isEmpty() ? null : token;
    }

    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(
                    properties.getSecret().getBytes(StandardCharsets.UTF_8),
                    ALGORITHM));
            return encode(Base64.getEncoder().encodeToString(
                    mac.doFinal(payload.getBytes(StandardCharsets.UTF_8))));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC 初始化失败", e);
        }
    }

    /** 统一用 URL-safe Base64，避免 + / = 在 Header 里出问题 */
    private String encode(String text) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private String decode(String text) {
        return new String(Base64.getUrlDecoder().decode(text), StandardCharsets.UTF_8);
    }
}
