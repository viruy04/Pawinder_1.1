package com.example.pawinder_11.ui;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;
import com.example.pawinder_11.R;
import com.example.pawinder_11.api.ApiClient;
import com.example.pawinder_11.ui.main.MainActivity;
import com.example.pawinder_11.utils.LanguageManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.lang.reflect.Field;
import java.net.UnknownHostException;
import java.util.Collections;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.ResponseBody;
import org.junit.Test;
import org.junit.runner.RunWith;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

@RunWith(AndroidJUnit4.class)
public class LoadRetryTest {
    private static final String OFFLINE = "Нет связи с сервером";
    private static final String CATALOG =
            "[{\"id\":81,\"name\":\"Собака\",\"type\":{\"typeName\":\"Собака\"}},"
                    + "{\"id\":82,\"name\":\"Пропущенный кот\",\"type\":{\"typeName\":\"Кошка\"}},"
                    + "{\"id\":83,\"name\":\"Новый кот\",\"type\":{\"typeName\":\"Кошка\"}}]";

    @Test
    public void retriesThreeScreensWithoutLosingSwipeFiltersOrHistory() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences session = context.getSharedPreferences("session", Context.MODE_PRIVATE);
        SharedPreferences history =
                context.getSharedPreferences("smart_pet_recommendations", Context.MODE_PRIVATE);
        int userId = ThreadLocalRandom.current().nextInt(1000000000, Integer.MAX_VALUE);
        String userKey = "user_" + userId + "_";
        int previousUser = session.getInt("userId", -1);
        boolean hadServerSession = session.contains("serverSession");
        boolean previousServerSession = session.getBoolean("serverSession", false);
        String previousLanguage = LanguageManager.getLanguage(context);
        Field retrofit = ApiClient.class.getDeclaredField("retrofit");
        retrofit.setAccessible(true);
        Object previous = retrofit.get(null);
        AtomicBoolean feedOnline = new AtomicBoolean();
        AtomicBoolean feedEmpty = new AtomicBoolean(true);
        AtomicBoolean swipeOnline = new AtomicBoolean();
        AtomicBoolean profileOnline = new AtomicBoolean();
        OkHttpClient client =
                new OkHttpClient.Builder()
                        .addInterceptor(chain -> {
                            okhttp3.Request request = chain.request();
                            String path = request.url().encodedPath();
                            String body = "[]";
                            if (path.equals("/api/pets")) {
                                boolean swipe = "30".equals(request.url().queryParameter("size"));
                                if (!(swipe ? swipeOnline : feedOnline).get())
                                    throw new UnknownHostException("Synthetic network outage");
                                if ("0".equals(request.url().queryParameter("page"))
                                        && (swipe || !feedEmpty.get())) body = CATALOG;
                            } else if (path.equals("/api/users/" + userId + "/favorites")) {
                                if (!profileOnline.get())
                                    throw new UnknownHostException("Synthetic network outage");
                            } else if (path.equals("/api/users/" + userId)) {
                                if (!profileOnline.get())
                                    throw new UnknownHostException("Synthetic network outage");
                                body =
                                        "{\"name\":\"Иван\",\"surname\":\"Иванов\",\"id_avatar\":null}";
                            }
                            return new okhttp3.Response.Builder()
                                    .request(request)
                                    .protocol(Protocol.HTTP_1_1)
                                    .code(200)
                                    .message("OK")
                                    .body(
                                            ResponseBody.create(
                                                    MediaType.parse("application/json"), body))
                                    .build();
                        })
                        .build();

