package com.blog.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 生成myou用户的密码哈希
 * 原始密码: L5125302318T
 */
public class GenerateMyouPassword {
    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        
        String password = "L5125302318T";
        
        System.out.println("=== 生成用户L5125302318T 原始密码BCrypt哈希 ===");
        System.out.println();
        
        // 生成三次，每次生成的哈希值都不同
        for (int i = 0; i < 3; i++) {
            String encoded = encoder.encode(password);
            boolean matches = encoder.matches(password, encoded);
            System.out.println("哈希值" + (i+1) + ": " + encoded);
            System.out.println("验证是否匹配: " + matches);
            System.out.println("哈希长度: " + encoded.length());
            System.out.println();
        }
        
        // 生成SQL更新语句
        System.out.println("=== SQL更新语句 ===");
        String hash = encoder.encode(password);
        System.out.println("UPDATE sys_user SET password = '" + hash + "' WHERE username = 'myou';");
        System.out.println("UPDATE sys_user SET password = '" + hash + "' WHERE username = 'user001';");
    }
}
