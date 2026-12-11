package com.example.pawinder_11.utils;

import android.content.Context;
import android.util.Log;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class ReglamentReader {

    private static final String TAG = "REGLAMENT";
    private static final String SEPARATOR = "========================================";

    public static void showReglament(Context context) {

        try (InputStream inputStream = context.getAssets().open("REGLAMENT.txt");
                BufferedReader reader =
                        new BufferedReader(
                                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {

            Log.i(TAG, SEPARATOR);
            Log.i(TAG, "        РЕГЛАМЕНТ РАБОТЫ КОМАНДЫ");
            Log.i(TAG, SEPARATOR);

            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                Log.i(TAG, line);
            }

            Log.i(TAG, SEPARATOR);

        } catch (IOException e) {

            Log.e(TAG, "Файл регламента не найден", e);
        }
    }
}
