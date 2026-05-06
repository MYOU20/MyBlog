package com.blog.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.blog.pojo.entity.User;
import com.blog.pojo.vo.UserVO;

public interface UserService extends IService<User> {
    User findByUsername(String username);
    UserVO getUserInfo(Long userId);
}

