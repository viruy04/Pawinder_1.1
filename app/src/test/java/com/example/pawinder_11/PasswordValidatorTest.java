package com.example.pawinder_11;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.pawinder_11.utils.PasswordValidator;
import org.junit.Test;

public class PasswordValidatorTest {

    @Test
    public void testValidPassword() {
        assertTrue(PasswordValidator.isValid("Password123!"));
        assertTrue(PasswordValidator.isValid("1Password#"));
        assertTrue(PasswordValidator.isValid("Ппароль123$"));
    }

    @Test
    public void lengthsSevenEightFortyFiveAndFortySix() {
        String base = "Pa!2345";
        assertFalse(PasswordValidator.isValid(base));
        assertTrue(PasswordValidator.isValid(base + "x"));
        assertTrue(PasswordValidator.isValid(base + "x".repeat(38)));
        assertFalse(PasswordValidator.isValid(base + "x".repeat(39)));
    }

    @Test
    public void testMinLength() {
        assertFalse(PasswordValidator.hasMinLength("Pass1!"));
        assertTrue(PasswordValidator.hasMinLength("Password1!"));
    }

    @Test
    public void testUppercaseRequirement() {
        assertFalse(PasswordValidator.hasUppercase("password123!"));
        assertTrue(PasswordValidator.hasUppercase("Password123!"));
    }

    @Test
    public void testDigitRequirement() {
        assertFalse(PasswordValidator.hasDigit("Password!"));
        assertTrue(PasswordValidator.hasDigit("Password1!"));
    }

    @Test
    public void testSymbolRequirement() {
        assertFalse(PasswordValidator.hasSymbol("Password123"));
        assertTrue(PasswordValidator.hasSymbol("Password123!"));
    }

    @Test
    public void testNoSpacesRequirement() {
        assertFalse(PasswordValidator.hasNoSpaces("Pass word123!"));
        assertTrue(PasswordValidator.hasNoSpaces("Password123!"));
    }

    @Test
    public void testStartsWithLetterOrDigitRequirement() {
        assertFalse(PasswordValidator.startsWithLetterOrDigit("!Password123"));
        assertFalse(PasswordValidator.startsWithLetterOrDigit("#Password123"));
        assertTrue(PasswordValidator.startsWithLetterOrDigit("P!assword123"));
        assertTrue(PasswordValidator.startsWithLetterOrDigit("1Password123!"));
    }
}
