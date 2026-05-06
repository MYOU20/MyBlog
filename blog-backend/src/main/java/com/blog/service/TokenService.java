package com.blog.service;

/**
 * Token服务接口
 * 提供Token的生成、验证、删除等功能，使用JWT和Redis实现
 */
public interface TokenService {
    
    /**
     * 生成并存储Token
     * @param userId 用户ID
     * @param username 用户名
     * @return Token字符串
     */
    String generateAndStoreToken(Long userId, String username);
    
    /**
     * 验证Token是否有效
     * 1. 检查Token是否有效（JWT验证）
     * 2. 检查Token是否存在于Redis中
     * 3. 检查Token中的值与Redis中的值是否一致
     * @param token Token字符串
     * @return 是否有效
     */
    boolean validateToken(String token);
    
    /**
     * 从Token中解析用户ID
     * @param token Token字符串
     * @return 用户ID，如果Token无效则返回null
     */
    Long getUserIdFromToken(String token);
    
    /**
     * 从Token中解析用户名
     * @param token Token字符串
     * @return 用户名，如果Token无效则返回null
     */
    String getUsernameFromToken(String token);
    
    /**
     * 删除Token（登出时调用）
     * @param token Token字符串
     */
    void deleteToken(String token);
    
    /**
     * 刷新Token（延长过期时间）
     * @param token Token字符串
     */
    void refreshToken(String token);
    
    /**
     * 根据用户ID删除该用户的所有Token（用于强制下线等场景）
     * @param userId 用户ID
     */
    void deleteTokenByUserId(Long userId);
}
