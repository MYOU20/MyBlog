package com.blog.aspect;

import com.blog.annotation.RequireAdmin;
import com.blog.annotation.RequireAuth;
import com.blog.common.ResultCode;
import com.blog.context.UserContext;
import com.blog.exception.BusinessException;
import com.blog.service.RoleService;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 权限控制切面
 * 处理 @RequireAuth 和 @RequireAdmin 注解
 * 基于RBAC权限模型
 */
@Slf4j
@Aspect
@Component
@Order(1) // 优先级高于其他切面
public class AuthorizationAspect {

    @Autowired
    private RoleService roleService;

    /**
     * 处理 @RequireAuth 注解
     */
    @Before("@annotation(requireAuth)")
    public void checkAuth(JoinPoint joinPoint, RequireAuth requireAuth) {
        if (!UserContext.isLoggedIn()) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, requireAuth.message());
        }
        log.debug("权限验证通过 - 用户ID: {}, 方法: {}",
                UserContext.getUserId(), joinPoint.getSignature().getName());
    }

    /**
     * 处理 @RequireAdmin 注解
     * 检查用户是否拥有 ADMIN 角色
     */
    @Before("@annotation(requireAdmin)")
    public void checkAdmin(JoinPoint joinPoint, RequireAdmin requireAdmin) {
        if (!UserContext.isLoggedIn()) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
        }

        Long userId = UserContext.getUserId();

        // 基于RBAC检查用户是否拥有 ADMIN 角色
        if (!roleService.hasRole(userId, "ADMIN")) {
            log.warn("非管理员尝试访问管理员接口 - 用户ID: {}, 方法: {}",
                    userId, joinPoint.getSignature().getName());
            throw new BusinessException(ResultCode.FORBIDDEN, requireAdmin.message());
        }

        log.debug("管理员权限验证通过 - 用户ID: {}, 方法: {}",
                userId, joinPoint.getSignature().getName());
    }

    /**
     * 处理类级别的 @RequireAuth 注解
     */
    @Before("@within(requireAuth)")
    public void checkAuthClass(JoinPoint joinPoint, RequireAuth requireAuth) {
        checkAuth(joinPoint, requireAuth);
    }

    /**
     * 处理类级别的 @RequireAdmin 注解
     */
    @Before("@within(requireAdmin)")
    public void checkAdminClass(JoinPoint joinPoint, RequireAdmin requireAdmin) {
        checkAdmin(joinPoint, requireAdmin);
    }
}