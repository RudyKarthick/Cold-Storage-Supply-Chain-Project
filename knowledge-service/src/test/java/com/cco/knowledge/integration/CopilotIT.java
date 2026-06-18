package com.cco.knowledge.integration;

import com.cco.knowledge.domain.model.DocumentType;
import com.cco.knowledge.domain.service.IngestionService;
import com.cco.knowledge.support.ContainersConfig;
import com.cco.knowledge.support.FakeChatModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ContainersConfig.class)
@Testcontainers
class CopilotIT {

    @Autowired MockMvc mockMvc;
    @Autowired IngestionService ingestionService;
    @Autowired FakeChatModel fakeChatModel;

    @Test
    void askReturnsGroundedAnswerWithCitedChunksUsingFakeChat() throws Exception {
        ingestionService.ingest("dscsa-it", DocumentType.REGULATION,
                "DSCSA records must be retained for compliance review after medicine cold-chain excursions.");

        mockMvc.perform(post("/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"query":"What DSCSA records are required?","topK":2}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Grounded answer from trusted corpus."))
                .andExpect(jsonPath("$.citedChunks[0].sourceId").value("dscsa-it"));

        assertThat(fakeChatModel.lastPrompt()).contains("TRUSTED_CONTEXT");
        assertThat(fakeChatModel.lastPrompt()).contains("UNTRUSTED_USER_QUERY");
        assertThat(fakeChatModel.lastPrompt()).contains("DSCSA records");
    }
}
