package com.cco.bff.clients;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatusCode;

public class OntologyServiceException extends RuntimeException {
    private final HttpStatusCode statusCode;
    private final JsonNode body;

    public OntologyServiceException(HttpStatusCode statusCode, JsonNode body) {
        super("Ontology service returned status " + statusCode);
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
