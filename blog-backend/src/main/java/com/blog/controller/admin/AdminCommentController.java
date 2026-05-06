package com.blog.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.annotation.RequireAdmin;
import com.blog.common.Result;
import com.blog.common.ResultCode;
import com.blog.exception.BusinessException;
import com.blog.pojo.entity.Comment;
import com.blog.service.CommentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 管理端评论控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/comments")
@CrossOrigin
@RequireAdmin
public class AdminCommentController {

    @Autowired
    private CommentService commentService;

    /**
     * 获取评论列表（分页）
     */
    @GetMapping
    public Result<Page<Comment>> getComments(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {

        Page<Comment> page = new Page<>(current, size);
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();

        if (status != null) {
            wrapper.eq(Comment::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Comment::getContent, keyword)
                   .or()
                   .like(Comment::getNickname, keyword);
        }
        wrapper.orderByDesc(Comment::getCreateTime);

        Page<Comment> result = commentService.page(page, wrapper);
        return Result.success(result);
    }

    /**
     * 通过评论审核（将状态设为1-已发布）
     */
    @PostMapping("/{id}/approve")
    public Result<Void> approveComment(@PathVariable Long id) {
        Comment comment = commentService.getById(id);
        if (comment == null) {
            throw new BusinessException(ResultCode.COMMENT_NOT_FOUND, "评论不存在");
        }
        comment.setStatus(1);
        commentService.updateById(comment);
        log.info("管理员通过评论: id={}", id);
        return Result.success();
    }

    /**
     * 拒绝评论（将状态设为2-已删除/拒绝）
     */
    @PostMapping("/{id}/reject")
    public Result<Void> rejectComment(@PathVariable Long id) {
        Comment comment = commentService.getById(id);
        if (comment == null) {
            throw new BusinessException(ResultCode.COMMENT_NOT_FOUND, "评论不存在");
        }
        comment.setStatus(2);
        commentService.updateById(comment);
        log.info("管理员拒绝评论: id={}", id);
        return Result.success();
    }

    /**
     * 删除评论
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteComment(@PathVariable Long id) {
        Comment comment = commentService.getById(id);
        if (comment == null) {
            throw new BusinessException(ResultCode.COMMENT_NOT_FOUND, "评论不存在");
        }
        commentService.removeById(id);
        log.info("管理员删除评论: id={}", id);
        return Result.success();
    }
}
