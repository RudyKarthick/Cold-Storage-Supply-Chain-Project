package com.cco.bff.clients;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatusCode;

public class RulServiceException extends RuntimeException {
    private final HttpStatusCode statusCode;
    private final JsonNode body;

    public RulServiceException(HttpStatusCode statusCode, JsonNode body) {
        super("RUL service request failed with status " + statusCode);
        this.statusCode = statusCode;
        this.body = body;
    }

    public HttpStatusCode statusCode() {
        return statusCode;
    }

    public JsonNode body() {
        return body;
    }
}
