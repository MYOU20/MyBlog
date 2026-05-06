package com.blog.config;

import com.blog.security.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;

@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class SecurityConfig extends WebSecurityConfigurerAdapter {

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    @Override
    public AuthenticationManager authenticationManagerBean() throws Exception {
        return super.authenticationManagerBean();
    }

    @Override
    protected void configure(AuthenticationManagerBuilder auth) throws Exception {
        auth.userDetailsService(userDetailsService).passwordEncoder(passwordEncoder());
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http.csrf().disable()
                .cors().and() // 启用 CORS（使用下方定义的 CorsConfigurationSource）
                .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                .and()
                .authorizeRequests()
                // 根路径、健康检查、favicon、错误页
                .antMatchers("/", "/api", "/api/health", "/favicon.ico", "/error").permitAll()
                // 认证相关接口（登录、注册等）允许所有人访问
                .antMatchers("/api/auth/**").permitAll()
                // 用户端公开接口
                .antMatchers("/api/articles", "/api/articles/**").permitAll()
                .antMatchers("/api/categories", "/api/categories/**").permitAll()
                .antMatchers("/api/tags", "/api/tags/**").permitAll()
                .antMatchers("/api/comments", "/api/comments/**").permitAll()
                .antMatchers("/api/statistics", "/api/statistics/**").permitAll()
                .antMatchers("/api/files/**").permitAll()
                .antMatchers("/uploads/**").permitAll()
                // 测试接口（开发环境）
                .antMatchers("/api/test/**").permitAll()
                // 管理端接口需要认证（权限验证由 AOP 处理）
                .antMatchers("/api/admin/**").authenticated()
                // 其他所有接口都需要认证
                .anyRequest().authenticated()
                .and()
                // 确保uploads路径在JWT过滤器之前就被允许访问
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                // 禁用默认的登录页面和基本认证
                .httpBasic().disable()
                .formLogin().disable();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // 开发常用前端地址（用户端和管理端）
        configuration.setAllowedOrigins(Arrays.asList(
                "http://localhost:8080",
                "http://localhost:8082",
                "http://127.0.0.1:8080",
                "http://127.0.0.1:8082",
                "http://192.168.130.35:8080",
                "http://192.168.130.35:8082"
        ));

        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true); // 允许携带 Cookie / Authorization
        configuration.setMaxAge(3600L);
        configuration.setExposedHeaders(Arrays.asList("Authorization", "Content-Type")); // 暴露 Authorization 头给前端读取

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration); // API 路径
        source.registerCorsConfiguration("/uploads/**", configuration); // 上传文件路径也需要CORS支持
        return source;
    }
}