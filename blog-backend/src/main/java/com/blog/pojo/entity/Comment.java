package com.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 博客评论实体类
 * 支持多级嵌套评论（树形结构），通过 parentId + rootId + level 实现高效查询与展示
 */
@Data
@TableName("blog_comment")
public class Comment {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属文章 ID */
    private Long articleId;

    /** 评论用户 ID（若为游客评论，可为 null） */
    private Long userId;

    /** 昵称（用于游客或未绑定昵称的用户） */
    private String nickname;

    /** 邮箱（用于通知或头像生成，如 Gravatar） */
    private String email;

    /** 评论内容 */
    private String content;

    /**
     * 父评论 ID
     * - 顶级评论：parentId = null 或 0
     * - 回复某条评论：parentId = 被回复评论的 id
     * 用于构建直接父子关系
     */
    private Long parentId;

    /**
     * 根评论 ID（即该评论所属的顶层评论）
     * - 顶级评论：rootId = 自身 id
     * - 子评论/孙评论：rootId = 最顶层评论的 id
     * 用途：
     *   - 快速加载某篇文章下的所有评论树（按 rootId 分组）
     *   - 避免递归查询整棵树
     *   - 支持“查看对话”功能
     */
    private Long rootId;

    /**
     * 评论层级
     * - 1：顶级评论
     * - 2：直接回复
     * - 3：回复的回复（依此类推）
     * 建议限制最大深度（如 ≤5），防止过深嵌套影响体验
     */
    private Integer level;

    /**
     * 评论状态
     * - 0：待审核（适用于开启评论审核）
     * - 1：已发布
     * - 2：已删除（逻辑删除）
     * - 3：垃圾评论（可选）
     */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;
}