package com.udyamsetu.web.exception;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;

public class ApiException extends RuntimeException {

    private final HttpStatusCode status;
    private final String code;
    private final Object details;
    private final HttpHeaders headers;

    public ApiException(HttpStatusCode status, String message) {
        this(status, "HTTP_ERROR", message, null, null);
    }

    public ApiException(HttpStatusCode status, String code, String message) {
        this(status, code, message, null, null);
    }

    public ApiException(HttpStatusCode status, String code, String message, Object details, HttpHeaders headers) {
        super(message);
        this.status = status;
        this.code = code;
        this.details = details;
        this.headers = headers;
    }

    public HttpStatusCode getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public Object getDetails() {
        return details;
    }

    public HttpHeaders getHeaders() {
        return headers;
    }
}
