package com.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.ResultCode;
import com.blog.exception.BusinessException;
import com.blog.mapper.ArticleFavoriteMapper;
import com.blog.mapper.ArticleMapper;
import com.blog.pojo.entity.Article;
import com.blog.pojo.entity.ArticleFavorite;
import com.blog.service.ArticleFavoriteService;
import com.blog.util.SecurityUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 文章收藏服务实现类
 */
@Slf4j
@Service
public class ArticleFavoriteServiceImpl implements ArticleFavoriteService {
    
    @Autowired
    private ArticleFavoriteMapper articleFavoriteMapper;
    
    @Autowired
    private ArticleMapper articleMapper;
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleFavorite(Long articleId, Long userId) {
        // 验证参数
        SecurityUtil.validateId(articleId, "文章ID");
        SecurityUtil.validateId(userId, "用户ID");
        
        // 检查文章是否存在
        Article article = articleMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND, "文章不存在");
        }
        
        // 检查是否已收藏
        LambdaQueryWrapper<ArticleFavorite> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ArticleFavorite::getArticleId, articleId)
                    .eq(ArticleFavorite::getUserId, userId);
        ArticleFavorite existingFavorite = articleFavoriteMapper.selectOne(queryWrapper);
        
        if (existingFavorite != null) {
            // 已收藏，取消收藏
            articleFavoriteMapper.deleteById(existingFavorite.getId());
            log.info("用户取消收藏 - 文章ID: {}, 用户ID: {}", articleId, userId);
            return false;
        } else {
            // 未收藏，执行收藏
            ArticleFavorite articleFavorite = new ArticleFavorite();
            articleFavorite.setArticleId(articleId);
            articleFavorite.setUserId(userId);
            articleFavoriteMapper.insert(articleFavorite);
            log.info("用户收藏 - 文章ID: {}, 用户ID: {}", articleId, userId);
            return true;
        }
    }
    
    @Override
    public boolean isFavorited(Long articleId, Long userId) {
        if (articleId == null || userId == null) {
            return false;
        }
        
        LambdaQueryWrapper<ArticleFavorite> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ArticleFavorite::getArticleId, articleId)
                    .eq(ArticleFavorite::getUserId, userId);
        return articleFavoriteMapper.selectCount(queryWrapper) > 0;
    }
    
    @Override
    public IPage<Article> getMyFavorites(Page<Article> page, Long userId) {
        // 通过JOIN查询收藏的文章
        // 这里简化处理，先查询收藏记录，再查询文章
        LambdaQueryWrapper<ArticleFavorite> favoriteWrapper = new LambdaQueryWrapper<>();
        favoriteWrapper.eq(ArticleFavorite::getUserId, userId)
                       .orderByDesc(ArticleFavorite::getCreateTime);
        
        // 获取收藏的文章ID列表
        IPage<ArticleFavorite> favoritePage = articleFavoriteMapper.selectPage(
            new Page<>(page.getCurrent(), page.getSize()), 
            favoriteWrapper
        );
        
        // 构建文章查询
        Page<Article> articlePage = new Page<>(page.getCurrent(), page.getSize());
        if (favoritePage.getRecords().isEmpty()) {
            return articlePage;
        }
        
        // 提取文章ID列表
        Long[] articleIds = favoritePage.getRecords().stream()
            .map(ArticleFavorite::getArticleId)
            .toArray(Long[]::new);
        
        // 查询文章
        LambdaQueryWrapper<Article> articleWrapper = new LambdaQueryWrapper<>();
        articleWrapper.in(Article::getId, articleIds)
                     .orderByDesc(Article::getCreateTime);
        
        return articleMapper.selectPage(articlePage, articleWrapper);
    }
}




























