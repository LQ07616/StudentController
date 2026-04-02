package com.hitwh.util;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * JWT工具类：生成Token、解析Token、验证Token有效性
 */
@Slf4j
public class JWTUtils {
    // 1. 密钥
    private static final SecretKey SECRET_KEY = Keys.secretKeyFor(SignatureAlgorithm.HS256);

    // 2. Token过期时间：2小时（7200000毫秒，可根据需求改）
    private static final long EXPIRATION_TIME = 7200000;

    /**
     * 生成Token（登录成功后调用）
     * @param userId 用户ID（普通用户/商户的ID，管理员可以传0）
     * @param userType 用户类型（0=普通，1=商户，2=管理员）
     * @return 生成的JWT Token字符串
     */
    public static String generateToken(Integer userId, Integer userType) {
        try {
            String token = Jwts.builder()
                    // 往Token里存自定义数据（Claims）：用户ID、用户类型
                    .claim("userId", userId)
                    .claim("userType", userType)
                    // 设置Token过期时间
                    .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                    // 用密钥签名（防止Token被篡改）
                    .signWith(SignatureAlgorithm.HS256, SECRET_KEY)
                    .compact();
            log.info("【JWT】生成Token成功 - 用户ID：{}，用户类型：{}", userId, userType);
            return token;
        } catch (Exception e) {
            log.error("【JWT】生成Token失败", e);
            throw new RuntimeException("生成登录凭证失败，请重试");
        }
    }

    /**
     * 解析Token，获取里面的用户信息（拦截器里调用）
     * @param token 前端传的Token字符串
     * @return Token里的自定义数据（Claims）
     */
    public static Claims parseToken(String token) {
        try {
            // 解析Token并验证签名、过期时间
            return Jwts.parser()
                    .setSigningKey(SECRET_KEY)
                    .parseClaimsJws(token)
                    .getBody();
        } catch (ExpiredJwtException e) {
            log.warn("【JWT】Token已过期", e);
            throw new RuntimeException("登录凭证已过期，请重新登录");
        } catch (JwtException e) {
            log.warn("【JWT】Token无效（被篡改/格式错误）", e);
            throw new RuntimeException("登录凭证无效，请重新登录");
        } catch (Exception e) {
            log.error("【JWT】解析Token失败", e);
            throw new RuntimeException("验证登录状态失败，请重试");
        }
    }
}