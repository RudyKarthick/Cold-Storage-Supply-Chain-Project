package com.cco.common.units;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Objects;

public record Temperature(double celsius) {

    public Temperature {
        if (!Double.isFinite(celsius)) {
            throw new IllegalArgumentException("temperature must be finite");
        }
    }

    public static Temperature celsius(double value) {
        return new Temperature(value);
    }

    public static Temperature fahrenheit(double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("temperature must be finite");
        }
        return new Temperature((value - 32.0d) * 5.0d / 9.0d);
    }

    public static Temperature of(double value, String unit) {
        String normalized = Objects.requireNonNull(unit, "unit is required").trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "C", "CELSIUS", "°C" -> celsius(value);
            case "F", "FAHRENHEIT", "°F" -> fahrenheit(value);
            default -> throw new IllegalArgumentException("unsupported temperature unit: " + unit);
        };
    }

    public double fahrenheit() {
        return celsius * 9.0d / 5.0d + 32.0d;
    }

    public double roundedCelsius(int scale) {
        return round(celsius, scale);
    }

    public double roundedFahrenheit(int scale) {
        return round(fahrenheit(), scale);
    }

    private static double round(double value, int scale) {
        if (scale < 0) {
            throw new IllegalArgumentException("scale must be non-negative");
        }
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP).doubleValue();
    }
}