        retrofit.set(
                null,
                new Retrofit.Builder()
                        .baseUrl("https://pawinder.test/")
                        .client(client)
                        .addConverterFactory(GsonConverterFactory.create())
                        .build());
        // The intercepted fixture has no server session cookie.
        session.edit().putBoolean("serverSession", false).putInt("userId", userId).commit();
        history.edit()
                .putString(userKey + "filter_type", "Кошки")
                .putStringSet(userKey + "swipe_seen_ids", Collections.singleton("82"))
                .commit();
        LanguageManager.setLanguage(context, "ru");
        try (ActivityScenario<MainActivity> scenario =
                ActivityScenario.launch(MainActivity.class)) {
            waitFor(
                    scenario,
                    a -> text(a, R.id.feedLoadMessage, OFFLINE) && shown(a, R.id.btnRetryFeed));
            retry(scenario, R.id.btnRetryFeed, feedOnline);
            waitFor(
                    scenario,
                    a ->
                            text(a, R.id.feedLoadMessage, "Список питомцев пуст")
                                    && !shown(a, R.id.btnRetryFeed));

            open(scenario, R.id.nav_swipe);
            waitFor(
                    scenario,
                    a ->
                            text(a, R.id.tvSwipeEmpty, OFFLINE)
                                    && shown(a, R.id.btnRetrySwipe)
                                    && !shown(a, R.id.btnRestartSwipes));
            scenario.onActivity(a -> {
                TextView label = a.findViewById(R.id.tvSwipeEmpty);
                android.view.View retry = a.findViewById(R.id.btnRetrySwipe);
                int gap = Math.round(16 * a.getResources().getDisplayMetrics().density);
                assertTrue(retry.getTop() - label.getBottom() >= gap);
                assertTrue(label.getCurrentTextColor() == android.graphics.Color.BLACK);
            });
            retry(scenario, R.id.btnRetrySwipe, swipeOnline);
            // The dog is excluded by the current filter and the first cat is in the skip history.
            waitFor(
                    scenario,
                    a -> text(a, R.id.tvPetName, "Новый кот") && !shown(a, R.id.btnRetrySwipe));

            open(scenario, R.id.nav_favorites);
            waitFor(
                    scenario,
                    a ->
                            text(a, R.id.tvName, "—")
                                    && shown(a, R.id.btnRetryProfile)
                                    && favoritesErrorVisible(a));
            retry(scenario, R.id.btnRetryProfile, profileOnline);
            waitFor(scenario, a -> text(a, R.id.tvName, "Иван") && !shown(a, R.id.btnRetryProfile));

            feedEmpty.set(false);
            feedOnline.set(false);
            open(scenario, R.id.nav_feed);
            waitFor(
                    scenario,
                    a -> text(a, R.id.feedLoadMessage, OFFLINE) && shown(a, R.id.btnRetryFeed));
            retry(scenario, R.id.btnRetryFeed, feedOnline);
            waitFor(
                    scenario,
                    a -> {
                        ViewPager2 pager = a.findViewById(R.id.viewPagerFeed);
                        return pager != null
                                && pager.getAdapter() != null
                                && pager.getAdapter().getItemCount() == 3
                                && !shown(a, R.id.btnRetryFeed);
                    });
        } finally {
            retrofit.set(null, previous);
            SharedPreferences.Editor restore = session.edit();
            if (previousUser == -1) restore.remove("userId");
            else restore.putInt("userId", previousUser);
            if (hadServerSession) restore.putBoolean("serverSession", previousServerSession);
            else restore.remove("serverSession");
            restore.commit();
            history.edit()
                    .remove(userKey + "filter_type")
                    .remove(userKey + "swipe_seen_ids")
                    .remove(userKey + "swipe_liked_ids")
                    .commit();
            LanguageManager.setLanguage(context, previousLanguage);
        }
    }

    private static void retry(
            ActivityScenario<MainActivity> scenario, int id, AtomicBoolean online) {
        online.set(true);
        scenario.onActivity(a -> assertTrue(a.findViewById(id).performClick()));
    }

    private static void open(ActivityScenario<MainActivity> scenario, int id) {
        scenario.onActivity(a ->
                ((BottomNavigationView) a.findViewById(R.id.bottom_navigation))
                        .setSelectedItemId(id));
    }

    private static boolean favoritesErrorVisible(MainActivity activity) {
        LinearLayout list = activity.findViewById(R.id.favoritesList);
        return list != null
                && list.getChildCount() == 1
                && list.getChildAt(0) instanceof TextView
                && OFFLINE.contentEquals(((TextView) list.getChildAt(0)).getText())
                && ((TextView) list.getChildAt(0)).getCurrentTextColor()
                        == android.graphics.Color.BLACK;
    }

    private static boolean shown(MainActivity activity, int id) {
        android.view.View v = activity.findViewById(id);
        return v != null && v.isShown();
    }

    private static boolean text(MainActivity activity, int id, String expected) {
        TextView v = activity.findViewById(id);
        return v != null && v.isShown() && expected.contentEquals(v.getText());
    }

    private static void waitFor(
            ActivityScenario<MainActivity> scenario, Predicate<MainActivity> condition) {
        AtomicBoolean met = new AtomicBoolean();
        for (int i = 0; i < 100 && !met.get(); i++) {
            scenario.onActivity(a -> met.set(condition.test(a)));
            if (!met.get()) SystemClock.sleep(50);
        }
        assertTrue("Expected UI state was not reached", met.get());
    }
}
