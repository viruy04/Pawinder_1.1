package com.example.pawinder_11.utils;

import android.content.Context;
import android.content.SharedPreferences;
import com.example.pawinder_11.api.ApiClient;
import com.example.pawinder_11.model.User;

/** Хранит id вошедшего пользователя на устройстве. */
public class SessionManager {

    private static final String PREFS_NAME = "session";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_NICKNAME = "nickname";
    private static final String KEY_AVATAR_ID = "avatarId";

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static void save(Context c, User user) {
        ApiClient.signedIn();
        prefs(c).edit()
                .putBoolean("serverSession", ApiClient.hasSession())
                .putInt(KEY_USER_ID, user.getId())
                .putString(KEY_NICKNAME, user.getNickname())
                .apply();
    }

    public static void saveAvatarId(Context c, int avatarId) {
        if (c != null) {
            prefs(c).edit().putInt(KEY_AVATAR_ID, avatarId).apply();
        }
    }

    public static int getAvatarId(Context c) {
        if (c == null) return -1;
        return prefs(c).getInt(KEY_AVATAR_ID, -1);
    }

    public static int getUserId(Context c) {
        return prefs(c).getInt(KEY_USER_ID, -1);
    }

    public static String getNickname(Context c) {
        return prefs(c).getString(KEY_NICKNAME, "");
    }

    public static boolean isLoggedIn(Context c) {
        return !ApiClient.requiresSignIn()
                && getUserId(c) != -1
                && (!prefs(c).getBoolean("serverSession", false) || ApiClient.hasSession());
    }

    public static void logout(Context c) {
        ApiClient.endSession();
        prefs(c).edit().clear().apply();
    }
}
