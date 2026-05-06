package com.blog.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 密码测试工具类
 * 用于生成admin123的BCrypt哈希值
 */
public class PasswordTest {
    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        
        // 测试L5125302318T的BCrypt哈希值
        String password = "L5125302318T";
        
        System.out.println("原始密码: " + password);
        System.out.println("BCrypt哈希值:");
        for (int i = 0; i < 3; i++) {
            String encoded = encoder.encode(password);
            boolean matches = encoder.matches(password, encoded);
            System.out.println("哈希值" + (i+1) + ": " + encoded);
            System.out.println("验证结果: " + matches);
            System.out.println("长度: " + encoded.length());
            System.out.println("---");
        }
        
        // 验证现有admin123的哈希值
        String adminPassword = "admin123";
        String existingHash = "$2a$10$Pd6jiZheH7oPtQo6MfUwNONcnD5JQU/AoqzbiLfUbu6qUjL4oEZI6";
        boolean matchesExisting = encoder.matches(adminPassword, existingHash);
        System.out.println("\n验证admin123的哈希值:");
        System.out.println("哈希值: " + existingHash);
        System.out.println("验证结果: " + matchesExisting);
    }
}
