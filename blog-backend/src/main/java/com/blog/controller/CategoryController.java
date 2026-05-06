package com.blog.controller;

import com.blog.annotation.RequireAuth;
import com.blog.common.Result;
import com.blog.common.ResultCode;
import com.blog.context.UserContext;
import com.blog.pojo.entity.Category;
import com.blog.exception.BusinessException;
import com.blog.service.CategoryService;
import com.blog.service.RoleService;
import com.blog.util.SecurityUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 分类控制器（用户端）
 */
@Slf4j
@RestController
@RequestMapping("/api/categories")
@CrossOrigin
public class CategoryController {
    
    @Autowired
    private CategoryService categoryService;
    
    @Autowired
    private RoleService roleService;
    
    /**
     * 获取分类列表（根据用户权限返回不同的分类）
     */
    @GetMapping
    public Result<List<Category>> getCategories() {
        Long userId = UserContext.getUserId();
        boolean isAdmin = userId != null && roleService.hasRole(userId, "ADMIN");
        boolean isAuthor = userId != null && roleService.hasRole(userId, "AUTHOR");
        
        List<Category> categories = categoryService.getAllCategories(userId, isAdmin, isAuthor);
        return Result.success(categories);
    }
    
    /**
     * 获取分类树（根据用户权限返回不同的分类树）
     */
    @GetMapping("/tree")
    public Result<List<Category>> getCategoryTree() {
        Long userId = UserContext.getUserId();
        boolean isAdmin = userId != null && roleService.hasRole(userId, "ADMIN");
        boolean isAuthor = userId != null && roleService.hasRole(userId, "AUTHOR");
        
        List<Category> categoryTree = categoryService.getCategoryTree(userId, isAdmin, isAuthor);
        return Result.success(categoryTree);
    }
    
    /**
     * 获取分类详情
     */
    @GetMapping("/{id}")
    public Result<Category> getCategory(@PathVariable Long id) {
        // 验证ID参数
        SecurityUtil.validateId(id, "分类ID");
        
        Category category = categoryService.getById(id);
        if (category == null) {
            throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND);
        }
        
        // 非管理员和非高级用户不能查看用户分类
        Long userId = UserContext.getUserId();
        boolean isAdmin = userId != null && roleService.hasRole(userId, "ADMIN");
        boolean isAuthor = userId != null && roleService.hasRole(userId, "AUTHOR");
        
        if (!isAdmin && !isAuthor && category.getOwnerId() != null) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权限查看该分类");
        }
        
        return Result.success(category);
    }
    
    /**
     * 创建分类（需要管理员或高级用户权限）
     */
    @PostMapping
    public Result<Category> createCategory(@RequestBody Category category) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
        }
        
        boolean isAdmin = roleService.hasRole(userId, "ADMIN");
        boolean isAuthor = roleService.hasRole(userId, "AUTHOR");
        
        if (!isAdmin && !isAuthor) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权限创建分类");
        }
        
        Category savedCategory = categoryService.createCategory(category, userId, isAdmin, isAuthor);
        return Result.success("分类创建成功", savedCategory);
    }
    
    /**
     * 更新分类
     */
    @PutMapping("/{id}")
    @RequireAuth
    public Result<Category> updateCategory(@PathVariable Long id, @RequestBody Category category) {
        // 验证ID参数
        SecurityUtil.validateId(id, "分类ID");
        
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
        }
        
        // 输入验证
        if (category.getName() != null) {
            category.setName(SecurityUtil.validateAndSanitize(category.getName().trim(), "分类名称", 50));
        }
        if (category.getDescription() != null && !category.getDescription().trim().isEmpty()) {
            category.setDescription(SecurityUtil.validateAndSanitize(category.getDescription().trim(), "分类描述", 500));
        }
        
        boolean isAdmin = roleService.hasRole(userId, "ADMIN");
        category.setId(id);
        
        categoryService.updateCategory(category, userId, isAdmin);
        return Result.success("分类更新成功", category);
    }
    
    /**
     * 删除分类
     */
    @DeleteMapping("/{id}")
    @RequireAuth
    public Result<Void> deleteCategory(@PathVariable Long id) {
        // 验证ID参数
        SecurityUtil.validateId(id, "分类ID");
        
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
        }
        
        boolean isAdmin = roleService.hasRole(userId, "ADMIN");
        categoryService.deleteCategory(id, userId, isAdmin);
        return Result.success();
    }
}
