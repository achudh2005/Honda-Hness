package com.achudh.hnesscompanion.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OdometerValidatorTest {

    @Test
    public void parseKmToTenths_handlesValidAndInvalidInputs() {
        assertEquals(12345L, OdometerValidator.parseKmToTenths("1234.5"));
        assertEquals(0L, OdometerValidator.parseKmToTenths("0"));
        assertEquals(-1L, OdometerValidator.parseKmToTenths("-10"));
        assertEquals(-1L, OdometerValidator.parseKmToTenths("abc"));
        assertEquals(-1L, OdometerValidator.parseKmToTenths(""));
    }

    @Test
    public void requiresCorrectionConfirmation_detectsLowerReading() {
        assertFalse(OdometerValidator.requiresCorrectionConfirmation(1000L, 0L));
        assertFalse(OdometerValidator.requiresCorrectionConfirmation(1500L, 1000L));
        assertTrue(OdometerValidator.requiresCorrectionConfirmation(900L, 1000L));
    }

    @Test
    public void maskRegistration_masksPrefixWhenEnabled() {
        assertEquals("••••••1234", OdometerValidator.maskRegistration("KL07AB1234", true));
        assertEquals("KL07AB1234", OdometerValidator.maskRegistration("KL07AB1234", false));
        assertEquals("1234", OdometerValidator.maskRegistration("1234", true));
    }

    @Test
    public void insuranceAndPurchaseDateValidation_worksCorrectly() {
        assertTrue(OdometerValidator.isPurchaseDateValid(1000L, 2000L));
        assertFalse(OdometerValidator.isPurchaseDateValid(3000L, 2000L));
        assertTrue(OdometerValidator.isInsuranceDatesValid(1000L, 2000L));
        assertFalse(OdometerValidator.isInsuranceDatesValid(2000L, 1000L));
    }

    @Test
    public void modelYearValidation_checksBounds() {
        assertTrue(OdometerValidator.isValidModelYear(2024));
        assertFalse(OdometerValidator.isValidModelYear(1985));
        assertFalse(OdometerValidator.isValidModelYear(2099));
    }
}
