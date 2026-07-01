package com.cco.bff.clients;

import com.fasterxml.jackson.databind.JsonNode;

public interface KnowledgeClient {
    JsonNode ask(JsonNode request);
}
