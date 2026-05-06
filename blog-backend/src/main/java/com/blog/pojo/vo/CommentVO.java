package com.blog.pojo.vo;

import com.blog.pojo.entity.Comment;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 评论视图对象（VO）
 * 用于前端展示，支持嵌套子评论和父评论信息
 */
@Data
public class CommentVO {

    private Long id;
    private Long articleId;
    private Long userId;
    private String nickname;
    private String email;
    private String content;
    private Long parentId;
    private Long rootId;
    private Integer level;
    private Integer status;

    /**
     * 创建时间（格式化为字符串，便于前端直接显示）
     * 建议：也可使用 @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") 保持 LocalDateTime 类型
     */
    private String createTime;

    /**
     * 子评论列表（用于构建树形结构）
     */
    private List<CommentVO> children = new ArrayList<>();

    /**
     * 被回复用户的昵称（即父评论的 nickname）
     * 用于显示如：“@张三 回复：...” 的效果
     */
    private String parentNickname;

    /**
     * 将 Comment 实体转换为 CommentVO
     * 注意：此方法仅做基础字段拷贝，parentNickname 和 children 需在 Service 层额外设置
     */
    public static CommentVO fromComment(Comment comment) {
        if (comment == null) {
            return null;
        }
        CommentVO vo = new CommentVO();
        vo.setId(comment.getId());
        vo.setArticleId(comment.getArticleId());
        vo.setUserId(comment.getUserId());
        vo.setNickname(comment.getNickname());
        vo.setEmail(comment.getEmail());
        vo.setContent(comment.getContent());
        vo.setParentId(comment.getParentId());
        vo.setRootId(comment.getRootId());
        vo.setLevel(comment.getLevel());
        vo.setStatus(comment.getStatus());
        if (comment.getCreateTime() != null) {
            // 建议：使用 DateTimeFormatter 格式化，而非 toString()
            vo.setCreateTime(comment.getCreateTime().toString());
        }
        return vo;
    }
}