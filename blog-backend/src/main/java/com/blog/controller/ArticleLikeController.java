package com.blog.controller;

import com.blog.annotation.RequireAuth;
import com.blog.common.Result;
import com.blog.context.UserContext;
import com.blog.service.ArticleLikeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 文章点赞控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/articles/{articleId}")
@CrossOrigin
public class ArticleLikeController {
    
    @Autowired
    private ArticleLikeService articleLikeService;
    
    /**
     * 点赞或取消点赞
     */
    @PostMapping("/like")
    @RequireAuth
    public Result<Map<String, Object>> toggleLike(@PathVariable Long articleId) {
        Long userId = UserContext.getUserId();
        
        boolean isLiked = articleLikeService.toggleLike(articleId, userId);
        int likeCount = articleLikeService.getLikeCount(articleId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("isLiked", isLiked);
        result.put("likeCount", likeCount);
        
        return Result.success(result);
    }
    
    /**
     * 检查是否已点赞
     */
    @GetMapping("/like/status")
    public Result<Map<String, Object>> getLikeStatus(@PathVariable Long articleId) {
        Long userId = UserContext.getUserId();
        
        boolean isLiked = userId != null ? articleLikeService.isLiked(articleId, userId) : false;
        int likeCount = articleLikeService.getLikeCount(articleId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("isLiked", isLiked);
        result.put("likeCount", likeCount);
        
        return Result.success(result);
    }
}

