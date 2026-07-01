package com.cco.bff.api;

import com.cco.bff.api.dto.AnalyticsSummaryView;
import com.cco.bff.api.dto.OntologyAnalyticsEnrichmentView;
import com.cco.bff.service.AnalyticsService;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AnalyticsControllerTest {

    @Test
    void returnsAnalyticsSummary() {
        AnalyticsService service = mock(AnalyticsService.class);
        when(service.summary()).thenReturn(new AnalyticsSummaryView(
                2,
                Map.of("PROPOSED", 2L),
                Map.of("DETERMINISTIC", 2L),
                1,
                null,
                new OntologyAnalyticsEnrichmentView(
                        Map.of(), Map.of(), Map.of(), Map.of(), Map.of(),
                        "REQUIRES_DECISION_TO_ONTOLOGY_LINKAGE",
                        "Decision records do not expose ontology linkage fields yet."),
                "agent_decision_first_page_size_1000"
        ));
        AnalyticsController controller = new AnalyticsController(service);

        var summary = controller.summary();

        assertThat(summary.totalDecisions()).isEqualTo(2);
        assertThat(summary.decisionsByOutcome()).containsEntry("PROPOSED", 2L);
    }
}
