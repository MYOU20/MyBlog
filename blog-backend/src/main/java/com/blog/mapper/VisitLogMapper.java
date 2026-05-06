package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.pojo.entity.VisitLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;

@Mapper
public interface VisitLogMapper extends BaseMapper<VisitLog> {
    Long countDistinctUV(@Param("visitDate") LocalDate visitDate, @Param("path") String path);
    boolean existsVisit(@Param("visitDate") LocalDate visitDate, @Param("path") String path, @Param("ipAddress") String ipAddress);
}



















































