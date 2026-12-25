package com.example.pawinder_11.utils;

import java.text.Normalizer;
import java.util.regex.Pattern;

public final class ProfileName {
    private static final int LIMIT = 45;
    private static final Pattern LETTER_GROUPS = Pattern.compile("\\p{L}+(?:[ '’\\-]\\p{L}+)*");

    private ProfileName() {}

    public static String normalize(String value) {
        return value == null ? "" : Normalizer.normalize(value.trim(), Normalizer.Form.NFC);
    }

    public static boolean valid(String value) {
        String name = normalize(value);
        int length = name.codePointCount(0, name.length());
        return length >= 1 && length <= LIMIT && LETTER_GROUPS.matcher(name).matches();
    }
}
