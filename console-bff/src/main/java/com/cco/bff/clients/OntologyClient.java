package com.cco.bff.clients;

import com.fasterxml.jackson.databind.JsonNode;

public interface OntologyClient {
    JsonNode graph(String containerId);
}
