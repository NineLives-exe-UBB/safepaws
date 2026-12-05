package com.ninelives.safepaws.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class GeoDistanceTest {

    @Test
    void oneDegreeOfLatitudeIsAbout111Km() {
        assertThat(GeoDistance.km(0, 0, 1, 0)).isCloseTo(111.19, within(0.01));
    }

    @Test
    void theSamePointIsZeroKmAway() {
        assertThat(GeoDistance.km(46.77, 23.59, 46.77, 23.59)).isZero();
    }

    @Test
    void manasturToTheCityCentreIsAbout3Km() {
        assertThat(GeoDistance.km(46.7571, 23.5547, 46.7694, 23.5899)).isCloseTo(3.0, within(0.3));
    }
}
