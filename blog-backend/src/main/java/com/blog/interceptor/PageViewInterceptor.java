package com.blog.interceptor;

import com.blog.service.PVUVService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 页面访问统计拦截器
 * 使用 Redis 进行实时 PV/UV 统计
 */
@Slf4j
@Component
public class PageViewInterceptor implements HandlerInterceptor {

    @Autowired
    private PVUVService pvuvService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String path = request.getRequestURI();
        String ipAddress = getClientIpAddress(request);

        // 仅统计 GET 请求且非后台管理路径
        if ("GET".equalsIgnoreCase(request.getMethod()) && !path.startsWith("/api/admin")) {
            // 1. 文章详情页：/api/articles/{id}
            if (path.matches("/api/articles/\\d+")) {
                pvuvService.recordVisit(path, ipAddress);
                log.debug("记录文章访问 - 路径: {}, IP: {}", path, ipAddress);
            }
            // 2. 首页、文章列表、分类、标签等公开页面
            else if (isPublicPage(path)) {
                // 使用 null 表示“全站”统计（或可传 "/"）
                pvuvService.recordVisit(null, ipAddress);
                log.debug("记录公开页面访问 - 路径: {}, IP: {}", path, ipAddress);
            }
        }

        return true;
    }

    /**
     * 判断是否为需要统计的公开页面
     */
    private boolean isPublicPage(String path) {
        return "/api/articles".equals(path) ||
                "/api/".equals(path) ||
                path.startsWith("/api/categories") ||
                path.startsWith("/api/tags");
    }

    /**
     * 获取客户端真实 IP 地址（支持代理）
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 处理多个 IP 的情况（如 X-Forwarded-For: client, proxy1, proxy2）
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}