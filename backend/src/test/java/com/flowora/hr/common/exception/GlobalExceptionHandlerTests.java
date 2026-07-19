package com.flowora.hr.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class GlobalExceptionHandlerTests {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void returnsAStableBadRequestResultWithoutExposingValidationDetails() {
        var response = handler.handleInvalidRequest(mock(HttpMessageNotReadableException.class), restRequest());
        var result = (com.flowora.hr.common.result.Result<?>) response.getBody();

        assertEquals(2_00_400, result.getCode());
        assertEquals("请求参数不合法", result.getMessage());
    }

    @Test
    void treatsQueryParameterBindingFailuresAsBadRequests() {
        var response = handler.handleInvalidBinding(mock(MethodArgumentTypeMismatchException.class), restRequest());
        var result = (com.flowora.hr.common.result.Result<?>) response.getBody();

        assertEquals(2_00_400, result.getCode());
        assertEquals("请求参数不合法", result.getMessage());
    }

    @Test
    void writesAnSseErrorForBusinessFailuresOnAiStreams() {
        var response = handler.handleBusiness(new BusinessException(2_00_409, "冲突"), aiStreamRequest());

        assertEquals("text/event-stream", response.getHeaders().getContentType().toString());
        assertTrue(response.getBody().toString().contains("event: error"));
    }

    private HttpServletRequest restRequest() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        org.mockito.Mockito.when(request.getRequestURI()).thenReturn("/api/v1/employees");
        return request;
    }

    private HttpServletRequest aiStreamRequest() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        org.mockito.Mockito.when(request.getRequestURI()).thenReturn("/api/v1/ai/sessions/1/messages/stream");
        return request;
    }
}
