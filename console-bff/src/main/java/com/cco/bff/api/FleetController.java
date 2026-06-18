package com.cco.bff.api;

import com.cco.bff.api.dto.FleetView;
import com.cco.bff.service.AggregationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bff/fleet")
public class FleetController {

    private final AggregationService aggregationService;

    public FleetController(AggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    @GetMapping
    public FleetView fleet() {
        return aggregationService.fleet();
    }
}
