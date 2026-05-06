package com.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统权限实体类
 * 用于 RBAC（基于角色的访问控制）模型中的权限定义
 */
@Data
@TableName("sys_permission")
public class Permission {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 权限编码（唯一标识，如：article:delete、user:view） */
    private String permissionCode;

    /** 权限名称（用于前端展示，如：“删除文章”、“查看用户”） */
    private String permissionName;

    /**
     * 资源类型
     * - menu：菜单项（用于侧边栏导航）
     * - button：按钮（用于页面操作权限控制）
     * - api：接口（用于后端接口权限校验）
     */
    private String resourceType;

    /**
     * 资源路径
     * - 若为 menu/button：前端路由路径（如 /admin/article）
     * - 若为 api：后端接口路径（如 /api/articles/{id}）
     */
    private String resourcePath;

    /**
     * HTTP 方法
     * 仅对 resourceType = "api" 有效
     * 可选值：GET、POST、PUT、DELETE、PATCH 等
     */
    private String method;

    /** 父权限 ID（用于构建菜单树或权限分组） */
    private Long parentId;

    /** 排序值，数值越小越靠前 */
    private Integer sortOrder;

    /** 描述信息 */
    private String description;

    /** 状态：0-禁用，1-启用 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}