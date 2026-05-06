package com.blog.service.impl;

import com.blog.service.TokenService;
import com.blog.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Token服务实现类
 * 使用Redis存储Token，实现Token的生成、验证、删除等功能
 */
@Slf4j
@Service
public class TokenServiceImpl implements TokenService {
    
    @Autowired
    private JwtUtil jwtUtil;
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    @Value("${jwt.expiration}")
    private Long expiration;
    
    private static final String TOKEN_PREFIX = "token:";
    private static final String USER_TOKEN_PREFIX = "user:token:";
    
    @Override
    public String generateAndStoreToken(Long userId, String username) {
        // 生成JWT Token
        String token = jwtUtil.generateToken(userId, username);
        
        // 存储Token到Redis，key为token:{token}
        String tokenKey = TOKEN_PREFIX + token;
        String tokenValue = userId + ":" + username;
        redisTemplate.opsForValue().set(tokenKey, tokenValue, expiration, TimeUnit.MILLISECONDS);
        
        // 存储用户ID到Token的映射，key为user:token:{userId}
        String userTokenKey = USER_TOKEN_PREFIX + userId;
        redisTemplate.opsForValue().set(userTokenKey, token, expiration, TimeUnit.MILLISECONDS);
        
        log.debug("Token生成并存储到Redis - 用户ID: {}, Token: {}", userId, token);
        return token;
    }
    
    @Override
    public boolean validateToken(String token) {
        if (token == null || token.isEmpty()) {
            return false;
        }
        
        // 1. 验证JWT Token是否有效
        if (!jwtUtil.validateToken(token)) {
            log.warn("JWT Token验证失败: {}", token);
            return false;
        }
        
        // 2. 检查Token是否存在于Redis中
        String tokenKey = TOKEN_PREFIX + token;
        Object redisValue = redisTemplate.opsForValue().get(tokenKey);
        if (redisValue == null) {
            log.warn("Token不存在于Redis中: {}", token);
            return false;
        }
        
        // 3. 验证Redis中的值与Token中的值是否一致
        Long userIdFromToken = jwtUtil.getUserIdFromToken(token);
        String usernameFromToken = jwtUtil.getUsernameFromToken(token);
        
        if (userIdFromToken == null || usernameFromToken == null) {
            log.warn("从Token中解析用户信息失败");
            return false;
        }
        
        String expectedValue = userIdFromToken + ":" + usernameFromToken;
        if (!expectedValue.equals(redisValue.toString())) {
            log.warn("Token中的值与Redis中的值不匹配");
            return false;
        }
        
        log.debug("Token验证成功 - 用户ID: {}, 用户名: {}", userIdFromToken, usernameFromToken);
        return true;
    }
    
    @Override
    public Long getUserIdFromToken(String token) {
        if (!validateToken(token)) {
            return null;
        }
        return jwtUtil.getUserIdFromToken(token);
    }
    
    @Override
    public String getUsernameFromToken(String token) {
        if (!validateToken(token)) {
            return null;
        }
        return jwtUtil.getUsernameFromToken(token);
    }
    
    @Override
    public void deleteToken(String token) {
        Long userId = jwtUtil.getUserIdFromToken(token);
        if (userId != null) {
            String tokenKey = TOKEN_PREFIX + token;
            String userTokenKey = USER_TOKEN_PREFIX + userId;
            
            redisTemplate.delete(tokenKey);
            redisTemplate.delete(userTokenKey);
            
            log.debug("Token删除成功 - 用户ID: {}", userId);
        }
    }
    
    @Override
    public void refreshToken(String token) {
        if (validateToken(token)) {
            Long userId = jwtUtil.getUserIdFromToken(token);
            String username = jwtUtil.getUsernameFromToken(token);
            
            if (userId != null && username != null) {
                String tokenKey = TOKEN_PREFIX + token;
                String tokenValue = userId + ":" + username;
                redisTemplate.opsForValue().set(tokenKey, tokenValue, expiration, TimeUnit.MILLISECONDS);
                
                String userTokenKey = USER_TOKEN_PREFIX + userId;
                redisTemplate.opsForValue().set(userTokenKey, token, expiration, TimeUnit.MILLISECONDS);
                
                log.debug("Token刷新成功 - 用户ID: {}", userId);
            }
        }
    }
    
    @Override
    public void deleteTokenByUserId(Long userId) {
        String userTokenKey = USER_TOKEN_PREFIX + userId;
        Object token = redisTemplate.opsForValue().get(userTokenKey);
        if (token != null) {
            String tokenKey = TOKEN_PREFIX + token.toString();
            redisTemplate.delete(tokenKey);
        }
        redisTemplate.delete(userTokenKey);
        log.debug("用户所有Token删除成功 - 用户ID: {}", userId);
    }
}
