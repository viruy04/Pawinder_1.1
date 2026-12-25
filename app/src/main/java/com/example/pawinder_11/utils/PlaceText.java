package com.example.pawinder_11.utils;

import android.content.Context;
import java.util.Locale;

/** Display-only romanization for Russian place names and addresses; never changes API data. */
public final class PlaceText {
    private static final String CYRILLIC = "абвгдеёжзийклмнопрстуфхцчшщъыьэюя";
    private static final String[] LATIN = {
        "a", "b", "v", "g", "d", "e", "yo", "zh", "z", "i", "y", "k", "l", "m", "n", "o", "p", "r",
        "s", "t", "u", "f", "kh", "ts", "ch", "sh", "shch", "\"", "y", "'", "e", "yu", "ya"
    };

    private PlaceText() {}

    public static String display(Context context, String original) {
        return display(original, UiText.isEnglish(context));
    }

    public static String display(String original, boolean english) {
        if (!english || original == null) return original;
        StringBuilder text = new StringBuilder(original.length());
        for (int i = 0; i < original.length(); i++) {
            char c = original.charAt(i);
            int index = CYRILLIC.indexOf(Character.toLowerCase(c));
            if (index < 0) {
                text.append(c);
            } else {
                String value = LATIN[index];
                if (Character.isUpperCase(c)) {
                    value =
                            i + 1 < original.length()
                                            && Character.isUpperCase(original.charAt(i + 1))
                                    ? value.toUpperCase(Locale.ROOT)
                                    : value.substring(0, 1).toUpperCase(Locale.ROOT)
                                            + value.substring(1);
                }
                text.append(value);
            }
        }
        return text.toString();
    }
}
