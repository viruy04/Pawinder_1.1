package com.example.pawinder_11.utils;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import com.example.pawinder_11.api.MyMemoryClient;
import com.example.pawinder_11.model.MyMemoryResponse;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TranslationManager {

    private static final String APP_EMAIL = "pawinder.app@gmail.com";
    private static final String TAG = "TranslationManager";
    private static final TranslationRequests REQUESTS = new TranslationRequests();

    public interface TranslationCallback {
        void onSuccess(String translatedText);

        void onError(Throwable t);
    }

    /** A cached/known value is shown immediately; only unknown values need a placeholder. */
    public static String initialText(Context context, String text) {
        String known = preview(context, text);
        return known != null ? known : UiText.t(context, "Перевод…");
    }

    private static String preview(Context context, String text) {
        if (text == null || text.trim().isEmpty()) return text == null ? "" : text;
        String known = UiText.lookup(context, text);
        if (known != null) return known;
        String target = UiText.isEnglish(context) ? "en" : "ru";
        TranslationRequests.Store disk = context == null ? null : new TranslationStore(context);
        List<String> pieces = TranslationChunks.split(text, target);
        String[] result = pieces.toArray(new String[0]);
        boolean changed = false;
        for (int i = 0; i < result.length; i++) {
            String source = TranslationChunks.detect(result[i]);
            if (source == null || source.equals(target)) continue;
            String value = REQUESTS.cached(source + "|" + target + "|" + result[i], disk);
            if (value == null) return null;
            result[i] = value;
            changed = true;
        }
        return changed ? String.join(" ", result) : text;
    }

    public static void translateForDisplay(
            Context context, String text, TranslationCallback callback) {
        if (callback == null) return;
        String ready = preview(context, text);
        if (ready != null) {
            callback.onSuccess(ready);
            return;
        }
        String unavailable = UiText.t(context, "Перевод недоступен. Оригинал:") + "\n" + text;
        Handler handler = new Handler(Looper.getMainLooper());
        Runnable fallback = () -> callback.onSuccess(unavailable);
        // Includes time waiting in the HTTP dispatcher, not only the active network call.
        handler.postDelayed(fallback, 12000L);
        translate(
                context,
                text,
                (result, failed) -> {
                    handler.removeCallbacks(fallback);
                    callback.onSuccess(failed ? unavailable : result);
                });
    }

    public static void translateText(Context context, String text, TranslationCallback callback) {
        if (callback != null)
            translate(context, text, (result, failed) -> callback.onSuccess(result));
    }

    @FunctionalInterface
    private interface Result {
        void finish(String text, boolean failed);
    }

    private static void translate(Context context, String text, Result callback) {
        String ready = preview(context, text);
        if (ready != null) {
            callback.finish(ready, false);
            return;
        }
        String targetLanguage = UiText.isEnglish(context) ? "en" : "ru";
        TranslationRequests.Store disk = context == null ? null : new TranslationStore(context);
        List<String> parts = TranslationChunks.split(text, targetLanguage);
        String[] result = parts.toArray(new String[0]);
        AtomicInteger remaining = new AtomicInteger(result.length);
        AtomicBoolean failed = new AtomicBoolean();
        for (int i = 0; i < result.length; i++) {
            final int index = i;
            String part = result[i];
            String source = TranslationChunks.detect(part);
            Consumer<String> completed =
                    value -> {
                        if (value == null) {
                            failed.set(true);
                            result[index] = part;
                        } else {
                            result[index] = value;
                        }
                        if (remaining.decrementAndGet() == 0)
                            callback.finish(String.join(" ", result), failed.get());
                    };
            if (source == null || targetLanguage.equals(source)) {
                completed.accept(part);
            } else {
                String langPair = source + "|" + targetLanguage;
                REQUESTS.get(
                        langPair + "|" + part,
                        disk,
                        done -> request(part, langPair, done),
                        completed);
            }
        }
    }

    private static void request(String part, String langPair, Consumer<String> done) {
        MyMemoryClient.getApi()
                .translateText(part, langPair, APP_EMAIL)
                .enqueue(
                        new Callback<MyMemoryResponse>() {
                            @Override
                            public void onResponse(
                                    Call<MyMemoryResponse> call,
                                    Response<MyMemoryResponse> response) {
                                MyMemoryResponse body = response.body();
                                String value =
                                        response.isSuccessful()
                                                        && body != null
                                                        && body.getResponseStatus() == 200
                                                        && body.getResponseData() != null
                                                ? body.getResponseData().getTranslatedText()
                                                : null;
                                if (value == null
                                        || value.trim().equals(part.trim())
                                        || value.trim().isEmpty()
                                        || value.toLowerCase(Locale.ROOT)
                                                .contains("mymemory warning")) {
                                    done.accept(null);
                                } else {
                                    done.accept(value.trim());
                                }
                            }

                            @Override
                            public void onFailure(Call<MyMemoryResponse> call, Throwable t) {
                                Log.e(TAG, "MyMemory translation failed", t);
                                done.accept(null);
                            }
                        });
    }

    public static void translateText(String text, TranslationCallback callback) {
        translateText(null, text, callback);
    }
}
