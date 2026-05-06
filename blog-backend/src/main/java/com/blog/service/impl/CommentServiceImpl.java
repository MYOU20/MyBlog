package com.blog.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.blog.common.ResultCode;
import com.blog.pojo.entity.Comment;
import com.blog.exception.BusinessException;
import com.blog.mapper.CommentMapper;
import com.blog.service.CommentService;
import com.blog.pojo.vo.CommentVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements CommentService {

    @Override
    public List<CommentVO> getCommentTreeByArticleId(Long articleId) {
        // 查询该文章的所有评论
        List<Comment> allComments = lambdaQuery()
                .eq(Comment::getArticleId, articleId)
                .eq(Comment::getStatus, 1)
                .orderByAsc(Comment::getLevel)
                .orderByAsc(Comment::getCreateTime)
                .list();

        if (allComments.isEmpty()) {
            return new ArrayList<>();
        }

        // 转换为 VO
        List<CommentVO> commentVOs = allComments.stream()
                .map(CommentVO::fromComment)
                .collect(Collectors.toList());

        // 创建 ID 到 CommentVO 的映射（用于快速查找父评论）
        Map<Long, CommentVO> commentMap = commentVOs.stream()
                .collect(Collectors.toMap(CommentVO::getId, vo -> vo));

        // 构建评论树
        List<CommentVO> rootComments = new ArrayList<>();
        for (CommentVO vo : commentVOs) {
            if (vo.getParentId() == null) {
                // 一级评论
                rootComments.add(vo);
            } else {
                // 子评论，添加到父评论的 children 中
                CommentVO parent = commentMap.get(vo.getParentId());
                if (parent != null) {
                    parent.getChildren().add(vo);
                    // 设置父评论昵称（用于显示 "回复@xxx"）
                    vo.setParentNickname(parent.getNickname());
                }
            }
        }

        return rootComments;
    }

    @Override
    public List<Comment> getCommentsByArticleId(Long articleId) {
        // 查询一级评论（parentId 为 NULL）
        return lambdaQuery()
                .eq(Comment::getArticleId, articleId)
                .isNull(Comment::getParentId)
                .eq(Comment::getStatus, 1)
                .orderByAsc(Comment::getCreateTime)
                .list();
    }

    @Override
    public List<Comment> getChildComments(Long rootId) {
        // 查询某个一级评论下的所有子评论
        return lambdaQuery()
                .eq(Comment::getRootId, rootId)
                .eq(Comment::getStatus, 1)
                .orderByAsc(Comment::getLevel)
                .orderByAsc(Comment::getCreateTime)
                .list();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Comment createComment(Comment comment) {
        // 如果是一级评论
        if (comment.getParentId() == null) {
            comment.setLevel(1);
            // 一级评论的 rootId 就是自己的 ID，但此时 ID 还未生成
            // 先设置 rootId 为 null，保存后手动设为自身 ID
            comment.setRootId(null);
            save(comment);
            // 更新 rootId 为自身 ID
            comment.setRootId(comment.getId());
            updateById(comment);
        } else {
            // 二级/多级评论
            Comment parentComment = getById(comment.getParentId());
            if (parentComment == null) {
                throw new BusinessException(ResultCode.PARENT_COMMENT_NOT_FOUND);
            }

            // 检查层级限制（最多支持 3 级评论）
            int newLevel = parentComment.getLevel() + 1;
            if (newLevel > 3) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR, "评论层级不能超过3级");
            }

            // 设置层级（父评论层级 + 1）
            comment.setLevel(newLevel);
            // 设置根评论 ID（继承父评论的 rootId；如果父是一级，则 rootId 为其自身 ID）
            if (parentComment.getRootId() != null) {
                comment.setRootId(parentComment.getRootId());
            } else {
                comment.setRootId(parentComment.getId());
            }
            // 继承文章 ID
            comment.setArticleId(parentComment.getArticleId());

            save(comment);
        }

        return comment;
    }
}