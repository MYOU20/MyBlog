package com.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.blog.common.ArticleStatus;
import com.blog.common.ResultCode;
import com.blog.exception.BusinessException;
import com.blog.mapper.ArticleMapper;
import com.blog.pojo.entity.Article;
import com.blog.service.ArticleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 文章服务实现
 */
@Slf4j
@Service
public class ArticleServiceImpl extends ServiceImpl<ArticleMapper, Article> implements ArticleService {

    @Override
    public IPage<Article> getArticlePage(Page<Article> page, Integer status, Long categoryId,
                                          Long tagId, String keyword, String startDate, String endDate) {
        return baseMapper.selectArticlePage(page, status, categoryId, tagId, keyword, startDate, endDate);
    }

    @Override
    public Article getArticleDetail(Long id) {
        Article article = getById(id);
        if (article == null || article.getStatus() == ArticleStatus.DELETED) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }
        return article;
    }

    @Override
    public void incrementViewCount(Long id) {
        Article article = getById(id);
        if (article != null) {
            article.setViewCount((article.getViewCount() == null ? 0 : article.getViewCount()) + 1);
            updateById(article);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Article createArticle(Article article, Long userId, boolean isAuthor) {
        article.setAuthorId(userId);
        article.setViewCount(0);
        article.setLikeCount(0);
        article.setCreateTime(LocalDateTime.now());
        article.setUpdateTime(LocalDateTime.now());

        if (isAuthor) {
            // 高级用户直接发布，无需审核
            if (article.getStatus() == null || article.getStatus() == ArticleStatus.PUBLISHED) {
                article.setStatus(ArticleStatus.PUBLISHED);
                article.setReviewStatus(0); // 无需审核
            }
        } else {
            // 普通用户发布需要审核
            if (article.getStatus() != null && article.getStatus() == ArticleStatus.PUBLISHED) {
                article.setStatus(ArticleStatus.PENDING);
                article.setReviewStatus(1); // 待审核
            }
        }

        if (article.getStatus() == null) {
            article.setStatus(ArticleStatus.DRAFT);
        }

        save(article);
        log.info("文章创建成功 - 文章ID: {}, 作者ID: {}, 状态: {}", article.getId(), userId, article.getStatus());
        return article;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateArticleWithReview(Article article, Long userId, boolean isAuthor) {
        Article existing = getById(article.getId());
        if (existing == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }

        // 验证所有权
        if (!existing.getAuthorId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权修改他人文章");
        }

        article.setUpdateTime(LocalDateTime.now());

        // 如果普通用户重新发布已拒绝的文章，需要重新审核
        if (!isAuthor && article.getStatus() != null
                && article.getStatus() == ArticleStatus.PUBLISHED
                && existing.getReviewStatus() != null
                && existing.getReviewStatus() == 3) {
            article.setStatus(ArticleStatus.PENDING);
            article.setReviewStatus(1);
        }

        return updateById(article);
    }

    @Override
    public IPage<Article> getMyArticles(Page<Article> page, Long userId, Integer status,
                                         Long categoryId, String keyword, String startDate, String endDate) {
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Article::getAuthorId, userId);
        wrapper.ne(Article::getStatus, ArticleStatus.DELETED);

        if (status != null) {
            wrapper.eq(Article::getStatus, status);
        }
        if (categoryId != null) {
            wrapper.eq(Article::getCategoryId, categoryId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Article::getTitle, keyword)
                    .or().like(Article::getSummary, keyword));
        }
        if (StringUtils.hasText(startDate)) {
            wrapper.ge(Article::getCreateTime, startDate + " 00:00:00");
        }
        if (StringUtils.hasText(endDate)) {
            wrapper.le(Article::getCreateTime, endDate + " 23:59:59");
        }
        wrapper.orderByDesc(Article::getCreateTime);

        return page(page, wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean offlineArticle(Long id, Long userId) {
        Article article = getById(id);
        if (article == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }
        if (!article.getAuthorId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作他人文章");
        }
        article.setStatus(ArticleStatus.OFFLINE);
        article.setUpdateTime(LocalDateTime.now());
        return updateById(article);
    }

    @Override
    public IPage<Article> getHotArticles(Page<Article> page, String type, Integer days) {
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Article::getStatus, ArticleStatus.PUBLISHED);

        if (days != null && days > 0) {
            LocalDateTime since = LocalDateTime.now().minusDays(days);
            wrapper.ge(Article::getCreateTime, since);
        }

        if ("view".equals(type)) {
            wrapper.orderByDesc(Article::getViewCount);
        } else if ("like".equals(type)) {
            wrapper.orderByDesc(Article::getLikeCount);
        } else {
            // 综合热度：浏览量 + 点赞数*5
            wrapper.orderByDesc(Article::getViewCount).orderByDesc(Article::getLikeCount);
        }

        return page(page, wrapper);
    }

    @Override
    public Map<String, Object> getArticleArchive() {
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Article::getStatus, ArticleStatus.PUBLISHED);
        wrapper.select(Article::getId, Article::getTitle, Article::getCreateTime);
        wrapper.orderByDesc(Article::getCreateTime);

        List<Article> articles = list(wrapper);

        // 按年月分组
        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (Article article : articles) {
            if (article.getCreateTime() == null) continue;
            String key = article.getCreateTime().getYear() + "-"
                    + String.format("%02d", article.getCreateTime().getMonthValue());
            grouped.computeIfAbsent(key, k -> new ArrayList<>());
            Map<String, Object> item = new HashMap<>();
            item.put("id", article.getId());
            item.put("title", article.getTitle());
            item.put("createTime", article.getCreateTime());
            grouped.get(key).add(item);
        }

        List<Map<String, Object>> archiveList = new ArrayList<>();
        for (Map.Entry<String, List<Map<String, Object>>> entry : grouped.entrySet()) {
            String[] parts = entry.getKey().split("-");
            Map<String, Object> archive = new LinkedHashMap<>();
            archive.put("year", Integer.parseInt(parts[0]));
            archive.put("month", Integer.parseInt(parts[1]));
            archive.put("count", entry.getValue().size());
            archive.put("articles", entry.getValue());
            archiveList.add(archive);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("total", articles.size());
        result.put("archives", archiveList);
        return result;
    }
}
