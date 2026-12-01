package com.achudh.hnesscompanion.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class UnitConverterTest {

    @Test
    public void formatCurrency_formatsPaiseCorrectly() {
        assertEquals("₹100.50", UnitConverter.formatCurrency(10050, "₹"));
        assertEquals("₹0.05", UnitConverter.formatCurrency(5, "₹"));
        assertEquals("-₹25.00", UnitConverter.formatCurrency(-2500, "₹"));
    }

    @Test
    public void rupeesToPaise_roundsProperly() {
        assertEquals(12345L, UnitConverter.rupeesToPaise(123.45));
        assertEquals(100L, UnitConverter.rupeesToPaise(1.0));
    }

    @Test
    public void formatDistance_convertsMetres() {
        assertEquals("1.50 km", UnitConverter.formatDistance(1500, UnitConverter.DIST_KM));
        assertEquals("1.00 mi", UnitConverter.formatDistance(1609, UnitConverter.DIST_MILES));
    }

    @Test
    public void formatDuration_formatsHms() {
        assertEquals("01:01:05", UnitConverter.formatDuration(3665000L));
        assertEquals("00:00:00", UnitConverter.formatDuration(-500L));
    }
}
