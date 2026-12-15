package com.example.pawinder_11.utils;

public final class PasswordValidator {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 45;

    private PasswordValidator() {}

    public static boolean hasMinLength(String password) {
        return password != null
                && password.length() >= MIN_LENGTH
                && password.length() <= MAX_LENGTH;
    }

    public static boolean hasUppercase(String password) {
        if (password == null) return false;
        for (int i = 0; i < password.length(); i++) {
            if (Character.isUpperCase(password.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasDigit(String password) {
        if (password == null) return false;
        for (int i = 0; i < password.length(); i++) {
            if (Character.isDigit(password.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasSymbol(String password) {
        if (password == null) return false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (!Character.isLetterOrDigit(c) && !Character.isWhitespace(c)) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasNoSpaces(String password) {
        if (password == null || password.isEmpty()) return false;
        for (int i = 0; i < password.length(); i++) {
            if (Character.isWhitespace(password.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    public static boolean startsWithLetterOrDigit(String password) {
        if (password == null || password.isEmpty()) return false;
        return Character.isLetterOrDigit(password.charAt(0));
    }

    public static boolean isValid(String password) {
        return hasMinLength(password)
                && hasUppercase(password)
                && hasDigit(password)
                && hasSymbol(password)
                && hasNoSpaces(password)
                && startsWithLetterOrDigit(password);
    }
}
