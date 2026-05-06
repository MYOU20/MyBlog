package com.blog.controller;

import com.blog.common.Result;
import com.blog.common.ResultCode;
import com.blog.context.UserContext;
import com.blog.pojo.dto.LoginDTO;
import com.blog.pojo.entity.User;
import com.blog.exception.BusinessException;
import com.blog.service.TokenService;
import com.blog.service.UserService;
import com.blog.service.impl.UserServiceImpl;
import com.blog.pojo.vo.UserVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*", maxAge = 3600)
public class AuthController {
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private UserServiceImpl userServiceImpl;
    
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @Autowired
    private TokenService tokenService;
    
    @PostMapping("/login")
    public Result<Object> login(@Valid @RequestBody LoginDTO loginDTO) {
        log.info("用户登录请求 - 用户名: {}", loginDTO.getUsername());
        
        // 验证用户名和密码，通过UserService验证
        User user = userServiceImpl.validateLogin(loginDTO.getUsername(), loginDTO.getPassword(), passwordEncoder);
        
        // 生成JWT Token并存储到Redis，使用tokenService生成并存储token
        String token = tokenService.generateAndStoreToken(user.getId(), user.getUsername());
        UserVO userVO = userService.getUserInfo(user.getId());
        
        log.info("登录成功 - 用户名: {}", loginDTO.getUsername());
        return Result.success("登录成功", new LoginResponse(token, userVO));
    }
    
    @PostMapping("/logout")
    public Result<Void> logout() {
        String token = UserContext.getToken();
        if (token != null) {
            tokenService.deleteToken(token);
            log.info("用户退出登录 - 用户ID: {}", UserContext.getUserId());
        }
        return Result.success();
    }
    
    @GetMapping("/info")
    public Result<UserVO> getInfo() {
        // 从UserContext获取用户ID，这个值由JwtAuthenticationFilter设置
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        
        UserVO userVO = userService.getUserInfo(userId);
        return Result.success(userVO);
    }
    
    private static class LoginResponse {
        private String token;
        private UserVO user;
        
        public LoginResponse(String token, UserVO user) {
            this.token = token;
            this.user = user;
        }
        
        public String getToken() {
            return token;
        }
        
        public UserVO getUser() {
            return user;
        }
    }
}
