package com.blog.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 密码哈希生成器
 * 用于生成BCrypt密码哈希，与SecurityConfig中的BCryptPasswordEncoder保持一致
 */
public class PasswordHashGenerator {
    public static void main(String[] args) {
        // 使用与SecurityConfig中相同的BCryptPasswordEncoder
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        
        String password = "L5125302318T";
        
        System.out.println("=== 原始密码哈希生成 ===");
        System.out.println("原始密码: " + password);
        System.out.println();
        
        // 原始密码哈希生成
        String encoded = encoder.encode(password);
        boolean matches = encoder.matches(password, encoded);
        
        System.out.println("BCrypt哈希值: " + encoded);
        System.out.println("验证是否匹配: " + matches);
        System.out.println("哈希长度: " + encoded.length());
        System.out.println();
        
        // 生成SQL更新语句
        System.out.println("=== SQL更新语句 ===");
        System.out.println("UPDATE sys_user SET password = '" + encoded + "' WHERE username = 'myou';");
        System.out.println("UPDATE sys_user SET password = '" + encoded + "' WHERE username = 'user001';");
    }
}
