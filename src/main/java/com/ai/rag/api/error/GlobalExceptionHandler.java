package com.ai.rag.api.error;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.nio.file.NoSuchFileException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex,
            HttpServletRequest request
    ) {
        ApiErrorResponse response = ApiErrorResponse.fail(
                ErrorType.VALIDATION_ERROR,
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(response);
    }

    @ExceptionHandler(NoSuchFileException.class)
    public ResponseEntity<ApiErrorResponse> handleNoSuchFile(
            NoSuchFileException ex,
            HttpServletRequest request
    ) {
        ApiErrorResponse response = ApiErrorResponse.fail(
                ErrorType.FILE_NOT_FOUND,
                "file not found: " + ex.getFile(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(response);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiErrorResponse> handleRuntimeException(
            RuntimeException ex,
            HttpServletRequest request
    ) {
        ErrorType errorType = classifyRuntimeException(ex);

        ApiErrorResponse response = ApiErrorResponse.fail(
                errorType,
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleException(
            Exception ex,
            HttpServletRequest request
    ) {
        ApiErrorResponse response = ApiErrorResponse.fail(
                ErrorType.INTERNAL_ERROR,
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(response);
    }

    private ErrorType classifyRuntimeException(RuntimeException ex) {
        String message = ex.getMessage();

        if (message == null) {
            return ErrorType.INTERNAL_ERROR;
        }

        String lower = message.toLowerCase();

        if (lower.contains("ollama")
                || lower.contains("embedding")
                || lower.contains("llm")
                || lower.contains("milvus")
                || lower.contains("grpc")) {
            return ErrorType.EXTERNAL_SERVICE_ERROR;
        }

        return ErrorType.INTERNAL_ERROR;
    }
}