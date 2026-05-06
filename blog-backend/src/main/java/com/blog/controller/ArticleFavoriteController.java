package com.blog.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.annotation.RequireAuth;
import com.blog.common.Result;
import com.blog.context.UserContext;
import com.blog.pojo.entity.Article;
import com.blog.service.ArticleFavoriteService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 文章收藏控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/articles")
@CrossOrigin
public class ArticleFavoriteController {
    
    @Autowired
    private ArticleFavoriteService articleFavoriteService;
    
    /**
     * 收藏或取消收藏
     */
    @PostMapping("/{articleId}/favorite")
    @RequireAuth
    public Result<Map<String, Object>> toggleFavorite(@PathVariable Long articleId) {
        Long userId = UserContext.getUserId();
        
        boolean isFavorited = articleFavoriteService.toggleFavorite(articleId, userId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("isFavorited", isFavorited);
        
        return Result.success(result);
    }
    
    /**
     * 检查是否已收藏
     */
    @GetMapping("/{articleId}/favorite/status")
    public Result<Map<String, Object>> getFavoriteStatus(@PathVariable Long articleId) {
        Long userId = UserContext.getUserId();
        
        boolean isFavorited = userId != null ? articleFavoriteService.isFavorited(articleId, userId) : false;
        
        Map<String, Object> result = new HashMap<>();
        result.put("isFavorited", isFavorited);
        
        return Result.success(result);
    }
    
    /**
     * 获取我的收藏列表
     */
    @GetMapping("/favorites")
    @RequireAuth
    public Result<IPage<Article>> getMyFavorites(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        Long userId = UserContext.getUserId();
        
        Page<Article> page = new Page<>(current, size);
        IPage<Article> favorites = articleFavoriteService.getMyFavorites(page, userId);
        
        return Result.success(favorites);
    }
}




























