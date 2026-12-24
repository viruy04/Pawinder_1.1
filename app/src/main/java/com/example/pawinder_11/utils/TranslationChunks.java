package com.example.pawinder_11.utils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Group nearby sentences in the same source language within MyMemory's request size. */
final class TranslationChunks {
    private static final int MAX_BYTES = 450;

    private TranslationChunks() {}

    static List<String> split(String text, String targetLanguage) {
        List<String> result = new ArrayList<>();
        String current = "";
        String source = null;
        for (String part : text.split("(?<=[.!?;:])\\s+", -1)) {
            String language = detect(part);
            boolean compatible = java.util.Objects.equals(language, source);
            String joined = current.isEmpty() ? part : current + " " + part;
            if (!current.isEmpty() && (!compatible || bytes(joined) > MAX_BYTES)) {
                result.add(current);
                current = "";
            }
            if (language != null && !language.equals(targetLanguage) && bytes(part) > MAX_BYTES) {
                for (String word : part.split("\\s+")) {
                    if (!current.isEmpty() && bytes(current + " " + word) > MAX_BYTES) {
                        result.add(current);
                        current = "";
                    }
                    current = current.isEmpty() ? word : current + " " + word;
                }
            } else {
                current = current.isEmpty() ? part : current + " " + part;
            }
            source = language;
        }
        if (!current.isEmpty()) result.add(current);
        return result;
    }

    private static int bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8).length;
    }

    static String detect(String text) {
        int cyrillic = 0;
        int latin = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if ((c >= '\u0400' && c <= '\u04FF')) cyrillic++;
            else if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')) latin++;
        }
        if (cyrillic == 0 && latin == 0) return null;
        return cyrillic >= latin ? "ru" : "en";
    }
}
