package com.example.pawinder_11.ui.favorites;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.Spinner;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pawinder_11.R;
import com.example.pawinder_11.api.ApiClient;
import com.example.pawinder_11.ui.main.MainActivity;
import com.example.pawinder_11.utils.LanguageManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.ResponseBody;
import okio.Buffer;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

@RunWith(AndroidJUnit4.class)
public class EditProfileRecreationTest {
    private static final String PROFILE =
            "{\"name\":\"Иван\",\"surname\":\"Иванов\",\"id_country\":1,\"id_city\":11,\"id_avatar\":1,\"city\":\"Москва\"}";
    private static final String SAVED_PROFILE =
            "{\"name\":\"Сохранённое имя\",\"surname\":\"Иванов\",\"id_country\":1,\"id_city\":11,\"id_avatar\":1,\"country\":\"Россия\",\"city\":\"Москва\"}";
    private static final String SECOND_COUNTRY = "{\"id_country\":2,\"country\":\"Другая страна\"}";
    private static final String FIRST_COUNTRY = "{\"id_country\":1,\"country\":\"Россия\"}";
    private static final String DRAFT_CITY = "{\"id_city\":23,\"city\":\"Город черновика\"}";
    private static final String OTHER_CITY = "{\"id_city\":24,\"city\":\"Другой город\"}";

    @Test
    public void preservesEditorAndItsDraftAfterRecreation() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences session = context.getSharedPreferences("session", Context.MODE_PRIVATE);
        int previousUser = session.getInt("userId", -1);
        boolean hadServerSession = session.contains("serverSession");
        boolean previousServerSession = session.getBoolean("serverSession", false);
        String previousLanguage = LanguageManager.getLanguage(context);
        Field retrofit = ApiClient.class.getDeclaredField("retrofit");
        retrofit.setAccessible(true);
        Object previous = retrofit.get(null);
        AtomicInteger countryReads = new AtomicInteger();
        AtomicInteger cityReads = new AtomicInteger();
        AtomicReference<String> savedBody = new AtomicReference<>();

