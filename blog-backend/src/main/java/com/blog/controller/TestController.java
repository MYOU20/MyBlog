package com.blog.controller;

import com.blog.common.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 测试 Controller，用于生成密码哈希
 * 用于测试 BCrypt 密码加密
 */
@RestController
public class TestController {

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * 根路径直接 302 到用户端首页 —— 访客访问博客就该看到博客本身
     */
    @GetMapping("/")
    public void index(javax.servlet.http.HttpServletResponse response) throws java.io.IOException {
        response.sendRedirect("http://localhost:8082/");
    }

    /**
     * API 根路径
     */
    @GetMapping("/api")
    public Result<Map<String, Object>> apiIndex() {
        Map<String, Object> info = new HashMap<>();
        info.put("name", "个人博客系统 API");
        info.put("version", "1.0.0");
        info.put("status", "running");
        info.put("time", LocalDateTime.now().toString());
        return Result.success(info);
    }

    /**
     * 健康检查
     */
    @GetMapping("/api/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("time", LocalDateTime.now().toString());
        health.put("endpoints", new String[]{
            "用户端: http://localhost:8082",
            "管理端: http://localhost:8080",
            "后端API: http://localhost:8081/api"
        });
        return Result.success(health);
    }

    @GetMapping("/api/test/generate-password")
    public String generatePassword(@RequestParam(defaultValue = "admin123") String password) {
        String encoded = passwordEncoder.encode(password);
        boolean matches = passwordEncoder.matches(password, encoded);
        return "原始密码: " + password + "\n" +
                "BCrypt哈希: " + encoded + "\n" +
                "长度: " + encoded.length() + "\n" +
                "验证: " + matches;
    }
}