package com.example.pawinder_11.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.example.pawinder_11.BuildConfig;
import com.example.pawinder_11.R;
import com.example.pawinder_11.ui.auth.LoginActivity;
import com.example.pawinder_11.ui.favorites.FavoritesFragment;
import com.example.pawinder_11.ui.feed.FeedFragment;
import com.example.pawinder_11.ui.swipe.SwipeFragment;
import com.example.pawinder_11.utils.AppInfo;
import com.example.pawinder_11.utils.ReglamentReader;
import com.example.pawinder_11.utils.SessionManager;
import com.example.pawinder_11.utils.UiText;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigation;

    // 0 — Лента
    // 1 — Свайпы
    // 2 — Избранное
    private static final int PAGE_FEED = 0;
    private static final int PAGE_SWIPE = 1;
    private static final int PAGE_FAVORITES = 2;

    private static final String STATE_PAGE = "main_page";
    private int currentPage = PAGE_FEED;

    @Override
    protected void onResume() {
        super.onResume();
        com.example.pawinder_11.api.ApiClient.onSignInRequired(
                () -> runOnUiThread(this::recheckSession));
        recheckSession();
    }

    private void recheckSession() {
        if (isFinishing() || SessionManager.isLoggedIn(this)) return;
        startActivity(
                new Intent(this, LoginActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
        finish();
    }

    @Override
    protected void onPause() {
        com.example.pawinder_11.api.ApiClient.onSignInRequired(null);
        super.onPause();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Не вошли — отправляем на экран входа
        if (!SessionManager.isLoggedIn(this)) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        Log.i("PawinderApp", "Запуск приложения");
        Log.i("PawinderApp", "Server URL: " + BuildConfig.SERVER_BASE_URL);
        Log.i("PawinderApp", "App version: " + AppInfo.format());
        setContentView(R.layout.activity_main);

        ReglamentReader.showReglament(this);

        bottomNavigation = findViewById(R.id.bottom_navigation);

        // Нижняя навигация переводится в соответствии с выбранным языком.
        // Кнопка смены языка находится только в карточке профиля.
        UiText.applyMenu(this, bottomNavigation.getMenu());

        // Preserve the FragmentManager-restored screen; the menu mirrors its state.
        Fragment restored = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        int fallback =
                savedInstanceState == null
                        ? PAGE_FEED
                        : savedInstanceState.getInt(STATE_PAGE, PAGE_FEED);
        currentPage = pageFor(restored, fallback);
        bottomNavigation.setSaveEnabled(false);
        bottomNavigation.setSelectedItemId(itemForPage(currentPage));
        if (restored == null) openFragment(fragmentFor(currentPage));

        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            int page;
            if (id == R.id.nav_feed) page = PAGE_FEED;
            else if (id == R.id.nav_swipe) page = PAGE_SWIPE;
            else if (id == R.id.nav_favorites) page = PAGE_FAVORITES;
            else return false;
            int previousPage = currentPage;
            currentPage = page;
            Fragment visible =
                    getSupportFragmentManager().findFragmentById(R.id.fragment_container);
            if (previousPage != page || pageFor(visible, -1) != page)
                openFragment(fragmentFor(page));
            return true;
        });

        // Кнопка "Назад"
        getOnBackPressedDispatcher()
                .addCallback(
                        this,
                        new OnBackPressedCallback(true) {

                            @Override
                            public void handleOnBackPressed() {

                                if (currentPage == PAGE_FAVORITES) {

                                    // Избранное → Свайпы
                                    currentPage = 1;

                                    bottomNavigation.setSelectedItemId(R.id.nav_swipe);

                                } else if (currentPage == PAGE_SWIPE) {

                                    // Свайпы → Лента
                                    currentPage = 0;

                                    bottomNavigation.setSelectedItemId(R.id.nav_feed);

                                } else {

                                    // Лента → выход
                                    finish();
                                }
                            }
                        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(STATE_PAGE, currentPage);
        super.onSaveInstanceState(outState);
    }

    private static int pageFor(Fragment fragment, int fallback) {
        if (fragment instanceof FeedFragment) return PAGE_FEED;
        if (fragment instanceof SwipeFragment) return PAGE_SWIPE;
        if (fragment instanceof FavoritesFragment) return PAGE_FAVORITES;
        return fallback;
    }

    private static int itemForPage(int page) {
        if (page == PAGE_SWIPE) return R.id.nav_swipe;
        if (page == PAGE_FAVORITES) return R.id.nav_favorites;
        return R.id.nav_feed;
    }

    private static Fragment fragmentFor(int page) {
        if (page == PAGE_SWIPE) return new SwipeFragment();
        if (page == PAGE_FAVORITES) return new FavoritesFragment();
        return new FeedFragment();
    }

    /**
     * Вызывается из профиля после смены языка: обновляет всё, что принадлежит самой Activity
     * (нижняя навигация). Остальные экраны создаются заново при переходе по вкладкам и сами читают
     * выбранный язык.
     */
    public void onLanguageChanged() {
        if (bottomNavigation != null) {
            UiText.applyMenu(this, bottomNavigation.getMenu());
        }
    }

    private void openFragment(Fragment fragment) {

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }
}
