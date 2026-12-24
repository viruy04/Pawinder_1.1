package com.example.pawinder_11.utils;

import android.content.Context;
import android.content.SharedPreferences;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;

/** Private, bounded cache for already translated content. The original stays in the pet model. */
final class TranslationStore implements TranslationRequests.Store {
    private static final String PREFERENCES = "pawinder_translation_cache_v1";
    private static final int MAX_ENTRIES = 512;
    private static final char[] HEX = "0123456789abcdef".toCharArray();
    private final SharedPreferences preferences;

    TranslationStore(Context context) {
        preferences =
                context.getApplicationContext()
                        .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
    }

    @Override
    public String read(String key) {
        return preferences.getString(hash(key), null);
    }

    @Override
    public void write(String key, String value) {
        String encoded = hash(key);
        synchronized (TranslationStore.class) {
            SharedPreferences.Editor editor = preferences.edit();
            Map<String, ?> entries = preferences.getAll();
            if (entries.size() >= MAX_ENTRIES && !entries.containsKey(encoded)) {
                editor.remove(entries.keySet().iterator().next());
            }
            editor.putString(encoded, value).apply();
        }
    }

    // Hash source text + language pair instead of storing original text in preference keys.
    private static String hash(String key) {
        try {
            byte[] digest =
                    MessageDigest.getInstance("SHA-256")
                            .digest(key.getBytes(StandardCharsets.UTF_8));
            StringBuilder output = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                output.append(HEX[(b >>> 4) & 15]).append(HEX[b & 15]);
            }
            return output.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 missing", impossible);
        }
    }
}
