package com.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("blog_visit_log")
public class VisitLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private LocalDate visitDate;
    
    private String path;
    
    private String ipAddress;
    
    private String userAgent;
    
    private LocalDateTime createTime;
}








