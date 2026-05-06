package com.blog.config;

import com.blog.interceptor.PageViewInterceptor;
import com.blog.interceptor.TraceInterceptor;
import com.blog.interceptor.UserContextInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;

@Slf4j
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private PageViewInterceptor pageViewInterceptor;

    @Autowired
    private TraceInterceptor traceInterceptor;

    @Autowired
    private UserContextInterceptor userContextInterceptor;

    @Value("${file.upload.path:uploads}")
    private String uploadPath;

    @Value("${file.upload.url-prefix:/uploads}")
    private String urlPrefix;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 链路追踪拦截器
        registry.addInterceptor(traceInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/login", "/api/auth/register");

        // PV/UV 统计拦截器
        registry.addInterceptor(pageViewInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/**");

        // 用户上下文拦截器（最后执行，用于清理）
        registry.addInterceptor(userContextInterceptor)
                .addPathPatterns("/api/**");
    }

    /**
     * 配置静态资源访问（上传的文件）
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 配置上传文件的访问路径
        // 使用绝对路径，确保能正确访问
        String absolutePath = uploadPath;
        if (!absolutePath.startsWith("/") && !absolutePath.contains(":")) {
            // 相对路径，转换为绝对路径
            absolutePath = System.getProperty("user.dir") + File.separator + uploadPath;
        }
        // 确保路径使用正确的分隔符（Windows使用\，Linux使用/）
        absolutePath = absolutePath.replace("/", File.separator).replace("\\", File.separator);
        // 确保路径以分隔符结尾（Spring需要）
        if (!absolutePath.endsWith(File.separator)) {
            absolutePath = absolutePath + File.separator;
        }
        
        log.info("配置静态资源路径: URL前缀={}, 本地路径={}", urlPrefix, absolutePath);
        
        // 配置静态资源处理器
        // Spring会自动处理URL编码（如%E6%95%B4%E7%90%86 -> 整理）
        // file: 协议用于访问本地文件系统
        // Windows路径格式：file:/D:/path/ 或 file:///D:/path/
        String fileUrl;
        if (File.separator.equals("\\") && absolutePath.contains(":")) {
            // Windows路径：D:\path\ -> file:/D:/path/
            fileUrl = "file:/" + absolutePath.replace("\\", "/");
        } else {
            // Linux/Mac路径：/path/ -> file:/path/
            fileUrl = "file:" + absolutePath;
        }
        
        log.info("静态资源文件URL: {}", fileUrl);
        log.warn("注意：静态资源请求应该由StaticResourceController处理，而不是ResourceHandler");
        
        // 暂时禁用ResourceHandler，让Controller方法处理
        // registry.addResourceHandler(urlPrefix + "/**")
        //         .addResourceLocations(fileUrl)
        //         .setCachePeriod(3600); // 缓存1小时
    }

    // CORS 配置在 SecurityConfig 中统一处理
}