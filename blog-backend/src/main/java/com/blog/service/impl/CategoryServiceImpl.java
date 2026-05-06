package com.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.blog.common.ResultCode;
import com.blog.pojo.entity.Category;
import com.blog.exception.BusinessException;
import com.blog.mapper.CategoryMapper;
import com.blog.service.CategoryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 分类服务实现
 */
@Slf4j
@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    @Override
    public List<Category> getAllCategories(Long userId, boolean isAdmin, boolean isAuthor) {
        LambdaQueryWrapper<Category> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Category::getStatus, 1); // 只查询启用状态的分类

        if (isAdmin) {
            // 管理员可以看到所有分类（系统分类 + 用户分类）
            // 不需要额外过滤
        } else if (isAuthor) {
            // 高级用户可以看到系统分类 + 自己的分类
            queryWrapper.and(wrapper ->
                    wrapper.isNull(Category::getOwnerId)  // 系统分类
                            .or()
                            .eq(Category::getOwnerId, userId)  // 自己的分类
            );
        } else {
            // 普通用户只能看到系统分类
            queryWrapper.isNull(Category::getOwnerId);
        }

        queryWrapper.orderByAsc(Category::getSortOrder)
                .orderByDesc(Category::getCreateTime);

        return list(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Category createCategory(Category category, Long userId, boolean isAdmin, boolean isAuthor) {
        if (isAdmin) {
            // 管理员创建系统分类
            category.setOwnerId(null);
            category.setOwnerType("SYSTEM");
        } else if (isAuthor) {
            // 高级用户创建自己的分类
            category.setOwnerId(userId);
            category.setOwnerType("USER");
        } else {
            // 普通用户不能创建分类
            throw new BusinessException(ResultCode.FORBIDDEN, "普通用户无权创建分类");
        }

        if (category.getStatus() == null) {
            category.setStatus(1); // 默认启用
        }

        save(category);
        log.info("创建分类 - ID: {}, 名称: {}, 所有者ID: {}, 所有者类型: {}",
                category.getId(), category.getName(), category.getOwnerId(), category.getOwnerType());

        return category;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateCategory(Category category, Long userId, boolean isAdmin) {
        Category existCategory = getById(category.getId());
        if (existCategory == null) {
            throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND);
        }

        // 权限检查
        if (!isAdmin) {
            // 非管理员只能修改自己的分类
            if (existCategory.getOwnerId() == null || !existCategory.getOwnerId().equals(userId)) {
                throw new BusinessException(ResultCode.FORBIDDEN, "只能修改自己的分类");
            }
        }

        // 管理员不能将系统分类改为用户分类
        if (isAdmin && existCategory.getOwnerId() == null && category.getOwnerId() != null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "系统分类不能改为用户分类");
        }

        // 非管理员不能修改 ownerId 和 ownerType
        if (!isAdmin) {
            category.setOwnerId(existCategory.getOwnerId());
            category.setOwnerType(existCategory.getOwnerType());
        }

        boolean updated = updateById(category);
        if (updated) {
            log.info("更新分类 - ID: {}, 名称: {}", category.getId(), category.getName());
        }

        return updated;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteCategory(Long categoryId, Long userId, boolean isAdmin) {
        Category category = getById(categoryId);
        if (category == null) {
            throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND);
        }

        // 权限检查
        if (!isAdmin) {
            // 非管理员只能删除自己的分类
            if (category.getOwnerId() == null || !category.getOwnerId().equals(userId)) {
                throw new BusinessException(ResultCode.FORBIDDEN, "只能删除自己的分类");
            }
        }

        // TODO: 检查是否有文章使用该分类，如果有则不能删除

        boolean deleted = removeById(categoryId);
        if (deleted) {
            log.info("删除分类 - ID: {}, 名称: {}", categoryId, category.getName());
        }

        return deleted;
    }

    @Override
    public List<Category> getCategoryTree(Long userId, boolean isAdmin, boolean isAuthor) {
        // 获取所有分类
        List<Category> allCategories = getAllCategories(userId, isAdmin, isAuthor);

        // 构建分类树（返回扁平化的父子顺序列表，适用于前端线性展示）
        return buildCategoryTree(allCategories, null);
    }

    /**
     * 构建分类树（递归构建，返回按父子顺序排列的扁平列表）
     * 注意：此方法返回的是线性列表（父在前，子紧随），不是嵌套树结构。
     * 若需嵌套树（如 Category 包含 List<Category> children），需使用 VO 并在前端处理。
     */
    private List<Category> buildCategoryTree(List<Category> allCategories, Long parentId) {
        List<Category> result = new ArrayList<>();

        for (Category category : allCategories) {
            Long catParentId = category.getParentId();
            if ((parentId == null && catParentId == null) ||
                    (parentId != null && parentId.equals(catParentId))) {

                result.add(category);

                // 递归获取子分类并追加到当前列表
                List<Category> children = buildCategoryTree(allCategories, category.getId());
                result.addAll(children);
            }
        }

        return result;
    }
}