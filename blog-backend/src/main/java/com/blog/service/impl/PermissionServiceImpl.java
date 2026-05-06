package com.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.blog.pojo.entity.Permission;
import com.blog.pojo.entity.Role;
import com.blog.pojo.entity.RolePermission;
import com.blog.mapper.PermissionMapper;
import com.blog.mapper.RolePermissionMapper;
import com.blog.service.PermissionService;
import com.blog.service.RoleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 权限服务实现类
 */
@Slf4j
@Service
public class PermissionServiceImpl extends ServiceImpl<PermissionMapper, Permission> implements PermissionService {
    
    @Autowired
    private RolePermissionMapper rolePermissionMapper;
    
    @Autowired
    private RoleService roleService;
    
    @Override
    public List<Permission> getPermissionsByRoleId(Long roleId) {
        List<RolePermission> rolePermissions = rolePermissionMapper.selectList(
                new LambdaQueryWrapper<RolePermission>().eq(RolePermission::getRoleId, roleId)
        );
        List<Long> permissionIds = rolePermissions.stream()
                .map(RolePermission::getPermissionId)
                .collect(Collectors.toList());
        if (permissionIds.isEmpty()) {
            return Collections.emptyList();
        }
        return listByIds(permissionIds);
    }
    
    @Override
    public List<Permission> getPermissionsByUserId(Long userId) {
        // 获取用户的所有角色
        List<Role> roles = roleService.getRolesByUserId(userId);
        // 获取所有角色拥有的权限，去重后返回
        Set<Long> permissionIds = roles.stream()
                .flatMap(role -> getPermissionsByRoleId(role.getId()).stream())
                .map(Permission::getId)
                .collect(Collectors.toSet());
        if (permissionIds.isEmpty()) {
            return Collections.emptyList();
        }
        return listByIds(new ArrayList<>(permissionIds));
    }
    
    @Override
    public boolean hasPermission(Long userId, String permissionCode) {
        List<Permission> permissions = getPermissionsByUserId(userId);
        return permissions.stream()
                .anyMatch(p -> permissionCode.equals(p.getPermissionCode()));
    }
    
    @Override
    public boolean hasPermission(Long userId, String path, String method) {
        List<Permission> permissions = getPermissionsByUserId(userId);
        return permissions.stream()
                .anyMatch(p -> path.equals(p.getResourcePath()) 
                        && (method == null || method.equalsIgnoreCase(p.getMethod())));
    }
    
    @Override
    public void assignPermissionsToRole(Long roleId, List<Long> permissionIds) {
        // 先删除角色的所有权限
        rolePermissionMapper.delete(new LambdaQueryWrapper<RolePermission>().eq(RolePermission::getRoleId, roleId));
        for (Long permissionId : permissionIds) {
            RolePermission rolePermission = new RolePermission();
            rolePermission.setRoleId(roleId);
            rolePermission.setPermissionId(permissionId);
            rolePermissionMapper.insert(rolePermission);
        }
    }
}
