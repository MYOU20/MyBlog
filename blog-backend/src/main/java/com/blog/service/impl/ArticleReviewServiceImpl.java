package com.blog.service.impl;

import com.blog.common.ArticleStatus;
import com.blog.common.ResultCode;
import com.blog.pojo.entity.Article;
import com.blog.exception.BusinessException;
import com.blog.service.ArticleReviewService;
import com.blog.service.ArticleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 文章审核服务实现
 */
@Slf4j
@Service
public class ArticleReviewServiceImpl implements ArticleReviewService {
    
    @Autowired
    private ArticleService articleService;
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveArticle(Long articleId, Long reviewerId, String comment) {
        Article article = articleService.getById(articleId);
        if (article == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }
        
        // 只有待审核状态的文章才能审核
        if (article.getStatus() != ArticleStatus.PENDING) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "该文章不是待审核状态，无法审核");
        }
        
        // 更新文章状态为已发布
        article.setStatus(ArticleStatus.PUBLISHED);
        article.setReviewStatus(2); // 已通过
        article.setReviewTime(LocalDateTime.now());
        article.setReviewerId(reviewerId);
        article.setReviewComment(comment);
        
        articleService.updateById(article);
        
        log.info("文章审核通过 - 文章ID: {}, 审核人ID: {}", articleId, reviewerId);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectArticle(Long articleId, Long reviewerId, String comment) {
        Article article = articleService.getById(articleId);
        if (article == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }
        
        // 只有待审核状态的文章才能审核
        if (article.getStatus() != ArticleStatus.PENDING) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "该文章不是待审核状态，无法审核");
        }
        
        if (comment == null || comment.trim().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "拒绝审核必须填写审核意见");
        }
        
        // 更新文章状态为草稿，审核状态为已拒绝
        article.setStatus(ArticleStatus.DRAFT);
        article.setReviewStatus(3); // 已拒绝
        article.setReviewTime(LocalDateTime.now());
        article.setReviewerId(reviewerId);
        article.setReviewComment(comment);
        
        articleService.updateById(article);
        
        log.info("文章审核拒绝 - 文章ID: {}, 审核人ID: {}, 意见: {}", articleId, reviewerId, comment);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void offlineArticle(Long articleId, Long operatorId) {
        Article article = articleService.getById(articleId);
        if (article == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }
        
        // 只有已发布的文章才能下线
        if (article.getStatus() != ArticleStatus.PUBLISHED) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "只有已发布的文章才能下线");
        }
        
        article.setStatus(ArticleStatus.OFFLINE);
        articleService.updateById(article);
        
        log.info("文章下线 - 文章ID: {}, 操作人ID: {}", articleId, operatorId);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onlineArticle(Long articleId, Long operatorId) {
        Article article = articleService.getById(articleId);
        if (article == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }
        
        // 只有下线的文章才能上线
        if (article.getStatus() != ArticleStatus.OFFLINE) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "只有下线的文章才能上线");
        }
        
        article.setStatus(ArticleStatus.PUBLISHED);
        articleService.updateById(article);
        
        log.info("文章上线 - 文章ID: {}, 操作人ID: {}", articleId, operatorId);
    }
}
