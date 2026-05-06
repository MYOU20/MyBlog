package com.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.blog.pojo.entity.Role;
import com.blog.pojo.entity.UserRole;
import com.blog.mapper.RoleMapper;
import com.blog.mapper.UserRoleMapper;
import com.blog.service.RoleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 角色服务实现类
 */
@Slf4j
@Service
public class RoleServiceImpl extends ServiceImpl<RoleMapper, Role> implements RoleService {
    
    @Autowired
    private UserRoleMapper userRoleMapper;
    
    @Override
    public List<Role> getRolesByUserId(Long userId) {
        List<UserRole> userRoles = userRoleMapper.selectList(
                new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, userId)
        );
        List<Long> roleIds = userRoles.stream()
                .map(UserRole::getRoleId)
                .collect(Collectors.toList());
        if (roleIds.isEmpty()) {
            return Collections.emptyList();
        }
        return listByIds(roleIds);
    }
    
    @Override
    public Role getByRoleCode(String roleCode) {
        return getOne(new LambdaQueryWrapper<Role>().eq(Role::getRoleCode, roleCode));
    }
    
    @Override
    public void assignRolesToUser(Long userId, List<Long> roleIds) {
        // 先删除用户的所有角色
        userRoleMapper.delete(new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, userId));
        // 重新分配角色
        for (Long roleId : roleIds) {
            UserRole userRole = new UserRole();
            userRole.setUserId(userId);
            userRole.setRoleId(roleId);
            userRoleMapper.insert(userRole);
        }
    }
    
    @Override
    public boolean hasRole(Long userId, String roleCode) {
        List<Role> roles = getRolesByUserId(userId);
        return roles.stream().anyMatch(role -> roleCode.equals(role.getRoleCode()));
    }
}
