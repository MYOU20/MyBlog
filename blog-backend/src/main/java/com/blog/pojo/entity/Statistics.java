package com.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;

@Data
@TableName("blog_statistics")
public class Statistics {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private LocalDate statDate;
    
    private String path;
    
    private Long pvCount;
    
    private Long uvCount;
}








