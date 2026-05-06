package com.blog.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 瀵嗙爜鐢熸垚宸ュ叿
 * 鐢ㄤ簬鐢熸垚BCrypt瀵嗙爜鍝堝笇鍊?
 */
public class PasswordGenerator {
    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        
        // 鐢熸垚admin123鐨勫搱甯屽€?
        String password = "L5125302318T";
        String encoded = encoder.encode(password);
        System.out.println("========================================");
        System.out.println("瀵嗙爜: " + password);
        System.out.println("BCrypt鍝堝笇鍊? " + encoded);
        System.out.println("========================================");
        
        // 楠岃瘉
        boolean matches = encoder.matches(password, encoded);
        System.out.println("楠岃瘉缁撴灉: " + matches);
        System.out.println("========================================");
        
        // 鐢熸垚鍏朵粬鐢ㄦ埛鐨勫瘑鐮?
        System.out.println("\n鍏朵粬鐢ㄦ埛瀵嗙爜:");
        System.out.println("editor123: " + encoder.encode("editor123"));
        System.out.println("author123: " + encoder.encode("author123"));
        System.out.println("user123: " + encoder.encode("user123"));
    }
}













































