package com.blog.service;

/**
 * 文章点赞服务接口
 */
public interface ArticleLikeService {
    
    /**
     * 点赞或取消点赞
     * @param articleId 文章ID
     * @param userId 用户ID
     * @return true-点赞成功，false-取消点赞
     */
    boolean toggleLike(Long articleId, Long userId);
    
    /**
     * 检查用户是否已点赞
     * @param articleId 文章ID
     * @param userId 用户ID
     * @return true-已点赞，false-未点赞
     */
    boolean isLiked(Long articleId, Long userId);
    
    /**
     * 获取文章点赞数
     * @param articleId 文章ID
     * @return 点赞数
     */
    int getLikeCount(Long articleId);
}




























