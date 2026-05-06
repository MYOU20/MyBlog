package com.blog.util;

import com.blog.common.ResultCode;
import com.blog.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.util.regex.Pattern;

/**
 * 安全工具类
 * 用于输入验证、XSS防护等
 *
 * 注意：不再进行 SQL 关键字检查，因为真正的 SQL 注入防护应由参数化查询（如 MyBatis #{}）保证。
 * 技术博客允许用户输入 SQL、JavaScript 等示例代码，因此仅对 HTML 危险标签进行清理。
 */
@Slf4j
public class SecurityUtil {

    // XSS危险模式（用于日志记录，不用于拦截）
    private static final String[] XSS_PATTERNS_FOR_LOG = {
            "<script", "</script", "javascript:", "onerror=", "onload=", "onclick=",
            "onmouseover=", "onfocus=", "onblur=", "<iframe", "<object", "<embed",
            "eval(", "expression(", "vbscript:", "data:text/html"
    };

    /**
     * 验证并清理用户输入（主要防止XSS，不限制SQL关键字）
     *
     * @param input      用户输入
     * @param fieldName  字段名称（用于错误提示）
     * @param maxLength  最大长度
     * @return 清理后的字符串
     */
    public static String validateAndSanitize(String input, String fieldName, int maxLength) {
        if (input == null) {
            return null;
        }

        // 检查长度
        if (input.length() > maxLength) {
            log.warn("输入长度超限: field={}, length={}, maxLength={}", fieldName, input.length(), maxLength);
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    String.format("%s长度不能超过%d个字符", fieldName, maxLength));
        }

        // 可选：记录可疑XSS模式（仅日志，不拦截）
        String lowerInput = input.toLowerCase();
        for (String pattern : XSS_PATTERNS_FOR_LOG) {
            if (lowerInput.contains(pattern.toLowerCase())) {
                log.info("检测到可能的XSS内容（已清理）: field={}, pattern={}", fieldName, pattern);
                break; // 只记录一次
            }
        }

        // 清理HTML中的危险内容
        return sanitizeHtml(input);
    }

    /**
     * 验证评论内容
     */
    public static String validateCommentContent(String content) {
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评论内容不能为空");
        }
        return validateAndSanitize(content.trim(), "评论内容", 5000);
    }

    /**
     * 验证昵称（仅允许中文、英文、数字、下划线、连字符）
     */
    public static String validateNickname(String nickname) {
        if (!StringUtils.hasText(nickname)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "昵称不能为空");
        }
        String sanitized = validateAndSanitize(nickname.trim(), "昵称", 50);
        if (!Pattern.matches("^[\\u4e00-\\u9fa5a-zA-Z0-9_-]+$", sanitized)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "昵称只能包含中文、英文、数字、下划线和连字符");
        }
        return sanitized;
    }

    /**
     * 验证邮箱格式
     */
    public static String validateEmail(String email) {
        if (email == null || email.isEmpty()) {
            return null; // 邮箱可选
        }
        email = email.trim();
        if (email.length() > 100) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "邮箱长度不能超过100个字符");
        }
        if (!Pattern.matches("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$", email)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "邮箱格式不正确");
        }
        return email;
    }

    /**
     * 验证文章标题
     */
    public static String validateArticleTitle(String title) {
        if (!StringUtils.hasText(title)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文章标题不能为空");
        }
        return validateAndSanitize(title.trim(), "文章标题", 200);
    }

    /**
     * 验证文章内容（允许技术关键词，仅做XSS清理）
     */
    public static String validateArticleContent(String content) {
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文章内容不能为空");
        }
        // 文章内容最大100000字符（支持长篇Markdown）
        return validateAndSanitize(content.trim(), "文章内容", 100000);
    }

    /**
     * 清理HTML标签，移除危险脚本和事件处理器
     *
     * 注意：此方法不会移除普通文本中的 "select"、"script" 等单词，
     *       仅处理实际的HTML标签和属性。
     */
    private static String sanitizeHtml(String input) {
        if (input == null) {
            return null;
        }

        String result = input;

        // 移除 <script> 标签及其内容
        result = Pattern.compile("<script[^>]*>.*?</script>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL)
                .matcher(result).replaceAll("");

        // 移除 <iframe> 标签及其内容
        result = Pattern.compile("<iframe[^>]*>.*?</iframe>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL)
                .matcher(result).replaceAll("");

        // 移除 <object> 标签及其内容
        result = Pattern.compile("<object[^>]*>.*?</object>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL)
                .matcher(result).replaceAll("");

        // 移除 <embed> 标签
        result = Pattern.compile("<embed[^>]*>", Pattern.CASE_INSENSITIVE)
                .matcher(result).replaceAll("");

        // 移除所有 onXXX 事件属性（如 onclick, onload）
        result = Pattern.compile("\\s+on\\w+\\s*=", Pattern.CASE_INSENSITIVE)
                .matcher(result).replaceAll(" ");

        // 可选：移除 javascript:、vbscript: 等危险协议（在 href/src 中）
        result = Pattern.compile("javascript:", Pattern.CASE_INSENSITIVE).matcher(result).replaceAll("invalid:");
        result = Pattern.compile("vbscript:", Pattern.CASE_INSENSITIVE).matcher(result).replaceAll("invalid:");

        return result.trim();
    }

    /**
     * 验证ID参数（Long类型）
     */
    public static Long validateId(Long id, String fieldName) {
        if (id == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, fieldName + "不能为空");
        }
        if (id <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, fieldName + "必须大于0");
        }
        return id;
    }

    /**
     * 验证ID参数（String转Long）
     */
    public static Long validateId(String idStr, String fieldName) {
        if (idStr == null || idStr.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, fieldName + "不能为空");
        }
        try {
            Long id = Long.parseLong(idStr);
            return validateId(id, fieldName);
        } catch (NumberFormatException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, fieldName + "格式不正确");
        }
    }
}


















