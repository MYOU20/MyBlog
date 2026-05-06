package com.blog.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.annotation.RequireAdmin;
import com.blog.common.ArticleStatus;
import com.blog.common.Result;
import com.blog.common.ResultCode;
import com.blog.context.UserContext;
import com.blog.exception.BusinessException;
import com.blog.pojo.entity.Article;
import com.blog.service.ArticleReviewService;
import com.blog.service.ArticleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * 管理端文章控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/articles")
@CrossOrigin
@RequireAdmin
public class AdminArticleController {

    @Autowired
    private ArticleService articleService;

    @Autowired
    private ArticleReviewService articleReviewService;

    /**
     * 获取文章列表（管理端，支持所有状态）
     */
    @GetMapping
    public Result<IPage<Article>> getArticles(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "15") long size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer reviewStatus,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sortBy) {

        Page<Article> page = new Page<>(current, size);
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<>();

        // 不显示已删除文章
        wrapper.ne(Article::getStatus, ArticleStatus.DELETED);

        if (status != null) {
            wrapper.eq(Article::getStatus, status);
        }
        if (reviewStatus != null) {
            wrapper.eq(Article::getReviewStatus, reviewStatus);
        }
        if (categoryId != null) {
            wrapper.eq(Article::getCategoryId, categoryId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Article::getTitle, keyword)
                    .or().like(Article::getSummary, keyword));
        }

        if ("viewCount".equals(sortBy)) {
            wrapper.orderByDesc(Article::getViewCount);
        } else if ("likeCount".equals(sortBy)) {
            wrapper.orderByDesc(Article::getLikeCount);
        } else {
            wrapper.orderByDesc(Article::getCreateTime);
        }

        IPage<Article> result = articleService.page(page, wrapper);
        return Result.success(result);
    }

    /**
     * 获取文章详情
     */
    @GetMapping("/{id}")
    public Result<Article> getArticle(@PathVariable Long id) {
        Article article = articleService.getById(id);
        if (article == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }
        return Result.success(article);
    }

    /**
     * 创建文章（管理员直接发布，无需审核）
     */
    @PostMapping
    public Result<Article> createArticle(@RequestBody Article article) {
        Long adminId = UserContext.getUserId();
        article.setAuthorId(adminId);
        article.setViewCount(0);
        article.setLikeCount(0);
        article.setReviewStatus(0); // 无需审核
        article.setCreateTime(LocalDateTime.now());
        article.setUpdateTime(LocalDateTime.now());

        if (article.getStatus() == null) {
            article.setStatus(ArticleStatus.PUBLISHED);
        }

        articleService.save(article);
        log.info("管理员创建文章 - 文章ID: {}, 管理员ID: {}", article.getId(), adminId);
        return Result.success("文章创建成功", article);
    }

    /**
     * 更新文章
     */
    @PutMapping("/{id}")
    public Result<Void> updateArticle(@PathVariable Long id, @RequestBody Article article) {
        Article existing = articleService.getById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }
        article.setId(id);
        article.setUpdateTime(LocalDateTime.now());
        articleService.updateById(article);
        return Result.success();
    }

    /**
     * 删除文章（逻辑删除）
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteArticle(@PathVariable Long id) {
        Article article = articleService.getById(id);
        if (article == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }
        article.setStatus(ArticleStatus.DELETED);
        article.setUpdateTime(LocalDateTime.now());
        articleService.updateById(article);
        log.info("管理员删除文章 - 文章ID: {}", id);
        return Result.success();
    }

    /**
     * 审核通过
     */
    @PostMapping("/{id}/approve")
    public Result<Void> approveArticle(@PathVariable Long id,
                                        @RequestBody(required = false) java.util.Map<String, String> body) {
        Long reviewerId = UserContext.getUserId();
        String comment = body != null ? body.get("reviewComment") : null;
        articleReviewService.approveArticle(id, reviewerId, comment);
        return Result.success();
    }

    /**
     * 审核拒绝
     */
    @PostMapping("/{id}/reject")
    public Result<Void> rejectArticle(@PathVariable Long id,
                                       @RequestBody(required = false) java.util.Map<String, String> body) {
        Long reviewerId = UserContext.getUserId();
        String comment = body != null ? body.get("reviewComment") : null;
        articleReviewService.rejectArticle(id, reviewerId, comment);
        return Result.success();
    }

    /**
     * 下架文章
     */
    @PostMapping("/{id}/offline")
    public Result<Void> offlineArticle(@PathVariable Long id) {
        Article article = articleService.getById(id);
        if (article == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }
        article.setStatus(ArticleStatus.OFFLINE);
        article.setUpdateTime(LocalDateTime.now());
        articleService.updateById(article);
        return Result.success();
    }

    /**
     * 上架文章
     */
    @PostMapping("/{id}/online")
    public Result<Void> onlineArticle(@PathVariable Long id) {
        Article article = articleService.getById(id);
        if (article == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }
        article.setStatus(ArticleStatus.PUBLISHED);
        article.setUpdateTime(LocalDateTime.now());
        articleService.updateById(article);
        return Result.success();
    }
}
