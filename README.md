# 个人博客系统

一个基于 Spring Boot + Vue.js 的现代化个人博客系统，支持管理端和用户端分离，包含完整的认证授权、文章管理、评论系统、PV/UV统计等功能。

## 🎯 项目特点

- ✅ **前后端分离**：管理端和用户端完全分离
- ✅ **统一异常处理**：全局异常处理器，统一响应格式
- ✅ **JWT认证**：基于Redis的Token存储和验证
- ✅ **权限控制**：基于AOP的权限注解（@RequireAdmin, @RequireAuth）
- ✅ **线程上下文**：使用TransmittableThreadLocal存储用户信息（支持异步场景）
- ✅ **PV/UV统计**：基于Redis的实时统计，定时同步到数据库
- ✅ **多级缓存**：Redis + Guava本地缓存
- ✅ **全链路追踪**：基于MDC的请求追踪

## 📁 项目结构

```
myblog/
├── blog-backend/          # 后端服务（Spring Boot）
│   ├── src/main/java/com/blog/
│   │   ├── annotation/    # 自定义注解（权限控制）
│   │   ├── aspect/        # AOP切面
│   │   ├── cache/         # 缓存服务
│   │   ├── common/        # 公共类（Result, ResultCode）
│   │   ├── config/        # 配置类
│   │   ├── context/       # 用户上下文（TransmittableThreadLocal）
│   │   ├── controller/    # 控制器
│   │   │   ├── admin/     # 管理端控制器
│   │   │   └── ...        # 用户端控制器
│   │   ├── exception/     # 自定义异常
│   │   ├── interceptor/   # 拦截器
│   │   ├── mapper/        # MyBatis Mapper
│   │   ├── security/      # 安全配置（JWT Filter）
│   │   ├── service/       # 业务服务
│   │   └── util/          # 工具类
│   └── src/main/resources/
│       ├── db/            # 数据库脚本
│       └── mapper/        # MyBatis XML
├── blog-frontend/         # 用户端前端（Vue.js）
└── blog-admin-frontend/   # 管理端前端（Vue.js）
```

## 🚀 快速开始

### 环境要求

- JDK 1.8+
- Maven 3.6+
- MySQL 5.7+
- Redis 5.0+
- Node.js 14+

### 数据库初始化

1. 创建数据库：
```sql
CREATE DATABASE IF NOT EXISTS myou_blog DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

2. 执行初始化脚本：
```bash
# 执行表结构脚本
mysql -u root -p myou_blog < blog-backend/src/main/resources/db/schema.sql

# 执行初始数据脚本
mysql -u root -p myou_blog < blog-backend/src/main/resources/db/init_data.sql
```

### 默认账号

| 角色 | 用户名 | 密码 | 说明 |
|------|--------|------|------|
| 管理员 | admin | admin123 | 管理员账号，拥有所有权限 |
| 博客用户 | blogger | user123 | 普通用户账号 |

### 配置说明

修改 `blog-backend/src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/myou_blog?...
    username: root
    password: your_password
  redis:
    host: localhost
    port: 6379
    password: # 如果有密码
```

### 启动后端

```bash
cd blog-backend
mvn clean install
mvn spring-boot:run
```

后端服务运行在：`http://localhost:8081`

### 启动前端

```bash
# 用户端
cd blog-frontend
npm install
npm run dev

# 管理端
cd blog-admin-frontend
npm install
npm run dev
```

## 🔐 认证授权

### Token机制

1. **Token生成**：登录成功后，系统生成JWT Token并存储到Redis
   - Redis Key格式：`token:{token}` -> `{userId}:{username}`
   - Redis Key格式：`user:token:{userId}` -> `{token}`（用于快速查找）

2. **Token验证**：
   - JWT签名验证
   - Redis存在性验证
   - 用户信息一致性验证

3. **Token存储**：使用TransmittableThreadLocal存储当前请求的用户信息
   - 为什么不用ThreadLocal？因为ThreadLocal在异步场景下无法传递上下文
   - TransmittableThreadLocal支持在线程池、异步任务中传递上下文

### 权限注解

- `@RequireAuth`：需要登录
- `@RequireAdmin`：需要管理员权限

使用示例：
```java
@RestController
@RequestMapping("/api/admin/articles")
@RequireAdmin  // 类级别注解，所有方法都需要管理员权限
public class AdminArticleController {
    
    @PostMapping
    public Result<Article> createArticle(@RequestBody Article article) {
        // 只有管理员可以访问
    }
}
```

