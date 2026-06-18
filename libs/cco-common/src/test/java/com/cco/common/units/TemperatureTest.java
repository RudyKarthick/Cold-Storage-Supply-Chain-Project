package com.cco.common.units;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TemperatureTest {

    @Test
    void convertsCelsiusAndFahrenheitRoundTripWithoutMeaningfulDrift() {
        Temperature frozen = Temperature.celsius(-18.0);

        Temperature roundTrip = Temperature.fahrenheit(frozen.fahrenheit());

        assertThat(frozen.fahrenheit()).isCloseTo(-0.4, within());
        assertThat(roundTrip.celsius()).isCloseTo(-18.0, within());
    }

    @Test
    void parsesSupportedUnitAliasesAndRoundsBoundaries() {
        assertThat(Temperature.of(32.0, "F").roundedCelsius(2)).isEqualTo(0.0);
        assertThat(Temperature.of(100.0, "celsius").roundedFahrenheit(2)).isEqualTo(212.0);
        assertThat(Temperature.of(-40.0, "°F").roundedCelsius(2)).isEqualTo(-40.0);
    }

    @Test
    void rejectsInvalidValuesAndUnits() {
        assertThatThrownBy(() -> Temperature.celsius(Double.NaN))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Temperature.of(1.0, "K"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unsupported");
        assertThatThrownBy(() -> Temperature.celsius(1.0).roundedCelsius(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private org.assertj.core.data.Offset<Double> within() {
        return org.assertj.core.data.Offset.offset(0.000000001);
    }
}
