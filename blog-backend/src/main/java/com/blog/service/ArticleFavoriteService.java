package com.blog.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.pojo.entity.Article;

/**
 * 文章收藏服务接口
 */
public interface ArticleFavoriteService {
    
    /**
     * 收藏或取消收藏
     * @param articleId 文章ID
     * @param userId 用户ID
     * @return true-收藏成功，false-取消收藏
     */
    boolean toggleFavorite(Long articleId, Long userId);
    
    /**
     * 检查用户是否已收藏
     * @param articleId 文章ID
     * @param userId 用户ID
     * @return true-已收藏，false-未收藏
     */
    boolean isFavorited(Long articleId, Long userId);
    
    /**
     * 获取我的收藏列表
     * @param page 分页对象
     * @param userId 用户ID
     * @return 收藏的文章列表
     */
    IPage<Article> getMyFavorites(Page<Article> page, Long userId);
}




























