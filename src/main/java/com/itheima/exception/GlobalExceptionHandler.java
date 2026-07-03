package com.itheima.exception;

import com.itheima.pojo.Result;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.exceptions.PersistenceException;
import org.mybatis.spring.MyBatisSystemException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.transaction.TransactionException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.sql.SQLException;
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

    // 1. 自定义业务异常 — 用户可读的消息直接返回
    @ExceptionHandler(BusinessException.class)
    public Result handleBusinessException(BusinessException e) {
        log.warn("业务异常: {}", e.getMessage());
        return Result.error(e.getMessage());
    }

    // 2. 权限异常
    @ExceptionHandler(PermissionDeniedException.class)
    public Result handlePermissionDeniedException(PermissionDeniedException e) {
        log.warn("权限不足: {}", e.getMessage());
        return Result.error(e.getMessage());
    }

    // 3. 数据库层异常 — 绝不泄露原始SQL/表结构
    @ExceptionHandler({DataAccessException.class, PersistenceException.class,
            MyBatisSystemException.class, SQLException.class, TransactionException.class})
    public Result handleDataAccessException(Exception e) {
        log.error("数据库异常", e);
        return Result.error("数据库操作失败，请联系管理员");
    }

    // 3.1 唯一键冲突（可返回模糊的冲突提示）
    @ExceptionHandler(DuplicateKeyException.class)
    public Result handleDuplicateKeyException(DuplicateKeyException e) {
        log.warn("唯一键冲突", e);
        String msg = e.getMessage();
        if (msg != null && msg.contains("'")) {
            msg = "数据已存在，请勿重复操作";
        } else {
            msg = "数据冲突，请检查后重试";
        }
        return Result.error(msg);
    }

    // 3.2 SQL语法错误（通常是开发期间SQL写错了）
    @ExceptionHandler(BadSqlGrammarException.class)
    public Result handleBadSqlGrammarException(BadSqlGrammarException e) {
        log.error("SQL语法错误", e);
        return Result.error("数据库操作失败，请联系管理员");
    }

    // 3.3 数据完整性约束冲突
    @ExceptionHandler(DataIntegrityViolationException.class)
    public Result handleDataIntegrityViolationException(DataIntegrityViolationException e) {
        log.error("数据完整性约束冲突", e);
        return Result.error("数据操作失败，可能与其他数据冲突");
    }

    // 4. 参数校验异常
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result handleValidationException(MethodArgumentNotValidException e) {
        String errorMsg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        return Result.error("参数错误: " + errorMsg);
    }

    // 4.1 缺少请求参数
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Result handleMissingParamException(MissingServletRequestParameterException e) {
        log.warn("缺少请求参数: {}", e.getMessage());
        return Result.error("请求参数不完整: " + e.getParameterName());
    }

    // 4.2 参数类型不匹配
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result handleTypeMismatchException(MethodArgumentTypeMismatchException e) {
        log.warn("参数类型不匹配: {}", e.getMessage());
        return Result.error("参数格式错误: " + e.getName());
    }

    // 5. 兜底 — 未知异常不泄露任何内部细节
    @ExceptionHandler(Exception.class)
    public Result handleException(Exception e) {
        log.error("未预期异常", e);
        return Result.error("系统繁忙，请稍后重试");
    }
}
