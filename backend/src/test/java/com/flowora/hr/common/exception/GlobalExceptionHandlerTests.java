package com.flowora.hr.common.exception;

import com.flowora.hr.common.result.Result;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class GlobalExceptionHandlerTests {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void returnsAStableBadRequestResultWithoutExposingValidationDetails() {
        Result<Void> result = handler.handleInvalidRequest(mock(HttpMessageNotReadableException.class));

        assertEquals(2_00_400, result.getCode());
        assertEquals("请求参数不合法", result.getMessage());
    }

    @Test
    void treatsQueryParameterBindingFailuresAsBadRequests() {
        Result<Void> result = handler.handleInvalidBinding(mock(MethodArgumentTypeMismatchException.class));

        assertEquals(2_00_400, result.getCode());
        assertEquals("请求参数不合法", result.getMessage());
    }
}