## 📊 统一响应格式

所有API统一返回格式：

```json
{
    "code": 200,
    "message": "操作成功",
    "data": {
        // 响应数据
    }
}
```

### 响应状态码

| Code | 说明 |
|------|------|
| 200 | 成功 |
| 400 | 请求参数错误 |
| 401 | 未授权，请先登录 |
| 403 | 无权限访问 |
| 404 | 资源不存在 |
| 500 | 服务器内部错误 |
| 501-508 | 业务错误码（用户不存在、文章不存在等） |

## 📈 PV/UV统计

### 统计策略

1. **实时统计**：使用Redis存储实时数据
   - PV：使用Redis计数器（INCR）
   - UV：使用Redis Set存储IP（自动去重）

2. **持久化**：定时任务每小时同步Redis数据到数据库

3. **数据结构**：
   - Redis Key格式：`pv:{date}:{path}` -> 计数
   - Redis Key格式：`uv:{date}:{path}` -> Set(IP列表)

### 统计接口

- 用户端：`GET /api/statistics` - 获取统计数据（公开）
- 管理端：`GET /api/admin/statistics/today` - 获取今日统计（需管理员权限）

## 🛠 技术栈

### 后端

- **Spring Boot 2.6.13**：核心框架
- **Spring Security**：安全框架
- **MyBatis Plus 3.5.2**：ORM框架
- **Redis**：缓存和Token存储
- **Guava Cache**：本地缓存
- **JWT (jjwt 0.11.5)**：Token生成
- **TransmittableThreadLocal**：线程上下文传递
- **Lombok**：简化代码

### 前端（待完善）

- **Vue.js 3**：前端框架
- **Element Plus / Ant Design Vue**：UI组件库
- **Axios**：HTTP客户端
- **Vue Router**：路由管理
- **Pinia / Vuex**：状态管理

## 📝 异常处理

### 全局异常处理器

`GlobalExceptionHandler` 统一处理以下异常：

- `BusinessException`：业务异常
- `MethodArgumentNotValidException`：参数验证异常
- `BindException`：参数绑定异常
- `ConstraintViolationException`：约束违反异常
- `NullPointerException`：空指针异常
- `DataAccessException`：数据库访问异常
- `SQLException`：SQL异常
- `RuntimeException`：运行时异常
- `Exception`：其他异常（兜底）

### 自定义异常

```java
// 抛出业务异常
throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
throw new BusinessException(ResultCode.USER_NOT_FOUND, "用户不存在");
```

## 🔧 核心功能

### 1. 用户认证

- JWT Token认证
- Redis Token存储和验证
- 密码BCrypt加密
- 用户上下文存储（TransmittableThreadLocal）

### 2. 文章管理

- 文章CRUD操作
- 分类管理
- 标签管理
- 文章置顶
- 浏览量统计

### 3. 评论系统

- 多级评论（支持三级评论）
- 评论树形结构
- 评论审核机制

### 4. 权限控制

- 基于AOP的权限注解
- 管理端和用户端分离
- 角色权限管理（管理员/普通用户）

### 5. 统计系统

- 实时PV/UV统计（Redis）
- 数据持久化（MySQL）
- 按日期、路径统计

## ⚠️ 重要注意事项

### 1. TransmittableThreadLocal vs ThreadLocal

**为什么使用TransmittableThreadLocal？**

- `ThreadLocal`：在线程切换时无法传递上下文（如异步任务、线程池）
- `TransmittableThreadLocal`：支持在线程池、异步任务中传递上下文
- 本系统使用了`@Async`异步注解，需要跨线程传递用户信息

**使用场景**：
```java
// 在Filter中设置
UserContext.set(userId, username, token);

// 在Controller中获取
Long userId = UserContext.getUserId();

// 在Service中使用（包括异步方法）
@Async
public void asyncMethod() {
    Long userId = UserContext.getUserId(); // 可以正常获取
}

// 在Interceptor中清理
UserContext.clear();
```

### 2. Token验证流程

1. **Filter层**（JwtAuthenticationFilter）：
   - 提取Token
   - 验证Token（JWT + Redis）
   - 设置UserContext

2. **AOP层**（AuthorizationAspect）：
   - 检查用户登录状态
   - 检查管理员权限

