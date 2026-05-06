package com.blog.controller.admin;

import com.blog.annotation.RequireAdmin;
import com.blog.common.Result;
import com.blog.pojo.entity.Category;
import com.blog.service.CategoryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 后台分类管理控制器
 * 提供分类的增删改查接口，仅限管理员访问。
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/categories")
@CrossOrigin
@RequireAdmin
public class AdminCategoryController {

    @Autowired
    private CategoryService categoryService;

    /**
     * 获取所有分类列表（包含层级结构）
     */
    @GetMapping
    public Result<List<Category>> getCategories() {
        List<Category> categories = categoryService.getAllCategories(null, true, false);
        return Result.success(categories);
    }

    /**
     * 根据 ID 获取单个分类详情
     */
    @GetMapping("/{id}")
    public Result<Category> getCategory(@PathVariable Long id) {
        Category category = categoryService.getById(id);
        return Result.success(category);
    }

    /**
     * 创建新分类
     */
    @PostMapping
    public Result<Category> createCategory(@RequestBody Category category) {
        Category savedCategory = categoryService.createCategory(category, null, true, false);
        return Result.success("分类创建成功", savedCategory);
    }

    /**
     * 更新分类信息
     */
    @PutMapping("/{id}")
    public Result<Category> updateCategory(@PathVariable Long id, @RequestBody Category category) {
        category.setId(id);
        categoryService.updateCategory(category, null, true);
        return Result.success("分类更新成功", category);
    }

    /**
     * 删除分类
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id, null, true);
        return Result.success();
    }
}