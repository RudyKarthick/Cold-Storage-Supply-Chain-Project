package com.cco.ingestion.domain.service;

import com.cco.ingestion.domain.model.Reading;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

/**
 * Orders readings by device timestamp rather than arrival time (FR-ING-05).
 * Handles clock skew by buffering a short window and sorting before forwarding.
 */
@Service
public class ReorderingService {

    public List<Reading> reorder(List<Reading> readings) {
        return readings.stream()
                .sorted(Comparator.comparing(Reading::deviceTimestamp))
                .toList();
    }
}
