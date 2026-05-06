package com.blog.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.blog.pojo.entity.Category;

import java.util.List;

/**
 * 分类服务接口
 */
public interface CategoryService extends IService<Category> {
    /**
     * 获取所有分类（根据用户权限返回不同的分类）
     * @param userId 用户ID
     * @param isAdmin 是否为管理员
     * @param isAuthor 是否为高级用户
     * @return 分类列表
     */
    List<Category> getAllCategories(Long userId, boolean isAdmin, boolean isAuthor);
    
    /**
     * 创建分类（根据用户权限创建系统分类或用户分类）
     * @param category 分类信息
     * @param userId 用户ID
     * @param isAdmin 是否为管理员
     * @param isAuthor 是否为高级用户
     * @return 创建的分类
     */
    Category createCategory(Category category, Long userId, boolean isAdmin, boolean isAuthor);
    
    /**
     * 更新分类（根据用户权限更新分类信息）
     * @param category 分类信息
     * @param userId 用户ID
     * @param isAdmin 是否为管理员
     * @return 是否更新成功
     */
    boolean updateCategory(Category category, Long userId, boolean isAdmin);
    
    /**
     * 删除分类（根据用户权限删除分类）
     * @param categoryId 分类ID
     * @param userId 用户ID
     * @param isAdmin 是否为管理员
     * @return 是否删除成功
     */
    boolean deleteCategory(Long categoryId, Long userId, boolean isAdmin);
    
    /**
     * 获取分类树（根据用户权限返回不同的分类树）
     * @param userId 用户ID
     * @param isAdmin 是否为管理员
     * @param isAuthor 是否为高级用户
     * @return 分类树
     */
    List<Category> getCategoryTree(Long userId, boolean isAdmin, boolean isAuthor);
}