3. **Controller层**：
   - 从UserContext获取用户信息
   - 执行业务逻辑

### 3. Redis Token存储结构

```
token:{jwt_token} -> {userId}:{username}  (过期时间：24小时)
user:token:{userId} -> {jwt_token}  (过期时间：24小时)
```

### 4. PV/UV统计存储

**Redis存储（实时）**：
```
pv:2024-02-20:site -> 1234
uv:2024-02-20:site -> Set("192.168.1.1", "192.168.1.2", ...)
```

**MySQL存储（持久化）**：
```sql
blog_statistics表：
- stat_date: 统计日期
- path: 路径（NULL表示全站）
- pv_count: PV数
- uv_count: UV数
```

### 5. 管理端和用户端分离

**路径规则**：
- 用户端：`/api/articles`, `/api/categories`, `/api/tags`, `/api/comments`
- 管理端：`/api/admin/**`（需要管理员权限）

**权限控制**：
- 用户端公开接口：不需要Token
- 用户端私有接口：需要`@RequireAuth`注解
- 管理端接口：需要`@RequireAdmin`注解

## 🔍 常见问题

### Q1: Token验证失败

**原因**：
1. Token过期
2. Token在Redis中不存在（可能被删除或未生成）
3. Token签名验证失败

**解决**：
- 检查Redis中是否存在Token
- 检查Token是否过期
- 重新登录获取新Token

### Q2: 用户上下文丢失

**原因**：
- 在异步方法中使用ThreadLocal而不是TransmittableThreadLocal

**解决**：
- 使用`UserContext`（基于TransmittableThreadLocal）
- 确保在请求结束后清理上下文（UserContextInterceptor）

### Q3: PV/UV统计不准确

**原因**：
- Redis数据未同步到数据库
- 定时任务未执行

**解决**：
- 检查定时任务是否开启（`@EnableScheduling`）
- 手动调用`syncToDatabase()`方法

## 📚 API文档

### 用户端API

#### 认证接口
- `POST /api/auth/login` - 登录
- `POST /api/auth/logout` - 退出登录
- `GET /api/auth/info` - 获取当前用户信息

#### 文章接口
- `GET /api/articles` - 获取文章列表
- `GET /api/articles/{id}` - 获取文章详情
- `POST /api/articles` - 创建文章（需登录）
- `PUT /api/articles/{id}` - 更新文章（需登录）
- `DELETE /api/articles/{id}` - 删除文章（需登录）

#### 统计接口
- `GET /api/statistics` - 获取统计数据

### 管理端API

#### 文章管理
- `GET /api/admin/articles` - 获取文章列表（需管理员权限）
- `POST /api/admin/articles` - 创建文章（需管理员权限）
- `PUT /api/admin/articles/{id}` - 更新文章（需管理员权限）
- `DELETE /api/admin/articles/{id}` - 删除文章（需管理员权限）

#### 统计管理
- `GET /api/admin/statistics/today` - 获取今日统计（需管理员权限）
- `GET /api/admin/statistics/date/{date}` - 获取指定日期统计（需管理员权限）

## 🎨 前端开发指南

### 异常处理

```javascript
// request.js
axios.interceptors.response.use(
  response => {
    const res = response.data
    if (res.code !== 200) {
      // 处理业务错误
      if (res.code === 401) {
        // 未登录，跳转到登录页
        router.push('/login')
      } else if (res.code === 403) {
        // 无权限
        Message.error('无权限访问')
      } else {
        // 其他错误
        Message.error(res.message || '请求失败')
      }
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    return res
  },
  error => {
    // 处理HTTP错误
    Message.error(error.message || '网络错误')
    return Promise.reject(error)
  }
)
```

### 用户端界面建议

- 参考开源博客主题：Hexo、Jekyll、Hugo等
- 使用现代化的UI库：Element Plus、Ant Design Vue、Naive UI
- 响应式设计，支持移动端
- 暗色主题支持

### 管理端界面建议

- 使用成熟的后台管理模板：Vue Admin、Ant Design Pro
- 图表展示：ECharts、Chart.js
- 数据表格：支持排序、筛选、分页

## 📄 许可证

MIT License

## 👨‍💻 作者

个人博客项目

## 🙏 致谢

感谢以下开源项目：
- Spring Boot
- MyBatis Plus
- Vue.js
- Redis
- 以及其他所有依赖的开源项目
