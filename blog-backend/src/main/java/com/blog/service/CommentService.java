package com.blog.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.blog.pojo.entity.Comment;
import com.blog.pojo.vo.CommentVO;

import java.util.List;

public interface CommentService extends IService<Comment> {
    /**
     * 获取文章评论树（包含所有子评论）
     * @param articleId 文章ID
     * @return 评论树列表
     */
    List<CommentVO> getCommentTreeByArticleId(Long articleId);

    /**
     * 获取文章的一级评论（不包含子评论）
     */
    List<Comment> getCommentsByArticleId(Long articleId);

    /**
     * 获取某个一级评论下的所有子评论
     */
    List<Comment> getChildComments(Long rootId);

    /**
     * 创建评论（自动设置 rootId 和 level）
     */
    Comment createComment(Comment comment);
}