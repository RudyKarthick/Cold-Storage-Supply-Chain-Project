package com.cco.bff.api;

import com.cco.bff.api.dto.ContainerDetailView;
import com.cco.bff.service.AggregationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bff/containers")
public class ContainerController {

    private final AggregationService aggregationService;

    public ContainerController(AggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    @GetMapping("/{containerId}")
    public ContainerDetailView detail(@PathVariable String containerId) {
        return aggregationService.detail(containerId);
    }
}
