package com.blog.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.blog.common.ResultCode;
import com.blog.pojo.entity.User;
import com.blog.exception.BusinessException;
import com.blog.mapper.UserMapper;
import com.blog.service.UserService;
import com.blog.pojo.vo.UserVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
    
    @Override
    public User findByUsername(String username) {
        return lambdaQuery().eq(User::getUsername, username).one();
    }
    
    @Override
    public UserVO getUserInfo(Long userId) {
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }
    
    /**
     * 验证用户名和密码
     * @param username 用户名
     * @param password 密码
     * @param passwordEncoder 密码编码器
     * @return 用户对象
     * @throws BusinessException 如果用户名或密码错误，或者用户被禁用，则抛出异常
     */
    public User validateLogin(String username, String password, org.springframework.security.crypto.password.PasswordEncoder passwordEncoder) {
        User user = findByUsername(username);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_PASSWORD_ERROR);
        }
        
        // 验证密码是否匹配，使用BCrypt进行验证
        // 注意：使用passwordEncoder.matches(原始密码, 数据库中的密码)进行验证
        String dbPassword = user.getPassword();
        
        // 检查密码格式是否正确，BCrypt哈希值长度为60字符
        if (dbPassword == null || dbPassword.length() != 60) {
            log.error("密码格式不正确 - 用户名: {}, 密码长度: {}", username, dbPassword != null ? dbPassword.length() : 0);
            throw new BusinessException(ResultCode.USER_PASSWORD_ERROR, "密码格式不正确，请联系管理员");
        }
        
        // 验证密码格式是否为BCrypt格式（$2a$、$2b$、$2y$开头）
        if (!dbPassword.startsWith("$2a$") && !dbPassword.startsWith("$2b$") && !dbPassword.startsWith("$2y$")) {
            log.error("密码格式不正确 - 用户名: {}, 密码前缀: {}", username, dbPassword.substring(0, Math.min(7, dbPassword.length())));
            throw new BusinessException(ResultCode.USER_PASSWORD_ERROR, "密码格式不正确，请联系管理员");
        }
        
        // 验证密码是否匹配
        boolean passwordMatches = passwordEncoder.matches(password, dbPassword);
        log.debug("密码验证结果 - 用户名: {}, 验证是否匹配: {}", username, passwordMatches);
        
        if (!passwordMatches) {
            throw new BusinessException(ResultCode.USER_PASSWORD_ERROR);
        }
        
        if (user.getStatus() == 0) {
            throw new BusinessException(ResultCode.USER_DISABLED);
        }
        
        return user;
    }
}
