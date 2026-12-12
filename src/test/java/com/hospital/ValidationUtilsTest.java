package com.hospital;

import com.hospital.exception.ValidationException;
import com.hospital.util.ValidationUtils;
import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.*;

public class ValidationUtilsTest {

    @Test
    public void validatesAndNormalizesBloodGroup() {
        assertEquals("O+", ValidationUtils.validateBloodGroup(" o+ "));
        assertEquals("AB-", ValidationUtils.validateBloodGroup("ab-"));
    }

    @Test(expected = ValidationException.class)
    public void rejectsInvalidBloodGroup() {
        ValidationUtils.validateBloodGroup("X+");
    }

    @Test
    public void validatesOptionalEmailWhenBlankOrValid() {
        assertNull(ValidationUtils.validateOptionalEmail("   ", "Email"));
        assertEquals("doc@hospital.org", ValidationUtils.validateOptionalEmail(" doc@hospital.org ", "Email"));
    }

    @Test(expected = ValidationException.class)
    public void rejectsMalformedEmail() {
        ValidationUtils.validateRequiredEmail("not-an-email", "Email");
    }

    @Test
    public void validatesPhoneNumbers() {
        assertEquals("+91-98201-11001", ValidationUtils.validatePhone(" +91-98201-11001 ", "Phone"));
    }

    @Test(expected = ValidationException.class)
    public void rejectsNonPositiveAmountsWhenPositiveRequired() {
        ValidationUtils.requirePositive(BigDecimal.ZERO, "Payment");
    }
}
