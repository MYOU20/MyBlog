package com.blog.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 生成原始密码的BCrypt哈希
 */
public class GeneratePassword {
    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        
        String password = "L5125302318T";
        
        // 生成原始密码的BCrypt哈希
        System.out.println("原始密码: " + password);
        System.out.println("BCrypt哈希值:");
        for (int i = 0; i < 3; i++) {
            String encoded = encoder.encode(password);
            boolean matches = encoder.matches(password, encoded);
            System.out.println("哈希值" + (i+1) + ": " + encoded);
            System.out.println("验证是否匹配: " + matches);
            System.out.println("哈希长度: " + encoded.length());
            System.out.println("---");
        }
    }
}
