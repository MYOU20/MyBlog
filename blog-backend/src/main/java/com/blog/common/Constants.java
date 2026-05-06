package com.blog.common;

public class Constants {
    // JWT Token 前缀
    public static final String TOKEN_PREFIX = "Bearer ";

    // Token Header 名称
    public static final String TOKEN_HEADER = "Authorization";

    // 用户状态
    public static final Integer USER_STATUS_DISABLED = 0;
    public static final Integer USER_STATUS_ENABLED = 1;

    // 文章状态
    public static final Integer ARTICLE_STATUS_DRAFT = 0;
    public static final Integer ARTICLE_STATUS_PUBLISHED = 1;
    public static final Integer ARTICLE_STATUS_DELETED = 2;

    // 评论状态
    public static final Integer COMMENT_STATUS_PENDING = 0;
    public static final Integer COMMENT_STATUS_APPROVED = 1;
    public static final Integer COMMENT_STATUS_DELETED = 2;
}