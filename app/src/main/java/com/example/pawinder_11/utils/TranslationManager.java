package com.example.pawinder_11.utils;

import android.content.Context;
import android.util.Log;
import com.example.pawinder_11.api.MyMemoryClient;
import com.example.pawinder_11.model.MyMemoryResponse;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TranslationManager {

    private static final String APP_EMAIL = "pawinder.app@gmail.com";
    private static final String TAG = "TranslationManager";

    public interface TranslationCallback {
        void onSuccess(String translatedText);

        void onError(Throwable t);
    }

    /**
     * Переводит текст в выбранный язык интерфейса. Источник определяется по самому тексту, а не
     * предполагается заранее. Смешанные русско-английские описания разбиваются на фрагменты по
     * знакам конца предложения/двоеточию, чтобы русская часть не отправлялась в перевод как
     * английская (и наоборот).
     */
    public static void translateText(Context context, String text, TranslationCallback callback) {
        if (callback == null) return;
        if (text == null || text.trim().isEmpty()) {
            callback.onSuccess(text == null ? "" : text);
            return;
        }

        String targetLanguage =
                "en".equalsIgnoreCase(LanguageManager.getLanguage(context)) ? "en" : "ru";
        String[] parts = text.split("(?<=[.!?;:])\\s+", -1);
        String[] translatedParts = new String[parts.length];
        AtomicInteger remaining = new AtomicInteger(parts.length);

        for (int i = 0; i < parts.length; i++) {
            final int index = i;
            final String part = parts[i];
            translatedParts[index] = part;
            String sourceLanguage = detectSourceLanguage(part);

            if (sourceLanguage == null || sourceLanguage.equals(targetLanguage)) {
                if (remaining.decrementAndGet() == 0) {
                    callback.onSuccess(joinParts(translatedParts));
                }
                continue;
            }

            String langPair = sourceLanguage + "|" + targetLanguage;
            MyMemoryClient.getApi()
                    .translateText(part, langPair, APP_EMAIL)
                    .enqueue(
                            new Callback<MyMemoryResponse>() {
                                @Override
                                public void onResponse(
                                        Call<MyMemoryResponse> call,
                                        Response<MyMemoryResponse> response) {
                                    if (response.isSuccessful()
                                            && response.body() != null
                                            && response.body().getResponseData() != null) {
                                        String value =
                                                response.body()
                                                        .getResponseData()
                                                        .getTranslatedText();
                                        if (value != null
                                                && !value.trim().isEmpty()
                                                && !value.toLowerCase(Locale.ROOT)
                                                        .contains("mymemory warning")) {
                                            translatedParts[index] = value.trim();
                                        }
                                    } else {
                                        Log.e(
                                                TAG,
                                                "MyMemory HTTP "
                                                        + response.code()
                                                        + " for "
                                                        + langPair);
                                    }
                                    if (remaining.decrementAndGet() == 0) {
                                        callback.onSuccess(joinParts(translatedParts));
                                    }
                                }

                                @Override
                                public void onFailure(Call<MyMemoryResponse> call, Throwable t) {
                                    Log.e(TAG, "MyMemory translation failed: " + t.getMessage(), t);
                                    if (remaining.decrementAndGet() == 0) {
                                        callback.onSuccess(joinParts(translatedParts));
                                    }
                                }
                            });
        }
    }

    private static String detectSourceLanguage(String text) {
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

    private static String joinParts(String... parts) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) result.append(' ');
            result.append(parts[i] == null ? "" : parts[i]);
        }
        return result.toString();
    }

    public static void translateText(String text, TranslationCallback callback) {
        translateText(null, text, callback);
    }
}
