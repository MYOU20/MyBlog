package com.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("blog_article")
public class Article {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String content;

    private String summary;

    private String coverImage;
    
    /**
     * 文章图片路径列表（JSON格式，存储文章中使用的所有图片URL）
     */
    @TableField("image_paths")
    private String imagePaths;

    private Long categoryId;

    private Long authorId;

    private Integer viewCount;

    private Integer likeCount;

    /**
     * 文章状态: 0-草稿, 1-待审核, 2-已发布, 3-已下架, 4-已删除
     */
    private Integer status;

    /**
     * 审核状态: 0-无需审核(高级用户直接发布), 1-待审核, 2-已通过, 3-已拒绝
     */
    private Integer reviewStatus;

    /**
     * 审核时间
     */
    private LocalDateTime reviewTime;

    /**
     * 审核人ID
     */
    private Long reviewerId;

    /**
     * 审核意见
     */
    private String reviewComment;

    private Integer isTop;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}