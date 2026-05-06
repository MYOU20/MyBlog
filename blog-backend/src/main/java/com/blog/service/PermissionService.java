package com.blog.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.blog.pojo.entity.Permission;

import java.util.List;

/**
 * 权限服务接口
 */
public interface PermissionService extends IService<Permission> {
    
    /**
     * 根据角色ID获取角色的所有权限
     */
    List<Permission> getPermissionsByRoleId(Long roleId);
    
    /**
     * 根据用户ID获取用户的所有权限（包括通过角色继承的权限）
     */
    List<Permission> getPermissionsByUserId(Long userId);
    
    /**
     * 检查用户是否拥有指定权限代码的权限
     */
    boolean hasPermission(Long userId, String permissionCode);
    
    /**
     * 检查用户是否拥有指定路径和方法的权限（用于URL权限控制）
     */
    boolean hasPermission(Long userId, String path, String method);
    
    /**
     * 为角色分配权限
     */
    void assignPermissionsToRole(Long roleId, List<Long> permissionIds);
}
