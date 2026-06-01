package com.itheima.exception;
import com.itheima.pojo.Result;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 0. 限流异常（最高优先级，返回HTTP 429）
    @ExceptionHandler(RateLimitException.class)
    public ResponseEntity<Result> handleRateLimitException(RateLimitException e, HttpServletRequest request) {
        log.warn("限流触发 ip:{} uri:{} retryAfter:{}s",
                request.getRemoteAddr(), request.getRequestURI(), e.getRetryAfterSeconds());
        return ResponseEntity
                .status(429)
                .header("Retry-After", String.valueOf(e.getRetryAfterSeconds()))
                .body(Result.error(e.getMessage()));
    }

    // 1. 优先处理自定义业务异常
    @ExceptionHandler(BusinessException.class)
    public Result handleBusinessException(BusinessException e) {
        return Result.error(e.getMessage());
    }

    // 2. 处理权限异常
    @ExceptionHandler(PermissionDeniedException.class)
    public Result handlePermissionDeniedException(PermissionDeniedException e) {
        log.warn("权限不足: {}", e.getMessage());
        return Result.error(e.getMessage());
    }

    // 3. 处理数据库异常
    @ExceptionHandler(DataAccessException.class)
    public Result handleDataAccessException(DataAccessException e) {
        return Result.error("数据库操作失败");
    }

    // 4. 处理参数校验异常
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result handleValidationException(MethodArgumentNotValidException e) {
        String errorMsg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        return Result.error("参数错误: " + errorMsg);
    }

    // 5. 兜底处理其他异常
    @ExceptionHandler(Exception.class)
    public Result handleException(Exception e) {
        log.error("服务异常: ", e);
        return Result.error("系统繁忙，请稍后重试");
    }
}
