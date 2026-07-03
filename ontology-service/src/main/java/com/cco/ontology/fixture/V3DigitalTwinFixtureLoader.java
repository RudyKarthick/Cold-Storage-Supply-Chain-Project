package com.cco.ontology.fixture;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.yaml.snakeyaml.Yaml;

public final class V3DigitalTwinFixtureLoader {
    private final Yaml yaml = new Yaml();

    public V3DigitalTwinFixtureSet load(Path directory) {
        return load(fileName -> loadYaml(directory.resolve(fileName)));
    }

    public V3DigitalTwinFixtureSet loadFromClasspath(String basePath, ClassLoader classLoader) {
        return load(fileName -> loadClasspathYaml(basePath, classLoader, fileName));
    }

    private V3DigitalTwinFixtureSet load(Function<String, Map<String, Object>> loader) {
        Map<String, Map<String, Object>> metadata = new LinkedHashMap<>();
        List<Map<String, Object>> shipments = list(loader, metadata, "twin-shipments.yml", "twinShipments");
        List<Map<String, Object>> containers = list(loader, metadata, "twin-containers.yml", "twinContainers");
        List<Map<String, Object>> facilities = list(loader, metadata, "twin-facilities.yml", "twinFacilities");
        List<Map<String, Object>> lanes = list(loader, metadata, "twin-lanes.yml", "twinLanes");
        List<Map<String, Object>> routeSegments = list(loader, metadata, "twin-route-segments.yml", "twinRouteSegments");
        List<Map<String, Object>> events = list(loader, metadata, "twin-events.yml", "twinEvents");
        List<Map<String, Object>> predictedStates = list(loader, metadata, "twin-predicted-states.yml", "twinPredictedStates");
        List<Map<String, Object>> recommendations = list(loader, metadata, "twin-advisory-recommendations.yml",
                "twinAdvisoryRecommendations");
        List<Map<String, Object>> replaySnapshots = list(loader, metadata, "twin-replay-snapshots.yml",
                "twinReplaySnapshots");
        return new V3DigitalTwinFixtureSet(Map.copyOf(metadata), shipments, containers, facilities, lanes, routeSegments,
                events, predictedStates, recommendations, replaySnapshots);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> list(
            Function<String, Map<String, Object>> loader,
            Map<String, Map<String, Object>> metadata,
            String fileName,
            String rootKey
    ) {
        Map<String, Object> root = loader.apply(fileName);
        Object metadataValue = root.get("metadata");
        if (metadataValue instanceof Map<?, ?> metadataMap) {
            metadata.put(fileName, (Map<String, Object>) metadataMap);
        } else {
            metadata.put(fileName, Map.of());
        }
        Object value = root.get(rootKey);
        if (value == null) {
            return List.of();
        }
        if (!(value instanceof List<?> list)) {
            throw new IllegalArgumentException("Expected list root '" + rootKey + "' in " + fileName);
        }
        return (List<Map<String, Object>>) list;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> loadYaml(Path file) {
        if (!Files.exists(file)) {
            return Map.of();
        }
        try (InputStream input = Files.newInputStream(file)) {
            Object loaded = yaml.load(input);
            return loaded instanceof Map<?, ?> root ? (Map<String, Object>) root : Map.of();
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not load V3 digital twin fixture file " + file, e);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> loadClasspathYaml(String basePath, ClassLoader classLoader, String fileName) {
        String resourcePath = basePath + "/" + fileName;
        try (InputStream input = classLoader.getResourceAsStream(resourcePath)) {
            if (input == null) {
                return Map.of();
            }
            Object loaded = yaml.load(input);
            return loaded instanceof Map<?, ?> root ? (Map<String, Object>) root : Map.of();
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not load V3 digital twin fixture resource " + resourcePath, e);
        }
    }
}
