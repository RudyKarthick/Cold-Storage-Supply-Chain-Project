package com.cco.events.feature;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Duration;
import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FeatureVector(
        @JsonAlias("batch_id") String batchId,
        @JsonAlias("container_id") String containerId,
        @JsonAlias("feature_timestamp") Instant asOf,
        @JsonAlias("rolling_temp_mean_c") double rollingTemperatureMean,
        @JsonAlias("rolling_temp_variance") double rollingTemperatureVariance,
        @JsonAlias("excursion_count") long excursionCount,
        @JsonAlias("excursion_magnitude_c") double excursionMagnitudeCelsius,
        @JsonAlias({"degree_hours", "thermal_dose"}) double cumulativeDegreeHours,
        @JsonAlias("humidity_deviation") double humidityDeviation,
        @JsonAlias("door_open_count") long doorOpenEvents,
        @JsonAlias("time_in_transit_hours") Duration timeInTransit
) {
}
