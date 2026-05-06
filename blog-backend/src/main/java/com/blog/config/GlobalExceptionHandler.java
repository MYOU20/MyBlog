package com.blog.config;

import com.blog.common.Result;
import com.blog.common.ResultCode;
import com.blog.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

import javax.servlet.http.HttpServletRequest;
import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import java.sql.SQLException;
import java.util.stream.Collectors;

/**
 * 全局异常处理器
 * 统一处理所有异常，返回统一的错误响应格式，避免直接暴露系统内部错误信息
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    
    /**
     * 处理业务异常
     */
    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.OK)
    public Result<Object> handleBusinessException(BusinessException e, HttpServletRequest request) {
        log.warn("业务异常 - URI: {}, 错误代码: {}, 错误消息: {}", 
                request.getRequestURI(), e.getCode(), e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }
    
    /**
     * 处理参数验证异常（@Valid 注解触发的异常）
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleValidationException(MethodArgumentNotValidException e, HttpServletRequest request) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));
        log.warn("参数验证失败 - URI: {}, 错误: {}", request.getRequestURI(), message);
        return Result.error(ResultCode.PARAM_VALIDATE_ERROR, message);
    }
    
    /**
     * 处理参数绑定异常（@Validated 注解触发的异常）
     */
    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleBindException(BindException e, HttpServletRequest request) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));
        log.warn("参数绑定失败 - URI: {}, 错误: {}", request.getRequestURI(), message);
        return Result.error(ResultCode.PARAM_BIND_ERROR, message);
    }
    
    /**
     * 处理约束违反异常（@Validated 注解在方法参数上触发的异常）
     */
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleConstraintViolationException(ConstraintViolationException e, HttpServletRequest request) {
        String message = e.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining(", "));
        log.warn("约束违反异常 - URI: {}, 错误: {}", request.getRequestURI(), message);
        return Result.error(ResultCode.PARAM_VALIDATE_ERROR, message);
    }
    
    /**
     * 处理缺少请求参数异常
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleMissingParameterException(MissingServletRequestParameterException e, HttpServletRequest request) {
        String message = "缺少必需参数: " + e.getParameterName();
        log.warn("缺少请求参数 - URI: {}, 错误: {}", request.getRequestURI(), message);
        return Result.error(ResultCode.BAD_REQUEST, message);
    }
    
    /**
     * 处理参数类型不匹配异常
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleTypeMismatchException(MethodArgumentTypeMismatchException e, HttpServletRequest request) {
        String message = "参数类型错误: " + e.getName() + " 应该是 " + e.getRequiredType().getSimpleName();
        log.warn("参数类型不匹配 - URI: {}, 错误: {}", request.getRequestURI(), message);
        return Result.error(ResultCode.BAD_REQUEST, message);
    }
    
    /**
     * 处理HTTP消息不可读异常（请求体格式错误，如JSON格式错误）
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleHttpMessageNotReadableException(HttpMessageNotReadableException e, HttpServletRequest request) {
        log.warn("HTTP消息不可读异常 - URI: {}, 错误: {}", request.getRequestURI(), e.getMessage());
        return Result.error(ResultCode.BAD_REQUEST, "请求体格式错误，请检查JSON格式");
    }
    
    /**
     * 处理HTTP请求方法不支持异常
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public Result<Object> handleMethodNotSupportedException(HttpRequestMethodNotSupportedException e, HttpServletRequest request) {
        log.warn("HTTP请求方法不支持 - URI: {}, 方法: {}", request.getRequestURI(), e.getMethod());
        return Result.error(ResultCode.METHOD_NOT_ALLOWED, "不支持的请求方法: " + e.getMethod());
    }
    
    /**
     * 处理404异常
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Result<Object> handleNoHandlerFoundException(NoHandlerFoundException e, HttpServletRequest request) {
        log.warn("未找到处理器 - URI: {}", request.getRequestURI());
        return Result.error(ResultCode.NOT_FOUND, "请求的资源不存在");
    }
    
    /**
     * 处理非法参数异常
     */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleIllegalArgumentException(IllegalArgumentException e, HttpServletRequest request) {
        log.warn("非法参数异常 - URI: {}, 错误: {}", request.getRequestURI(), e.getMessage());
        return Result.error(ResultCode.BAD_REQUEST, e.getMessage());
    }
    
    /**
     * 处理空指针异常
     */
    @ExceptionHandler(NullPointerException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Object> handleNullPointerException(NullPointerException e, HttpServletRequest request) {
        log.error("空指针异常 - URI: {}", request.getRequestURI(), e);
        return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "服务器内部错误，空指针异常");
    }
    
    /**
     * 处理数据访问异常（数据库相关异常）
     */
    @ExceptionHandler(DataAccessException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Object> handleDataAccessException(DataAccessException e, HttpServletRequest request) {
        log.error("数据访问异常 - URI: {}", request.getRequestURI(), e);
        // 如果是SQL异常，记录更详细的错误信息
        if (e.getCause() instanceof SQLException) {
            SQLException sqlException = (SQLException) e.getCause();
            log.error("SQL异常 - SQLState: {}, ErrorCode: {}", sqlException.getSQLState(), sqlException.getErrorCode());
        }
        return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "数据库访问异常，请稍后重试");
    }
    
    /**
     * 处理SQL异常
     */
    @ExceptionHandler(SQLException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Object> handleSQLException(SQLException e, HttpServletRequest request) {
        log.error("SQL异常 - URI: {}, SQLState: {}, ErrorCode: {}", 
                request.getRequestURI(), e.getSQLState(), e.getErrorCode(), e);
        return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "数据库访问异常，请稍后重试");
    }
    
    /**
     * 处理运行时异常
     */
    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Object> handleRuntimeException(RuntimeException e, HttpServletRequest request) {
        log.error("运行时异常 - URI: {}, 错误: {}", request.getRequestURI(), e.getMessage(), e);
        return Result.error(ResultCode.BUSINESS_ERROR, "系统运行时错误: " + e.getMessage());
    }
    
    /**
     * 处理所有其他异常（兜底处理，避免直接暴露系统内部错误信息）
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Object> handleException(Exception e, HttpServletRequest request) {
        log.error("未知异常 - URI: {}, 异常类型: {}, 异常消息: {}", 
                request.getRequestURI(), e.getClass().getName(), e.getMessage(), e);
        return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "系统发生未知错误，请联系管理员");
    }
}
