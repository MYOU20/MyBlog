package com.blog.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.util.Arrays;

/**
 * 静态资源控制器
 * 专门处理 /uploads/** 路径的请求，支持URL编码的中文路径
 */
@Slf4j
@RestController
@CrossOrigin
public class StaticResourceController {

    @Value("${file.upload.path:uploads}")
    private String uploadPath;

    @Value("${file.upload.url-prefix:/uploads}")
    private String urlPrefix;

    // 构造函数，确认Controller被加载
    public StaticResourceController() {
        log.info("========== StaticResourceController初始化 ==========");
    }

    /**
     * 处理静态资源请求（处理URL编码的中文路径）
     */
    @RequestMapping(value = "/uploads/**", method = {org.springframework.web.bind.annotation.RequestMethod.GET})
    public ResponseEntity<Resource> getUploadedFile(HttpServletRequest request) {
        log.error("========== StaticResourceController被调用了 ==========");
        try {
            // 获取请求路径
            String requestPath = request.getRequestURI();
            String queryString = request.getQueryString();
            log.info("========== 静态资源请求开始 ==========");
            log.info("原始请求URI: {}", requestPath);
            log.info("查询字符串: {}", queryString);
            log.info("完整URL: {}?{}", requestPath, queryString != null ? queryString : "");
            
            // 移除context-path（如果有）
            String contextPath = request.getContextPath();
            log.info("Context Path: {}", contextPath);
            if (contextPath != null && !contextPath.isEmpty() && requestPath.startsWith(contextPath)) {
                requestPath = requestPath.substring(contextPath.length());
                log.info("移除Context Path后的路径: {}", requestPath);
            }
            
            // 从URL中提取相对路径
            if (requestPath.startsWith(urlPrefix + "/")) {
                String relativePath = requestPath.substring(urlPrefix.length() + 1);
                log.info("提取的相对路径(URL编码前): {}", relativePath);
                
                // URL解码（处理中文路径，如%E6%95%B4%E7%90%86 -> 整理）
                String decodedPath = relativePath;
                try {
                    decodedPath = java.net.URLDecoder.decode(relativePath, "UTF-8");
                    // 输出原始编码路径，避免控制台乱码
                    log.info("URL解码后的路径(原始编码): {}", relativePath);
                } catch (Exception e) {
                    log.warn("URL解码失败: " + relativePath, e);
                }
                
                // 处理Windows路径分隔符
                String fileSystemPath = decodedPath.replace("/", File.separator);
                // 输出原始编码路径，避免控制台乱码
                log.info("文件系统路径(原始编码): {}", relativePath.replace("/", File.separator));
                
                // 构建文件路径
                File file = new File(uploadPath, fileSystemPath);
                log.info("uploadPath配置: {}", uploadPath);
                // 输出文件路径（使用相对路径避免中文乱码）
                log.info("相对文件路径: {}", relativePath.replace("/", File.separator));
                log.info("文件是否存在: {}", file.exists());
                log.info("是否为文件: {}", file.isFile());
                
                if (file.exists() && file.isFile()) {
                    log.info("文件找到，准备返回");
                    Resource resource = new FileSystemResource(file);
                    
                    // 设置Content-Type
                    String contentType = "application/octet-stream";
                    String filename = file.getName().toLowerCase();
                    if (filename.endsWith(".png")) {
                        contentType = "image/png";
                    } else if (filename.endsWith(".jpg") || filename.endsWith(".jpeg")) {
                        contentType = "image/jpeg";
                    } else if (filename.endsWith(".gif")) {
                        contentType = "image/gif";
                    } else if (filename.endsWith(".webp")) {
                        contentType = "image/webp";
                    } else if (filename.endsWith(".bmp")) {
                        contentType = "image/bmp";
                    }
                    
                    log.info("返回文件，Content-Type: {}", contentType);
                    log.info("========== 静态资源请求成功 ==========");
                    return ResponseEntity.ok()
                            .contentType(MediaType.parseMediaType(contentType))
                            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.getName() + "\"")
                            .body(resource);
                } else {
                    log.error("========== 文件不存在 ==========");
                    log.error("相对路径(原始编码): {}", relativePath);
                    log.error("文件是否存在: {}", file.exists());
                    if (file.getParent() != null) {
                        File parentDir = new File(file.getParent());
                        log.error("父目录是否存在: {}", parentDir.exists());
                        if (parentDir.exists()) {
                            String[] files = parentDir.list();
                            if (files != null && files.length > 0) {
                                log.error("父目录文件数量: {}", files.length);
                                // 只输出前5个文件名，避免日志过长
                                int maxShow = Math.min(5, files.length);
                                for (int i = 0; i < maxShow; i++) {
                                    log.error("父目录文件[{}]: {}", i, files[i]);
                                }
                            } else {
                                log.error("父目录为空");
                            }
                        }
                    }
                    return ResponseEntity.notFound().build();
                }
            } else {
                log.error("========== 无效的请求路径 ==========");
                log.error("请求路径: {}, URL前缀: {}", requestPath, urlPrefix);
                return ResponseEntity.badRequest().build();
            }
        } catch (Exception e) {
            log.error("========== 处理静态资源请求异常 ==========", e);
            return ResponseEntity.status(500).build();
        }
    }
}

