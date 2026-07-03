package com.cco.ontology.fixture;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import org.yaml.snakeyaml.Yaml;

public final class V3DomainFixtureLoader {
    private final Yaml yaml = new Yaml();

    public V3DomainFixtureSet load(Path directory) {
        return load((fileName, rootKey) -> loadList(directory, fileName, rootKey));
    }

    public V3DomainFixtureSet loadFromClasspath(String basePath, ClassLoader classLoader) {
        return load((fileName, rootKey) -> loadClasspathList(basePath, classLoader, fileName, rootKey));
    }

    private V3DomainFixtureSet load(BiFunction<String, String, List<Map<String, Object>>> loader) {
        return new V3DomainFixtureSet(
                loader.apply("customers.yml", "customers"),
                loader.apply("sla-policies.yml", "slaPolicies"),
                loader.apply("commodities.yml", "commodities"),
                loader.apply("facilities.yml", "facilities"),
                loader.apply("warehouses.yml", "warehouses"),
                loader.apply("carriers.yml", "carriers"),
                loader.apply("lanes.yml", "transportLanes"),
                loader.apply("operators.yml", "operators"),
                loader.apply("shipments.yml", "shipments"),
                loader.apply("incidents.yml", "incidents"),
                loader.apply("replay-runs.yml", "replayRuns")
        );
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> loadList(Path directory, String fileName, String rootKey) {
        Path file = directory.resolve(fileName);
        if (!Files.exists(file)) {
            return List.of();
        }
        try (InputStream input = Files.newInputStream(file)) {
            Object loaded = yaml.load(input);
            if (!(loaded instanceof Map<?, ?> root)) {
                return List.of();
            }
            Object value = root.get(rootKey);
            if (value == null) {
                return List.of();
            }
            if (!(value instanceof List<?> list)) {
                throw new IllegalArgumentException("Expected list root '" + rootKey + "' in " + file);
            }
            return (List<Map<String, Object>>) list;
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not load V3 fixture file " + file, e);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> loadClasspathList(
            String basePath,
            ClassLoader classLoader,
            String fileName,
            String rootKey
    ) {
        String resourcePath = basePath + "/" + fileName;
        try (InputStream input = classLoader.getResourceAsStream(resourcePath)) {
            if (input == null) {
                return List.of();
            }
            Object loaded = yaml.load(input);
            if (!(loaded instanceof Map<?, ?> root)) {
                return List.of();
            }
            Object value = root.get(rootKey);
            if (value == null) {
                return List.of();
            }
            if (!(value instanceof List<?> list)) {
                throw new IllegalArgumentException("Expected list root '" + rootKey + "' in classpath:" + resourcePath);
            }
            return (List<Map<String, Object>>) list;
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not load V3 fixture resource " + resourcePath, e);
        }
    }
}
