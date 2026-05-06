package com.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统角色实体类
 * 用于 RBAC（基于角色的访问控制）模型中的角色定义
 */
@Data
@TableName("sys_role")
public class Role {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 角色编码（唯一标识，如：ADMIN、EDITOR、GUEST） */
    private String roleCode;

    /** 角色名称（用于前端展示，如：“管理员”、“编辑”、“访客”） */
    private String roleName;

    /** 角色描述 */
    private String description;

    /** 状态：0 - 禁用，1 - 启用 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}