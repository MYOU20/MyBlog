package com.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.blog.common.ResultCode;
import com.blog.exception.BusinessException;
import com.blog.mapper.ArticleLikeMapper;
import com.blog.mapper.ArticleMapper;
import com.blog.pojo.entity.Article;
import com.blog.pojo.entity.ArticleLike;
import com.blog.service.ArticleLikeService;
import com.blog.util.SecurityUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 文章点赞服务实现类
 */
@Slf4j
@Service
public class ArticleLikeServiceImpl implements ArticleLikeService {
    
    @Autowired
    private ArticleLikeMapper articleLikeMapper;
    
    @Autowired
    private ArticleMapper articleMapper;
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleLike(Long articleId, Long userId) {
        // 验证参数
        SecurityUtil.validateId(articleId, "文章ID");
        SecurityUtil.validateId(userId, "用户ID");
        
        // 检查文章是否存在
        Article article = articleMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND, "文章不存在");
        }
        
        // 检查是否已点赞
        LambdaQueryWrapper<ArticleLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ArticleLike::getArticleId, articleId)
                    .eq(ArticleLike::getUserId, userId);
        ArticleLike existingLike = articleLikeMapper.selectOne(queryWrapper);
        
        if (existingLike != null) {
            // 已点赞，取消点赞
            articleLikeMapper.deleteById(existingLike.getId());
            
            // 更新文章点赞数（减1）
            LambdaUpdateWrapper<Article> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Article::getId, articleId)
                        .setSql("like_count = GREATEST(like_count - 1, 0)");
            articleMapper.update(null, updateWrapper);
            
            log.info("用户取消点赞 - 文章ID: {}, 用户ID: {}", articleId, userId);
            return false;
        } else {
            // 未点赞，执行点赞
            ArticleLike articleLike = new ArticleLike();
            articleLike.setArticleId(articleId);
            articleLike.setUserId(userId);
            articleLikeMapper.insert(articleLike);
            
            // 更新文章点赞数（加1）
            LambdaUpdateWrapper<Article> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Article::getId, articleId)
                        .setSql("like_count = like_count + 1");
            articleMapper.update(null, updateWrapper);
            
            log.info("用户点赞 - 文章ID: {}, 用户ID: {}", articleId, userId);
            return true;
        }
    }
    
    @Override
    public boolean isLiked(Long articleId, Long userId) {
        if (articleId == null || userId == null) {
            return false;
        }
        
        LambdaQueryWrapper<ArticleLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ArticleLike::getArticleId, articleId)
                    .eq(ArticleLike::getUserId, userId);
        return articleLikeMapper.selectCount(queryWrapper) > 0;
    }
    
    @Override
    public int getLikeCount(Long articleId) {
        if (articleId == null) {
            return 0;
        }
        
        LambdaQueryWrapper<ArticleLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ArticleLike::getArticleId, articleId);
        return articleLikeMapper.selectCount(queryWrapper).intValue();
    }
}




