        // Intercept every Pawinder API request: no account or live backend is used.
        OkHttpClient client =
                new OkHttpClient.Builder()
                        .addInterceptor(chain -> {
                            String body;
                            switch (chain.request().url().encodedPath()) {
                                case "/api/users/1":
                                    body = savedBody.get() == null ? PROFILE : SAVED_PROFILE;
                                    break;
                                case "/api/users/1/profile":
                                    Buffer buffer = new Buffer();
                                    chain.request().body().writeTo(buffer);
                                    savedBody.set(buffer.readUtf8());
                                    body = SAVED_PROFILE;
                                    break;
                                case "/api/countries":
                                    body =
                                            countryReads.incrementAndGet() % 2 == 1
                                                    ? "["
                                                            + FIRST_COUNTRY
                                                            + ","
                                                            + SECOND_COUNTRY
                                                            + "]"
                                                    : "["
                                                            + SECOND_COUNTRY
                                                            + ","
                                                            + FIRST_COUNTRY
                                                            + "]";
                                    break;
                                case "/api/countries/1/cities":
                                    body = "[{\"id_city\":11,\"city\":\"Москва\"}]";
                                    break;
                                case "/api/countries/2/cities":
                                    body =
                                            cityReads.incrementAndGet() % 2 == 1
                                                    ? "[" + DRAFT_CITY + "," + OTHER_CITY + "]"
                                                    : "[" + OTHER_CITY + "," + DRAFT_CITY + "]";
                                    break;
                                default:
                                    body = "[]";
                                    break;
                            }
                            return new okhttp3.Response.Builder()
                                    .request(chain.request())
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
        session.edit().putBoolean("serverSession", false).putInt("userId", 1).commit();
        LanguageManager.setLanguage(context, "ru");
        try (ActivityScenario<MainActivity> scenario =
                ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                BottomNavigationView tabs = activity.findViewById(R.id.bottom_navigation);
                tabs.setSelectedItemId(R.id.nav_favorites);
            });
            waitFor(scenario, a -> locationIs(a, "Москва"));
            openEditor(scenario);
            waitFor(scenario, a -> hasChoice(editor(a), R.id.spCountry, "Другая страна"));
            scenario.onActivity(a -> {
                AlertDialog dialog = editor(a);
                ((EditText) dialog.findViewById(R.id.etName)).setText("Черновик");
                ((EditText) dialog.findViewById(R.id.etSurname)).setText("Фамилия");
                select(dialog, R.id.spCountry, "Другая страна");
            });
            waitFor(scenario, a -> hasChoice(editor(a), R.id.spCity, "Город черновика"));
            scenario.onActivity(a -> select(editor(a), R.id.spCity, "Город черновика"));
            scenario.onActivity(
                    a -> a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
            waitFor(
                    scenario,
                    a ->
                            a.getResources().getConfiguration().orientation
                                    == Configuration.ORIENTATION_LANDSCAPE);
            assertRestored(scenario);

            // Constrain the height so the check also catches clipping on short screens.
            scenario.onActivity(a ->
                    editor(a)
                            .getWindow()
                            .setLayout(
                                    WindowManager.LayoutParams.MATCH_PARENT,
                                    Math.round(
                                            245 * a.getResources().getDisplayMetrics().density)));
            waitFor(scenario, a -> !fullyVisible(editor(a).findViewById(R.id.spCity)));
            scrollToField(scenario, R.id.spCountry);
            scrollToField(scenario, R.id.spCity);
            scenario.onActivity(a ->
                    assertTrue(fullyVisible(editor(a).getButton(AlertDialog.BUTTON_POSITIVE))));
            scenario.onActivity(
                    a -> a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
            waitFor(
                    scenario,
                    a ->
                            a.getResources().getConfiguration().orientation
                                    == Configuration.ORIENTATION_PORTRAIT);
            assertRestored(scenario);

            scenario.onActivity(
                    a -> editor(a).getButton(AlertDialog.BUTTON_NEGATIVE).performClick());
            waitFor(scenario, a -> editor(a) == null);
            assertEquals(null, savedBody.get());
            openEditor(scenario);
            waitFor(scenario, a -> "Москва".equals(selection(editor(a), R.id.spCity)));
            scenario.onActivity(a -> {
                AlertDialog dialog = editor(a);
                assertEquals(
                        "Иван", ((EditText) dialog.findViewById(R.id.etName)).getText().toString());
                ((EditText) dialog.findViewById(R.id.etName)).setText("Сохранённое имя");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            });
            waitFor(scenario, a -> savedBody.get() != null);
            JSONObject payload = new JSONObject(savedBody.get());
            assertEquals("Сохранённое имя", payload.getString("name"));
            assertEquals(11, payload.getInt("id_city"));
            waitFor(scenario, a -> locationIs(a, "Россия, Москва"));
            scenario.recreate();
            waitFor(scenario, a -> locationIs(a, "Россия, Москва"));
        } finally {
            retrofit.set(null, previous);
            SharedPreferences.Editor restore = session.edit();
            if (previousUser == -1) restore.remove("userId");
            else restore.putInt("userId", previousUser);
            if (hadServerSession) restore.putBoolean("serverSession", previousServerSession);
            else restore.remove("serverSession");
            restore.commit();
            LanguageManager.setLanguage(context, previousLanguage);
        }
    }

    private static boolean locationIs(MainActivity activity, String expected) {
        android.widget.TextView location = activity.findViewById(R.id.tvCountry);
        return location != null && expected.contentEquals(location.getText());
    }

    private static void scrollToField(ActivityScenario<MainActivity> scenario, int id) {
        scenario.onActivity(a -> {
            View field = editor(a).findViewById(id);
            Rect bounds = new Rect();
            field.getDrawingRect(bounds);
            field.requestRectangleOnScreen(bounds, true);
        });
        waitFor(scenario, a -> fullyVisible(editor(a).findViewById(id)));
    }

    private static boolean fullyVisible(View view) {
        Rect visible = new Rect();
        return view != null
                && view.isShown()
                && view.getGlobalVisibleRect(visible)
                && visible.height() >= view.getHeight();
    }

    private static void openEditor(ActivityScenario<MainActivity> scenario) {
        waitFor(
                scenario,
                a ->
                        a.findViewById(R.id.tvName) instanceof android.widget.TextView
                                && "Иван"
                                        .contentEquals(
                                                ((android.widget.TextView)
                                                                a.findViewById(R.id.tvName))
                                                        .getText()));
        scenario.onActivity(a -> a.findViewById(R.id.btnEditProfile).performClick());
        waitFor(scenario, a -> editor(a) != null);
    }

    private static void assertRestored(ActivityScenario<MainActivity> scenario) {
        waitFor(scenario, a -> "Город черновика".equals(selection(editor(a), R.id.spCity)));
        scenario.onActivity(a -> {
            BottomNavigationView tabs = a.findViewById(R.id.bottom_navigation);
            assertEquals(R.id.nav_favorites, tabs.getSelectedItemId());
            AlertDialog dialog = editor(a);
            assertNotNull(dialog);
            assertEquals(
                    "Черновик", ((EditText) dialog.findViewById(R.id.etName)).getText().toString());
            assertEquals(
                    "Фамилия",
                    ((EditText) dialog.findViewById(R.id.etSurname)).getText().toString());
            assertEquals("Другая страна", selection(dialog, R.id.spCountry));
        });
    }

    private static AlertDialog editor(MainActivity activity) {
        androidx.fragment.app.Fragment screen =
                activity.getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (!(screen instanceof FavoritesFragment)) return null;
        EditProfileDialog fragment =
                (EditProfileDialog)
                        screen.getChildFragmentManager().findFragmentByTag(EditProfileDialog.TAG);
        return fragment == null ? null : (AlertDialog) fragment.getDialog();
    }

    private static Object selection(AlertDialog dialog, int id) {
        if (dialog == null) return null;
        Spinner spinner = dialog.findViewById(id);
        return spinner == null ? null : spinner.getSelectedItem();
    }

    private static boolean hasChoice(AlertDialog dialog, int id, String label) {
        if (dialog == null) return false;
        Spinner spinner = dialog.findViewById(id);
        if (spinner == null) return false;
        for (int i = 0; i < spinner.getCount(); i++) {
            if (label.equals(spinner.getItemAtPosition(i))) return true;
        }
        return false;
    }

    private static void select(AlertDialog dialog, int id, String label) {
        Spinner spinner = dialog.findViewById(id);
        for (int i = 0; i < spinner.getCount(); i++) {
            if (label.equals(spinner.getItemAtPosition(i))) {
                spinner.setSelection(i);
                return;
            }
        }
        throw new AssertionError("Missing choice: " + label);
    }

    private static void waitFor(
            ActivityScenario<MainActivity> scenario, Predicate<MainActivity> condition) {
        AtomicBoolean met = new AtomicBoolean();
        for (int i = 0; i < 80 && !met.get(); i++) {
            scenario.onActivity(activity -> met.set(condition.test(activity)));
            if (!met.get()) SystemClock.sleep(50);
        }
        assertTrue("Expected UI state was not reached", met.get());
    }
}
