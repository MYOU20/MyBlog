
package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.blog.pojo.entity.Article;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * MyBatis-Plus Article Mapper
 * <p>
 * 说明：
 * 1. 使用 @Param 注解是为了在 XML 中引用参数（如 #{status}）；
 * 2. 在 XML 中使用 ${ew.sqlSegment} 可拼接 LambdaQueryWrapper 生成的 WHERE 条件；
 * 3. "ew" 是 MyBatis-Plus 约定的 Wrapper 参数名，必须与 @Param("ew") 一致。
 */
@Mapper
public interface ArticleMapper extends BaseMapper<Article> {

    /**
     * 使用 LambdaQueryWrapper 进行分页查询（推荐方式）
     * <p>
     * 该方法允许在 Service 层构建复杂的动态查询条件，
     * 并通过 XML 中的 ${ew.sqlSegment} 拼接到 SQL 中。
     *
     * @param page    分页对象（包含当前页、每页大小等）
     * @param wrapper LambdaQueryWrapper 条件构造器
     * @return 分页结果
     */
    IPage<Article> selectArticlePageWithWrapper(
            Page<Article> page,
            @Param("ew") Wrapper<Article> wrapper
    );

    /**
     * 手动传参的分页查询（适用于简单条件或需自定义 SQL 逻辑）
     * <p>
     * 通过 @Param 显式传递 status、categoryId、tagId、keyword、startDate、endDate 到 XML。
     *
     * @param page        分页对象
     * @param status      文章状态（如 1=发布，0=草稿）
     * @param categoryId  分类 ID（可为 null）
     * @param tagId       标签 ID（可为 null）
     * @param keyword     搜索关键词（标题或内容模糊匹配）
     * @param startDate   开始日期（格式：YYYY-MM-DD，可为 null）
     * @param endDate     结束日期（格式：YYYY-MM-DD，可为 null）
     * @return 分页结果
     */
    IPage<Article> selectArticlePage(
            Page<Article> page,
            @Param("status") Integer status,
            @Param("categoryId") Long categoryId,
            @Param("tagId") Long tagId,
            @Param("keyword") String keyword,
            @Param("startDate") String startDate,
            @Param("endDate") String endDate
    );
}