package com.kcbbank.platform.security.exception;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.slf4j.MDC;

@Data
@AllArgsConstructor
public class ApiError {

    private String code;
    private String message;
    private String messageDescription;
    private String correlationId;

    public static ApiError of(String code, String message, String messageDescription) {
        return new ApiError(code, message, messageDescription, MDC.get("correlationId"));
    }
}