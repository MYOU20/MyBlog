
package com.blog.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.blog.pojo.entity.Article;

import java.util.Map;

/**
 * 文章服务接口
 */
public interface ArticleService extends IService<Article> {
    /**
     * 分页查询文章
     */
    IPage<Article> getArticlePage(Page<Article> page, Integer status, Long categoryId, Long tagId, String keyword, String startDate, String endDate);

    /**
     * 获取文章详情
     */
    Article getArticleDetail(Long id);

    /**
     * 增加浏览量
     */
    void incrementViewCount(Long id);

    /**
     * 创建文章（根据用户角色决定是否需要审核）
     * @param article 文章对象
     * @param userId 用户ID
     * @param isAuthor 是否为高级用户（高级用户无需审核）
     * @return 创建的文章
     */
    Article createArticle(Article article, Long userId, boolean isAuthor);

    /**
     * 更新文章（根据用户角色决定是否需要审核）
     * @param article 文章对象
     * @param userId 用户ID
     * @param isAuthor 是否为高级用户（高级用户无需审核）
     * @return 是否更新成功
     */
    boolean updateArticleWithReview(Article article, Long userId, boolean isAuthor);

    /**
     * 获取我的文章列表（支持状态、分类、关键词、日期范围筛选）
     * @param page 分页对象
     * @param userId 用户ID
     * @param status 文章状态（可选）
     * @param categoryId 分类ID（可选）
     * @param keyword 关键词（可选）
     * @param startDate 开始日期（可选）
     * @param endDate 结束日期（可选）
     * @return 文章列表
     */
    IPage<Article> getMyArticles(Page<Article> page, Long userId, Integer status, Long categoryId, String keyword, String startDate, String endDate);

    /**
     * 下线文章（只有作者可以下线自己的文章）
     * @param id 文章ID
     * @param userId 用户ID
     * @return 是否下线成功
     */
    boolean offlineArticle(Long id, Long userId);

    /**
     * 获取热门文章列表
     * @param page 分页对象
     * @param type 排序类型：view-按浏览量，like-按点赞数，comment-按评论数，hot-综合热度
     * @param days 时间范围（最近N天，0表示全部）
     * @return 热门文章列表
     */
    IPage<Article> getHotArticles(Page<Article> page, String type, Integer days);

    /**
     * 获取文章归档列表（按年月分组）
     * @return 归档列表，格式：{year: 2024, month: 12, count: 10, articles: [...]}
     */
    Map<String, Object> getArticleArchive();
}
