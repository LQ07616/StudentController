package com.hitwh.exception;

import com.hitwh.result.Result;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;


@Hidden
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Result<String> handleBusinessException(BusinessException e) {
        log.warn("【全局异常】业务异常 - 错误信息：{}", e.getMessage());
        return Result.fail(e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Result<String> handleIllegalArgumentException(IllegalArgumentException e) {
        log.warn("【全局异常】参数异常 - 错误信息：{}", e.getMessage());
        return Result.fail("参数异常");
    }

    @ExceptionHandler(RuntimeException.class)
    public Result<String> handleRuntimeException(RuntimeException e) {
        log.warn("【全局异常】运行时异常 - 错误信息：{}", e.getMessage());
        return Result.fail("系统处理失败：请检查请求参数或联系管理员");
    }

    @ExceptionHandler(Exception.class)
    public Result<String> handleException(Exception e) {
        log.warn("【全局异常】系统异常 - 错误信息：{}", e.getMessage());
        return Result.fail("系统异常,请稍后重试");
    }


}
