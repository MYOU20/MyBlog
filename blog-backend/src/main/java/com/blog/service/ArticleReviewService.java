package com.blog.service;

/**
 * 文章审核服务接口
 */
public interface ArticleReviewService {
    /**
     * 审核通过文章
     * @param articleId 文章ID
     * @param reviewerId 审核人ID
     * @param comment 审核意见（可选）
     */
    void approveArticle(Long articleId, Long reviewerId, String comment);

    /**
     * 审核拒绝文章
     * @param articleId 文章ID
     * @param reviewerId 审核人ID
     * @param comment 审核意见
     */
    void rejectArticle(Long articleId, Long reviewerId, String comment);

    /**
     * 下架文章
     * @param articleId 文章ID
     * @param operatorId 操作人ID
     */
    void offlineArticle(Long articleId, Long operatorId);

    /**
     * 上架文章
     * @param articleId 文章ID
     * @param operatorId 操作人ID
     */
    void onlineArticle(Long articleId, Long operatorId);
}