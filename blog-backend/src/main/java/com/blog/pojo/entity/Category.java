package com.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 博客分类实体类
 * 支持多级分类（树形结构），可归属系统或用户
 */
@Data
@TableName("blog_category")
public class Category {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 分类名称 */
    private String name;

    /** 分类描述 */
    private String description;

    /** 排序值，数值越小越靠前 */
    private Integer sortOrder;

    /**
     * 所有者 ID
     * - 若 ownerType = "SYSTEM"，则 ownerId 通常为 null 或固定值（如 0）
     * - 若 ownerType = "USER"，则 ownerId 为具体用户 ID
     */
    private Long ownerId;

    /**
     * 所有者类型
     * - SYSTEM：系统预设分类（如“默认分类”、“公告”等）
     * - USER：用户自定义分类
     */
    private String ownerType;

    /**
     * 父分类 ID
     * - 顶级分类 parentId = null 或 0
     * - 子分类指向父级 id
     */
    private Long parentId;

    /**
     * 分类层级
     * - 1：一级分类（根）
     * - 2：二级分类
     * - 以此类推（建议限制最大深度，如 ≤3）
     */
    private Integer level;

    /**
     * 分类路径（用于快速查询祖先/后代）
     * 格式示例："/1/5/12" 表示 id=12 的分类，其父为 5，祖父为 1
     * 可用于：
     *   - 快速判断是否为某分类的子分类（LIKE '/1/5/%'）
     *   - 前端面包屑导航构建
     *   - 避免递归查询
     */
    private String path;

    /** 状态：0-禁用，1-启用 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}