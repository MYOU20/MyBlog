package com.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 角色与权限关联实体类
 * 用于实现 RBAC（基于角色的访问控制）模型中的多对多关系：
 * 一个角色可拥有多个权限，一个权限可被多个角色共享。
 */
@Data
@TableName("sys_role_permission")
public class RolePermission {

    /**
     * 主键 ID（可选）
     * 注：中间表通常可省略自增主键，直接以 (role_id, permission_id) 作为联合主键。
     * 保留 id 字段便于 MyBatis-Plus 操作，但生产环境建议使用联合主键 + 无 id 设计。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 角色 ID，关联 sys_role 表 */
    private Long roleId;

    /** 权限 ID，关联 sys_permission 表 */
    private Long permissionId;

    /** 创建时间 */
    private LocalDateTime createTime;
}