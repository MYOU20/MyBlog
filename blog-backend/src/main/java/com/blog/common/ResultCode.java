package com.blog.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 返回结果状态码枚举
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    // 成功
    SUCCESS(200, "操作成功！"),

    // 客户端错误 4xx
    BAD_REQUEST(400, "请求参数错误！"),
    UNAUTHORIZED(401, "未认证，请登录！"),
    FORBIDDEN(403, "权限不足！"),
    NOT_FOUND(404, "资源未找到！"),
    METHOD_NOT_ALLOWED(405, "请求方法不支持！"),
    CONFLICT(409, "资源冲突！"),

    // 业务异常 5xx
    BUSINESS_ERROR(500, "业务逻辑异常！"),
    USER_NOT_FOUND(501, "用户不存在！"),
    USER_DISABLED(502, "用户已被禁用！"),
    USER_PASSWORD_ERROR(503, "用户名或密码错误！"),
    ARTICLE_NOT_FOUND(504, "文章不存在！"),
    CATEGORY_NOT_FOUND(505, "分类不存在！"),
    TAG_NOT_FOUND(506, "标签不存在！"),
    COMMENT_NOT_FOUND(507, "评论不存在！"),
    PARENT_COMMENT_NOT_FOUND(508, "父级评论不存在！"),

    // 系统异常 5xx
    INTERNAL_SERVER_ERROR(500, "服务器内部错误！"),
    SERVICE_UNAVAILABLE(503, "服务暂时不可用！"),

    // 参数验证
    PARAM_VALIDATE_ERROR(400, "参数校验失败！"),
    PARAM_BIND_ERROR(400, "参数绑定失败！");

    private final Integer code;
    private final String message;
}







































