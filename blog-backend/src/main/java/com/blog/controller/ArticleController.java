package com.blog.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.annotation.RequireAuth;
import com.blog.common.Result;
import com.blog.common.ResultCode;
import com.blog.context.UserContext;
import com.blog.exception.BusinessException;
import com.blog.pojo.entity.Article;
import com.blog.service.ArticleService;
import com.blog.service.RoleService;
import com.blog.util.SecurityUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 文章控制器（用户端）
 */
@Slf4j
@RestController
@RequestMapping("/api/articles")
@CrossOrigin
public class ArticleController {

    @Autowired
    private ArticleService articleService;

    @Autowired
    private RoleService roleService;

    /**
     * 获取文章列表（公开）
     */
    @GetMapping
    public Result<IPage<Article>> getArticles(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long tagId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {

        // 公开接口只能查看已发布文章
        if (status == null || status != 2) {
            status = 2;
        }

        Page<Article> page = new Page<>(current, size);
        IPage<Article> result = articleService.getArticlePage(page, status, categoryId, tagId, keyword, startDate, endDate);
        return Result.success(result);
    }

    /**
     * 获取文章详情（公开）
     */
    @GetMapping("/{id}")
    public Result<Article> getArticle(@PathVariable Long id) {
        SecurityUtil.validateId(id, "文章ID");
        Article article = articleService.getArticleDetail(id);
        // 增加浏览量
        articleService.incrementViewCount(id);
        return Result.success(article);
    }

    /**
     * 获取我的文章列表（需登录）
     */
    @GetMapping("/my")
    @RequireAuth
    public Result<IPage<Article>> getMyArticles(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {

        Long userId = UserContext.getUserId();
        Page<Article> page = new Page<>(current, size);
        IPage<Article> result = articleService.getMyArticles(page, userId, status, categoryId, keyword, startDate, endDate);
        return Result.success(result);
    }

    /**
     * 创建文章（需登录）
     */
    @PostMapping
    @RequireAuth
    public Result<Article> createArticle(@RequestBody Article article) {
        Long userId = UserContext.getUserId();

        // 验证标题
        if (article.getTitle() == null || article.getTitle().trim().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文章标题不能为空");
        }
        article.setTitle(SecurityUtil.validateAndSanitize(article.getTitle(), "标题", 200));

        // 判断是否为高级用户（AUTHOR 或 ADMIN）
        boolean isAuthor = roleService.hasRole(userId, "AUTHOR") || roleService.hasRole(userId, "ADMIN");

        Article created = articleService.createArticle(article, userId, isAuthor);
        return Result.success("文章创建成功", created);
    }

    /**
     * 更新文章（需登录，只能更新自己的文章）
     */
    @PutMapping("/{id}")
    @RequireAuth
    public Result<Void> updateArticle(@PathVariable Long id, @RequestBody Article article) {
        SecurityUtil.validateId(id, "文章ID");
        Long userId = UserContext.getUserId();
        article.setId(id);

        boolean isAuthor = roleService.hasRole(userId, "AUTHOR") || roleService.hasRole(userId, "ADMIN");
        articleService.updateArticleWithReview(article, userId, isAuthor);
        return Result.success();
    }

    /**
     * 删除文章（需登录，只能删除自己的文章）
     */
    @DeleteMapping("/{id}")
    @RequireAuth
    public Result<Void> deleteArticle(@PathVariable Long id) {
        SecurityUtil.validateId(id, "文章ID");
        Long userId = UserContext.getUserId();

        Article article = articleService.getById(id);
        if (article == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }

        boolean isAdmin = roleService.hasRole(userId, "ADMIN");
        if (!article.getAuthorId().equals(userId) && !isAdmin) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权删除他人文章");
        }

        article.setStatus(4); // 已删除
        articleService.updateById(article);
        return Result.success();
    }

    /**
     * 下架文章（需登录）
     */
    @PostMapping("/{id}/offline")
    @RequireAuth
    public Result<Void> offlineArticle(@PathVariable Long id) {
        SecurityUtil.validateId(id, "文章ID");
        Long userId = UserContext.getUserId();
        articleService.offlineArticle(id, userId);
        return Result.success();
    }

    /**
     * 上架文章（需登录）
     */
    @PostMapping("/{id}/online")
    @RequireAuth
    public Result<Void> onlineArticle(@PathVariable Long id) {
        SecurityUtil.validateId(id, "文章ID");
        Long userId = UserContext.getUserId();

        Article article = articleService.getById(id);
        if (article == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }
        if (!article.getAuthorId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作他人文章");
        }

        article.setStatus(2); // 已发布
        articleService.updateById(article);
        return Result.success();
    }

    /**
     * 获取热门文章（公开）
     */
    @GetMapping("/hot")
    public Result<IPage<Article>> getHotArticles(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(defaultValue = "hot") String type,
            @RequestParam(defaultValue = "30") Integer days) {

        Page<Article> page = new Page<>(current, size);
        IPage<Article> result = articleService.getHotArticles(page, type, days);
        return Result.success(result);
    }

    /**
     * 获取文章归档（公开）
     */
    @GetMapping("/archive")
    public Result<Map<String, Object>> getArchive() {
        return Result.success(articleService.getArticleArchive());
    }

}
