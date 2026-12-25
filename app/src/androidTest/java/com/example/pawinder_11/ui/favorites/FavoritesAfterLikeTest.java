package com.example.pawinder_11.ui.favorites;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pawinder_11.R;
import com.example.pawinder_11.api.ApiClient;
import com.example.pawinder_11.ui.main.MainActivity;
import com.example.pawinder_11.utils.LanguageManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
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
public class FavoritesAfterLikeTest {
    private static final String PET =
            "{\"id\":41,\"name\":\"41\",\"shelter\":{\"address\":\"Тестовая улица, 7\"}}";

    @Test
    public void opensFavoritesBeforeLikeResponseWithNoProfileAvatar() throws Exception {
        // An earlier click is persisted locally, so isolate swipe history between runs.
        int userId =
                java.util.concurrent.ThreadLocalRandom.current()
                        .nextInt(1000000000, Integer.MAX_VALUE);
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences session = context.getSharedPreferences("session", Context.MODE_PRIVATE);
        int previousUser = session.getInt("userId", -1);
        boolean hadServerSession = session.contains("serverSession");
        boolean previousServerSession = session.getBoolean("serverSession", false);
        int previousAvatar = session.getInt("avatarId", -1);
        String previousLanguage = LanguageManager.getLanguage(context);
        Field retrofit = ApiClient.class.getDeclaredField("retrofit");
        retrofit.setAccessible(true);
        Object previous = retrofit.get(null);
        CountDownLatch liked = new CountDownLatch(1);
        CountDownLatch favoritesFetched = new CountDownLatch(1);
        AtomicBoolean clicked = new AtomicBoolean();
        AtomicInteger likeRequests = new AtomicInteger();

        // Simulate persistence before the POST response; never talk to the live backend.
        OkHttpClient client =
                new OkHttpClient.Builder()
                        .addInterceptor(chain -> {
                            String body = "[]";
                            int status = 200;
                            String userPath = "/api/users/" + userId;
                            okhttp3.Request request = chain.request();
                            String path = request.url().encodedPath();
                            if (path.equals("/api/pets")
                                    && "0".equals(request.url().queryParameter("page"))) {
                                body = "[" + PET + "]";
                            } else if (path.equals(userPath + "/favorites/41")
                                    && request.method().equals("POST")) {
                                likeRequests.incrementAndGet();
                                liked.countDown();
                                await(favoritesFetched);
                                status = 201;
                                body = PET;
                            } else if (path.equals(userPath + "/favorites") && clicked.get()) {
                                await(liked);
                                body = "[" + PET + "]";
                                favoritesFetched.countDown();
                            } else if (path.equals(userPath)) {
                                body =
                                        "{\"name\":\"Иван\",\"surname\":\"Иванов\",\"id_avatar\":null}";
                            }
                            return new okhttp3.Response.Builder()
                                    .request(request)
                                    .protocol(Protocol.HTTP_1_1)
                                    .code(status)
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
        session.edit()
                .putBoolean("serverSession", false)
                .putInt("userId", userId)
                .remove("avatarId")
                .commit();
        LanguageManager.setLanguage(context, "ru");
        try (ActivityScenario<MainActivity> scenario =
                ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(a -> tabs(a).setSelectedItemId(R.id.nav_swipe));
            waitFor(scenario, a -> textEquals(a.findViewById(R.id.tvPetName), "41"));
            scenario.onActivity(a -> {
                clicked.set(true);
                assertTrue(a.findViewById(R.id.btnLike).performClick());
                tabs(a).setSelectedItemId(R.id.nav_favorites);
            });
            waitFor(
                    scenario,
                    a ->
                            textEquals(a.findViewById(R.id.tvName), "Иван")
                                    && textEquals(a.findViewById(R.id.tvFavName), "41"));
            scenario.onActivity(a -> {
                assertEquals(R.id.nav_favorites, tabs(a).getSelectedItemId());
                LinearLayout list = a.findViewById(R.id.favoritesList);
                assertEquals(1, list.getChildCount());
            });
            assertEquals(1, likeRequests.get());
            waitFor(
                    scenario,
                    a ->
                            textEquals(
                                    a.findViewById(R.id.tvFavShelterInfo),
                                    "Адрес: Тестовая улица, 7"));
            switchLanguage(scenario, "en");
            waitFor(
                    scenario,
                    a ->
                            textEquals(
                                    a.findViewById(R.id.tvFavShelterInfo),
                                    "Address: Testovaya ulitsa, 7"));
            switchLanguage(scenario, "ru");
            waitFor(
                    scenario,
                    a ->
                            textEquals(
                                    a.findViewById(R.id.tvFavShelterInfo),
                                    "Адрес: Тестовая улица, 7"));
        } finally {
            retrofit.set(null, previous);
            SharedPreferences.Editor restore = session.edit();
            if (previousUser == -1) restore.remove("userId");
            else restore.putInt("userId", previousUser);
            if (previousAvatar == -1) restore.remove("avatarId");
            else restore.putInt("avatarId", previousAvatar);
            if (hadServerSession) restore.putBoolean("serverSession", previousServerSession);
            else restore.remove("serverSession");
            restore.commit();
            LanguageManager.setLanguage(context, previousLanguage);
        }
    }

    private static void switchLanguage(ActivityScenario<MainActivity> scenario, String language) {
        scenario.onActivity(a -> {
            LanguageManager.setLanguage(a, language);
            a.onLanguageChanged();
            FavoritesFragment favorites =
                    (FavoritesFragment)
                            a.getSupportFragmentManager().findFragmentById(R.id.fragment_container);
            favorites.refreshLanguage();
        });
    }

    private static void await(CountDownLatch latch) throws java.io.IOException {
        try {
            if (!latch.await(5, TimeUnit.SECONDS))
                throw new java.io.IOException("Test request timed out");
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new java.io.IOException(error);
        }
    }

    private static BottomNavigationView tabs(MainActivity activity) {
        return activity.findViewById(R.id.bottom_navigation);
    }

    private static boolean textEquals(TextView view, String text) {
        return view != null && text.contentEquals(view.getText());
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
