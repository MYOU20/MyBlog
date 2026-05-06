package com.blog.controller;

import com.blog.annotation.RequireAdmin;
import com.blog.common.Result;
import com.blog.common.ResultCode;
import com.blog.exception.BusinessException;
import com.blog.pojo.entity.Tag;
import com.blog.service.TagService;
import com.blog.util.SecurityUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tags")
@CrossOrigin
public class TagController {
    
    @Autowired
    private TagService tagService;
    
    /**
     * 获取标签列表（公开接口）
     */
    @GetMapping
    public Result<List<Tag>> getTags() {
        List<Tag> tags = tagService.list();
        return Result.success(tags);
    }
    
    /**
     * 创建标签（需要管理员权限）
     */
    @PostMapping
    @RequireAdmin
    public Result<Tag> createTag(@RequestBody Tag tag) {
        // 输入验证
        if (tag.getName() == null || tag.getName().trim().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "标签名称不能为空");
        }
        
        // 验证并清理标签名称
        tag.setName(SecurityUtil.validateAndSanitize(tag.getName().trim(), "标签名称", 50));
        
        tagService.save(tag);
        return Result.success("标签创建成功", tag);
    }
    
    /**
     * 更新标签（需要管理员权限）
     */
    @PutMapping("/{id}")
    @RequireAdmin
    public Result<Tag> updateTag(@PathVariable Long id, @RequestBody Tag tag) {
        // 验证ID参数
        SecurityUtil.validateId(id, "标签ID");

        Tag existing = tagService.getById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.TAG_NOT_FOUND, "标签不存在");
        }

        // 验证并清理标签名称
        if (tag.getName() != null && !tag.getName().trim().isEmpty()) {
            existing.setName(SecurityUtil.validateAndSanitize(tag.getName().trim(), "标签名称", 50));
        }
        if (tag.getColor() != null) {
            existing.setColor(tag.getColor());
        }

        tagService.updateById(existing);
        return Result.success("标签更新成功", existing);
    }

    /**
     * 删除标签（需要管理员权限）
     */
    @DeleteMapping("/{id}")
    @RequireAdmin
    public Result<Void> deleteTag(@PathVariable Long id) {
        // 验证ID参数
        SecurityUtil.validateId(id, "标签ID");
        
        Tag tag = tagService.getById(id);
        if (tag == null) {
            throw new BusinessException(ResultCode.TAG_NOT_FOUND, "标签不存在");
        }
        
        tagService.removeById(id);
        return Result.success();
    }
}

