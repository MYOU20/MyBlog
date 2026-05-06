package com.blog.controller;

import com.blog.annotation.RequireAuth;
import com.blog.common.Result;
import com.blog.common.ResultCode;
import com.blog.context.UserContext;
import com.blog.pojo.entity.Comment;
import com.blog.exception.BusinessException;
import com.blog.service.CommentService;
import com.blog.service.RoleService;
import com.blog.pojo.vo.CommentVO;
import com.blog.util.SecurityUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/comments")
@CrossOrigin
public class CommentController {

    @Autowired
    private CommentService commentService;
    
    @Autowired
    private RoleService roleService;

    /**
     * 获取文章评论树（包含所有子评论，嵌套结构）
     */
    @GetMapping("/tree")
    public Result<List<CommentVO>> getCommentTree(@RequestParam Long articleId) {
        // 验证ID参数
        SecurityUtil.validateId(articleId, "文章ID");
        List<CommentVO> comments = commentService.getCommentTreeByArticleId(articleId);
        return Result.success(comments);
    }

    /**
     * 获取文章的一级评论（不包含子评论，扁平列表）
     */
    @GetMapping
    public Result<List<Comment>> getComments(@RequestParam Long articleId) {
        // 验证ID参数
        SecurityUtil.validateId(articleId, "文章ID");
        List<Comment> comments = commentService.getCommentsByArticleId(articleId);
        return Result.success(comments);
    }

    /**
     * 创建评论
     * - 如果 parentId 为 null，则是一级评论；
     * - 如果用户已登录，自动填充用户信息（nickname, userId）；
     * - 未登录用户需手动填写 nickname 和 email。
     */
    @PostMapping
    public Result<Comment> createComment(@RequestBody Comment comment) {
        // 输入验证和清理
        if (comment.getContent() == null || comment.getContent().trim().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评论内容不能为空");
        }
        
        // 验证并清理评论内容（防止XSS和SQL注入）
        comment.setContent(SecurityUtil.validateCommentContent(comment.getContent()));
        
        // 验证文章ID
        if (comment.getArticleId() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文章ID不能为空");
        }
        SecurityUtil.validateId(comment.getArticleId(), "文章ID");
        
        // 验证父评论ID（如果存在）
        if (comment.getParentId() != null) {
            SecurityUtil.validateId(comment.getParentId(), "父评论ID");
        }
        
        // 从 UserContext 获取已登录用户信息
        Long userId = UserContext.getUserId();
        String username = UserContext.getUsername();

        // 如果已登录，自动填充用户信息
        if (userId != null) {
            comment.setUserId(userId);
            if (comment.getNickname() == null || comment.getNickname().isEmpty()) {
                comment.setNickname(username);
            }
        } else {
            // 未登录用户必须提供昵称
            if (comment.getNickname() == null || comment.getNickname().trim().isEmpty()) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "昵称不能为空");
            }
            // 验证并清理昵称
            comment.setNickname(SecurityUtil.validateNickname(comment.getNickname()));
        }
        
        // 验证邮箱（可选）
        if (comment.getEmail() != null && !comment.getEmail().trim().isEmpty()) {
            comment.setEmail(SecurityUtil.validateEmail(comment.getEmail()));
        }

        comment.setStatus(1); // 1 表示已审核/正常状态
        Comment savedComment = commentService.createComment(comment);
        return Result.success("评论成功", savedComment);
    }

    /**
     * 获取某个一级评论下的所有子评论（扁平列表，非树形）
     */
    @GetMapping("/children/{rootId}")
    public Result<List<Comment>> getChildComments(@PathVariable Long rootId) {
        // 验证ID参数
        SecurityUtil.validateId(rootId, "评论ID");
        List<Comment> comments = commentService.getChildComments(rootId);
        return Result.success(comments);
    }

    /**
     * 删除评论（只有评论作者或管理员可以删除）
     */
    @DeleteMapping("/{id}")
    @RequireAuth
    public Result<Void> deleteComment(@PathVariable Long id) {
        // 验证ID参数
        SecurityUtil.validateId(id, "评论ID");
        
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
        }
        
        // 检查评论是否存在，以及是否有权限删除
        Comment comment = commentService.getById(id);
        if (comment == null) {
            throw new BusinessException(ResultCode.COMMENT_NOT_FOUND, "评论不存在");
        }
        
        // 只有评论作者或管理员可以删除
        boolean isAuthor = comment.getUserId() != null && comment.getUserId().equals(userId);
        boolean isAdmin = roleService.hasRole(userId, "ADMIN");
        
        if (!isAuthor && !isAdmin) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只有评论作者或管理员可以删除评论");
        }
        
        commentService.removeById(id);
        return Result.success();
    }
}