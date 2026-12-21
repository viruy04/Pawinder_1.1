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

    private int currentPage = PAGE_FEED;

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

        // FragmentManager already restores the current screen on recreation.
        Fragment restored = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (restored instanceof FavoritesFragment) {
            currentPage = PAGE_FAVORITES;
            bottomNavigation.setSelectedItemId(R.id.nav_favorites);
        } else if (restored instanceof SwipeFragment) {
            currentPage = PAGE_SWIPE;
            bottomNavigation.setSelectedItemId(R.id.nav_swipe);
        } else {
            if (restored == null) openFragment(new FeedFragment());
            bottomNavigation.setSelectedItemId(R.id.nav_feed);
        }

        // Нижняя навигация
        bottomNavigation.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_feed) {

                currentPage = PAGE_FEED;
                openFragment(new FeedFragment());

            } else if (item.getItemId() == R.id.nav_swipe) {

                currentPage = PAGE_SWIPE;
                openFragment(new SwipeFragment());

            } else if (item.getItemId() == R.id.nav_favorites) {

                currentPage = PAGE_FAVORITES;
                openFragment(new FavoritesFragment());

            } else {
                return false;
            }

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
                                    bottomNavigation.setSelectedItemId(R.id.nav_swipe);

                                } else if (currentPage == PAGE_SWIPE) {

                                    // Свайпы → Лента
                                    bottomNavigation.setSelectedItemId(R.id.nav_feed);

                                } else {

                                    // Лента → выход
                                    finish();
                                }
                            }
                        });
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
