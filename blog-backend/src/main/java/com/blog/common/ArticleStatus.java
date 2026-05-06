package com.blog.common;

/**
 * 文章状态常量
 */
public class ArticleStatus {
    /** 草稿*/
    public static final int DRAFT = 0;
    
    /** 待审核（普通用户提交的文章）*/
    public static final int PENDING = 1;
    
    /** 已发布*/
    public static final int PUBLISHED = 2;
    
    /** 已下线*/
    public static final int OFFLINE = 3;
    
    /** 已删除*/
    public static final int DELETED = 4;
    
    /**
     * 获取状态名称
     */
    public static String getStatusName(int status) {
        switch (status) {
            case DRAFT:
                return "草稿";
            case PENDING:
                return "待审核";
            case PUBLISHED:
                return "已发布";
            case OFFLINE:
                return "已下线";
            case DELETED:
                return "已删除";
            default:
                return "未知";
        }
    }
}
