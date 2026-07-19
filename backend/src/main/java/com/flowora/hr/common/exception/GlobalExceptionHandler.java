package com.flowora.hr.common.exception;

import com.flowora.hr.common.result.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<?> handleBusiness(BusinessException exception, HttpServletRequest request) {
        if (isAiStream(request)) return streamFailure(exception.getStatus(), "AI_REQUEST_ERROR");
        return ResponseEntity.status(exception.getStatus())
                .body(Result.fail(exception.getCode(), exception.getMessage(), exception.getData()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidation(MethodArgumentNotValidException exception, HttpServletRequest request) {
        if (isAiStream(request)) return streamFailure(HttpStatus.BAD_REQUEST, "AI_INVALID_REQUEST");
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + "参数不合法")
                .orElse("请求参数不合法");
        return ResponseEntity.badRequest().body(Result.fail(2_00_400, message));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<?> handleAccessDenied(AccessDeniedException exception, HttpServletRequest request) {
        if (isAiStream(request)) return streamFailure(HttpStatus.FORBIDDEN, "AI_FORBIDDEN");
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Result.fail(2_02_001, "无权访问该资源"));
    }

    @ExceptionHandler({HandlerMethodValidationException.class, BindException.class,
            ConstraintViolationException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<?> handleInvalidRequest(Exception exception, HttpServletRequest request) {
        if (isAiStream(request)) return streamFailure(HttpStatus.BAD_REQUEST, "AI_INVALID_REQUEST");
        return ResponseEntity.badRequest().body(Result.fail(2_00_400, "请求参数不合法"));
    }

    @ExceptionHandler({ServletRequestBindingException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<?> handleInvalidBinding(Exception exception, HttpServletRequest request) {
        if (isAiStream(request)) return streamFailure(HttpStatus.BAD_REQUEST, "AI_INVALID_REQUEST");
        return ResponseEntity.badRequest().body(Result.fail(2_00_400, "请求参数不合法"));
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ResponseEntity<?> handleUnexpected(Exception exception, HttpServletRequest request) {
        if (isAiStream(request)) {
            return streamFailure(HttpStatus.INTERNAL_SERVER_ERROR, "AI_REQUEST_ERROR");
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Result.fail(2_00_500, "系统异常"));
    }

    private boolean isAiStream(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri != null && uri.startsWith("/api/v1/ai/")
                && (uri.endsWith("/stream") || uri.endsWith("/replay") || uri.endsWith("/reconnect"));
    }

    private ResponseEntity<String> streamFailure(HttpStatus status, String errorCode) {
        return ResponseEntity.status(status).contentType(MediaType.TEXT_EVENT_STREAM)
                .body("event: error\ndata: {\"errorCode\":\"" + errorCode + "\",\"status\":\"FAILED\",\"sequence\":0}\n\n");
    }
}
