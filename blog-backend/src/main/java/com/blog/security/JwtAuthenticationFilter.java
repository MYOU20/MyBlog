package com.blog.security;

import com.alibaba.fastjson2.JSON;
import com.blog.common.Constants;
import com.blog.common.Result;
import com.blog.common.ResultCode;
import com.blog.context.UserContext;
import com.blog.service.TokenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * JWT认证过滤器
 * 1. 从请求头中提取token
 * 2. 验证token有效性（JWT签名 + Redis存储）
 * 3. 将用户信息设置到UserContext中
 * 4. 设置Spring Security的Authentication对象
 */
@Slf4j
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    
    @Autowired
    private TokenService tokenService;
    
    private static final AntPathMatcher pathMatcher = new AntPathMatcher();
    
    /**
     * 不需要token验证的路径（登录、注册等）
     * 这些路径在FilterInternal中会被直接放行，不会解析token，也不会设置UserContext
     * GET请求的公开路径，不需要认证token，但如果有token会解析并设置UserContext
     */
    private static final List<String> EXCLUDE_PATHS = Arrays.asList(
            "/api/auth/login",
            "/api/auth/register"
    );
    
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                    FilterChain filterChain) throws ServletException, IOException {
        
        String requestPath = request.getRequestURI();
        String method = request.getMethod();
        
        // 对于/uploads路径，添加详细日志
        if (requestPath.startsWith("/uploads/")) {
            log.info("========== JWT过滤器收到/uploads请求 ==========");
            log.info("请求路径: {}, 方法: {}, 完整URL: {}", requestPath, method, request.getRequestURL().toString());
        }
        
        // 检查是否是排除路径，如果是则直接放行（不验证token）
        if (shouldNotFilter(requestPath)) {
            if (requestPath.startsWith("/uploads/")) {
                log.info("JWT过滤器：跳过验证，直接放行: {} {}", method, requestPath);
            } else {
                log.debug("跳过JWT验证，直接放行: {} {}", method, requestPath);
            }
            filterChain.doFilter(request, response);
            return;
        }
        
        // 特殊处理：GET请求的公开路径，以及游客可写的 POST 路径（如发表评论）
        // 不强制要求 token，但如果有 token 会解析并设置 UserContext，便于业务侧识别已登录用户
        if (("GET".equals(method) && isPublicGetPath(requestPath))
                || isOptionalAuthPath(method, requestPath)) {
            String token = extractToken(request);
            if (StringUtils.hasText(token) && tokenService.validateToken(token)) {
                Long userId = tokenService.getUserIdFromToken(token);
                String username = tokenService.getUsernameFromToken(token);
                if (userId != null && username != null) {
                    UserContext.set(userId, username, token);
                    Authentication authentication = new UsernamePasswordAuthenticationToken(
                            username, null, Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
                    );
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }
            // 无论是否有token，都直接放行（因为这是公开路径，不需要认证）
            filterChain.doFilter(request, response);
            return;
        }
        
        // 其他请求需要验证token（如POST /api/articles/my 等需要认证的接口）
        try {
            // 从请求头中提取token
            String token = extractToken(request);
            
            if (!StringUtils.hasText(token)) {
                log.warn("请求头中缺少token - URI: {}, Method: {}", requestPath, method);
                handleError(response, ResultCode.UNAUTHORIZED, "未登录或token已过期");
                return;
            }
            
            // 验证token有效性（JWT签名验证 + Redis存储验证）
            if (!tokenService.validateToken(token)) {
                log.warn("Token验证失败 - URI: {}, Method: {}", requestPath, method);
                handleError(response, ResultCode.UNAUTHORIZED, "Token无效或已过期");
                return;
            }
            
            // 从token中提取用户信息
            Long userId = tokenService.getUserIdFromToken(token);
            String username = tokenService.getUsernameFromToken(token);
            
            if (userId == null || username == null) {
                log.warn("从token中提取用户信息失败 - URI: {}, Method: {}", requestPath, method);
                handleError(response, ResultCode.UNAUTHORIZED, "Token解析失败");
                return;
            }
            
            // 将用户信息设置到UserContext中（使用TransmittableThreadLocal）
            UserContext.set(userId, username, token);
            
            // 设置Spring Security的Authentication对象，以便在Controller中使用@RequireAuth等注解
            // 这样可以让Controller中的方法能够获取到Authentication对象，用于权限验证（如@RequireAdmin）
            Authentication authentication = new UsernamePasswordAuthenticationToken(
                    username, 
                    null, 
                    Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);
            
            log.debug("Token验证成功 - URI: {}, Method: {}, 用户ID: {}, 用户名: {}", 
                    requestPath, method, userId, username);
            
            filterChain.doFilter(request, response);
        } catch (Exception e) {
            log.error("Filter处理异常 - URI: {}, Method: {}", requestPath, method, e);
            handleError(response, ResultCode.INTERNAL_SERVER_ERROR, "服务器内部错误");
        }
    }
    
    /**
     * 判断是否是公开的GET请求路径（不需要认证token，但如果有token会解析并设置UserContext）
     * 这些路径在FilterInternal中会被特殊处理：如果有token会解析并设置UserContext，但不会要求必须有token
     */
    private boolean isPublicGetPath(String requestPath) {
        // GET请求的公开路径，不需要认证token，但如果有token会解析并设置UserContext
        return pathMatcher.match("/api/articles", requestPath) ||  // GET /api/articles - 文章列表
               (pathMatcher.match("/api/articles/*", requestPath) && 
                !requestPath.equals("/api/articles/my") && 
                !requestPath.startsWith("/api/articles/my/")) || // GET /api/articles/{id} - 文章详情（排除my）
               pathMatcher.match("/api/categories", requestPath) || // GET /api/categories - 分类列表
               pathMatcher.match("/api/tags", requestPath) ||      // GET /api/tags - 标签列表
               pathMatcher.match("/api/comments", requestPath) ||  // GET /api/comments - 评论列表
               pathMatcher.match("/api/comments/tree", requestPath) || // GET /api/comments/tree - 评论树
               pathMatcher.match("/api/statistics", requestPath);  // GET /api/statistics - 统计数据
    }
    
    /**
     * 游客也可访问的非 GET 接口：有 token 就解析身份，没 token 也放行。
     * 业务层会根据 UserContext 是否有用户走不同分支。
     */
    private boolean isOptionalAuthPath(String method, String requestPath) {
        // 评论发表：未登录用户填昵称即可留言
        if ("POST".equals(method) && pathMatcher.match("/api/comments", requestPath)) {
            return true;
        }
        return false;
    }

    /**
     * 判断是否不需要过滤（完全不需要token验证）
     */
    private boolean shouldNotFilter(String requestPath) {
        // 非 /api 路径（含根路径、健康检查、静态资源等）一律不走 token 校验
        // /api 与 /api/health 也属于公开路径，避免直接访问后端域名时被过滤器误拒
        if (requestPath == null
                || requestPath.equals("/")
                || requestPath.equals("/api")
                || requestPath.equals("/api/")
                || requestPath.equals("/api/health")
                || !requestPath.startsWith("/api/")) {
            log.debug("排除路径（非API或公开探活）: {}", requestPath);
            return true;
        }
        // 排除认证相关路径
        if (EXCLUDE_PATHS.stream().anyMatch(pattern -> pathMatcher.match(pattern, requestPath))) {
            log.debug("排除路径（认证相关）: {}", requestPath);
            return true;
        }
        // 排除静态资源路径（上传的文件）
        if (requestPath.startsWith("/uploads/")) {
            log.debug("排除路径（静态资源）: {}", requestPath);
            return true;
        }
        return false;
    }
    
    /**
     * 从请求头中提取token
     */
    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader(Constants.TOKEN_HEADER);
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith(Constants.TOKEN_PREFIX)) {
            return bearerToken.substring(Constants.TOKEN_PREFIX.length());
        }
        return null;
    }
    
    /**
     * 处理错误响应
     */
    private void handleError(HttpServletResponse response, ResultCode resultCode, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        
        Result<Object> result = Result.error(resultCode.getCode(), message);
        
        PrintWriter writer = response.getWriter();
        writer.write(JSON.toJSONString(result));
        writer.flush();
        writer.close();
    }
}
