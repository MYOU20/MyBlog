package com.blog.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * 事务管理配置类
 * 
 * 使用@Transactional注解的注意事项：
 * 1. 方法必须是public - 私有方法不会生效
 * 2. 同一个类内部方法调用不会生效 - 需要通过AOP代理调用，如使用ApplicationContext获取代理对象
 * 3. 异常必须抛出 - 如果捕获了异常，事务不会回滚，需要在catch中手动回滚
 * 4. 异常类型必须匹配 - 默认只回滚RuntimeException和Error，需要回滚其他异常需要指定rollbackFor
 * 5. 数据库引擎必须支持 - InnoDB支持事务，MyISAM不支持事务
 * 6. 方法不能是final - 私有方法或final方法不会生效
 * 
 * 常见问题：
 * 1. 只读事务readOnly=true可以提高性能，但只能用于查询操作
 * 2. 嵌套事务需要使用REQUIRES_NEW传播级别
 * 3. 事务方法中调用其他事务方法，需要注意传播级别的设置
 */
@Configuration
@EnableTransactionManagement
public class TransactionConfig {
    
    // Spring Boot 2.x 默认已经启用了事务管理，无需额外配置
    // 如果需要自定义事务管理器，可以在这里配置
}
