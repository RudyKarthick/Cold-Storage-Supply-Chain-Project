package com.cco.ingestion.domain.validation;

import com.cco.ingestion.domain.model.Reading;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ValidationPipeline {

    private final SchemaValidator schemaValidator;
    private final UnitCanonicalizer unitCanonicalizer;
    private final PhysicalPlausibilityCheck plausibilityCheck;

    public ValidationPipeline(SchemaValidator schemaValidator,
                               UnitCanonicalizer unitCanonicalizer,
                               PhysicalPlausibilityCheck plausibilityCheck) {
        this.schemaValidator = schemaValidator;
        this.unitCanonicalizer = unitCanonicalizer;
        this.plausibilityCheck = plausibilityCheck;
    }

    public ValidationResult run(Reading reading) {
        var validators = List.of(
                schemaValidator.validate(reading),
                plausibilityCheck.check(reading),
                unitCanonicalizer.canonicalize(reading)
        );
        return validators.stream()
                .filter(r -> !r.passed())
                .findFirst()
                .orElse(ValidationResult.pass());
    }
}
