package com.blog.context;

import com.alibaba.ttl.TransmittableThreadLocal;
import lombok.Data;

/**
 * 用户上下文
 * 使用TransmittableThreadLocal存储当前请求的用户信息，支持异步线程传递
 * 
 * 为什么使用TransmittableThreadLocal而不是ThreadLocal：
 * 1. ThreadLocal无法在异步线程中传递（如使用@Async注解的方法）
 * 2. TransmittableThreadLocal可以在线程池中传递，支持异步任务
 * 3. 在Spring的异步任务中，使用TransmittableThreadLocal可以正确传递用户上下文
 * 4. 需要在配置类中配置TTL装饰器，确保线程池中的线程可以传递上下文
 */
@Data
public class UserContext {
    
    private static final TransmittableThreadLocal<Long> USER_ID = new TransmittableThreadLocal<>();
    private static final TransmittableThreadLocal<String> USERNAME = new TransmittableThreadLocal<>();
    private static final TransmittableThreadLocal<String> TOKEN = new TransmittableThreadLocal<>();
    
    /**
     * 设置当前用户ID
     */
    public static void setUserId(Long userId) {
        USER_ID.set(userId);
    }
    
    /**
     * 获取当前用户ID
     */
    public static Long getUserId() {
        return USER_ID.get();
    }
    
    /**
     * 设置当前用户名
     */
    public static void setUsername(String username) {
        USERNAME.set(username);
    }
    
    /**
     * 获取当前用户名
     */
    public static String getUsername() {
        return USERNAME.get();
    }
    
    /**
     * 设置当前Token
     */
    public static void setToken(String token) {
        TOKEN.set(token);
    }
    
    /**
     * 获取当前Token
     */
    public static String getToken() {
        return TOKEN.get();
    }
    
    /**
     * 设置所有用户信息
     */
    public static void set(Long userId, String username, String token) {
        setUserId(userId);
        setUsername(username);
        setToken(token);
    }
    
    /**
     * 清除所有用户信息
     */
    public static void clear() {
        USER_ID.remove();
        USERNAME.remove();
        TOKEN.remove();
    }
    
    /**
     * 检查用户是否已登录
     */
    public static boolean isLoggedIn() {
        return getUserId() != null;
    }
}
