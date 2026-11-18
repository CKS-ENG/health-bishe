package etu.gzccc.springboot.health.utils;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import etu.gzccc.springboot.health.common.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Date;

/**
 * JWT 工具类：生成 / 校验 / 解析 Token
 */
@Slf4j
@Component
public class JwtUtil {

    private static final String ISSUER = "health";
    private static final String CLAIM_USER_ID = "userId";
    private static final String CLAIM_USERNAME = "username";
    private static final String CLAIM_ROLE = "role";

    /** 签名密钥（application.yml -> jwt.secret） */
    @Value("${jwt.secret}")
    private String secret;

    /** 过期时间，单位毫秒（application.yml -> jwt.expire） */
    @Value("${jwt.expire}")
    private Long expire;

    /** 请求头名称（application.yml -> jwt.header） */
    @Value("${jwt.header}")
    private String header;

    /** Token 前缀，默认 "Bearer "（application.yml -> jwt.prefix） */
    @Value("${jwt.prefix:Bearer }")
    private String prefix;

    /**
     * 生成 Token
     */
    public String createToken(Long userId, String username, String role) {
        long now = System.currentTimeMillis();
        return JWT.create()
                .withIssuer(ISSUER)
                .withClaim(CLAIM_USER_ID, userId)
                .withClaim(CLAIM_USERNAME, username)
                .withClaim(CLAIM_ROLE, role)
                .withIssuedAt(new Date(now))
                .withExpiresAt(new Date(now + expire))
                .sign(algorithm());
    }

    /**
     * 校验并解析 Token，失败抛业务异常 401
     */
    public DecodedJWT parseToken(String token) {
        if (!StringUtils.hasText(token)) {
            throw new BusinessException(401, "未登录或 Token 为空");
        }
        try {
            JWTVerifier verifier = JWT.require(algorithm()).withIssuer(ISSUER).build();
            return verifier.verify(token);
        } catch (JWTVerificationException e) {
            log.warn("Token 校验失败: {}", e.getMessage());
            throw new BusinessException(401, "Token 无效或已过期，请重新登录");
        }
    }

    /**
     * 校验 Token 是否有效
     */
    public boolean validate(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 获取用户 ID
     */
    public Long getUserId(String token) {
        return parseToken(token).getClaim(CLAIM_USER_ID).asLong();
    }

    /**
     * 获取用户名
     */
    public String getUsername(String token) {
        return parseToken(token).getClaim(CLAIM_USERNAME).asString();
    }

    /**
     * 获取角色
     */
    public String getRole(String token) {
        return parseToken(token).getClaim(CLAIM_ROLE).asString();
    }

    /**
     * 从请求头中取出 Token（自动去掉 "Bearer " 前缀）
     */
    public String getToken(HttpServletRequest request) {
        String value = request.getHeader(header);
        if (!StringUtils.hasText(value)) {
            return null;
        }
        if (StringUtils.hasText(prefix) && value.startsWith(prefix)) {
            return value.substring(prefix.length()).trim();
        }
        return value.trim();
    }

    private Algorithm algorithm() {
        return Algorithm.HMAC256(secret);
    }
}