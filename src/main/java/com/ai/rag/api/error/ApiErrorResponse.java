package com.ai.rag.api.error;

import java.time.LocalDateTime;

public record ApiErrorResponse(
        boolean success,
        ErrorType errorType,
        String message,
        String path,
        LocalDateTime timestamp
) {

    public static ApiErrorResponse fail(
            ErrorType errorType,
            String message,
            String path
    ) {
        return new ApiErrorResponse(
                false,
                errorType,
                message,
                path,
                LocalDateTime.now()
        );
    }
}