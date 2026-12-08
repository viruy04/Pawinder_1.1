package com.example.pawinder_11.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import com.example.pawinder_11.BuildConfig;
import com.example.pawinder_11.R;
import com.example.pawinder_11.ui.auth.LoginActivity;
import com.example.pawinder_11.ui.favorites.FavoritesFragment;
import com.example.pawinder_11.ui.feed.FeedFragment;
import com.example.pawinder_11.ui.swipe.SwipeFragment;
import com.example.pawinder_11.utils.AppInfo;
import com.example.pawinder_11.utils.LanguageManager;
import com.example.pawinder_11.utils.ReglamentReader;
import com.example.pawinder_11.utils.SessionManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigation;

    // 0 — Лента
    // 1 — Свайпы
    // 2 — Избранное
    private int currentPage = 0;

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

        // Кнопка выбора языка в правом верхнем углу
        TextView btnLanguage = findViewById(R.id.btnLanguage);
        if (btnLanguage != null) {
            // Инициализируем язык из SharedPreferences
            String currentLang = LanguageManager.getLanguage(this);
            btnLanguage.setText(currentLang.toUpperCase(Locale.ROOT));

            btnLanguage.setOnClickListener(v -> {
                PopupMenu popup = new PopupMenu(this, v);
                popup.getMenu().add("Русский (RU)");
                popup.getMenu().add("English (EN)");

                popup.setOnMenuItemClickListener(item -> {
                    String selectedLang = item.getTitle().toString().contains("RU") ? "ru" : "en";

                    // Сохраняем язык
                    LanguageManager.setLanguage(this, selectedLang);
                    btnLanguage.setText(selectedLang.toUpperCase(Locale.ROOT));

                    // Находим ТЕКУЩИЙ открытый экран
                    Fragment currentFragment =
                            getSupportFragmentManager().findFragmentById(R.id.fragment_container);

                    // Вызываем обновление текста прямо на нем, НЕ сбрасывая карточку
                    if (currentFragment instanceof SwipeFragment) {
                        ((SwipeFragment) currentFragment).refreshLanguage();
                    } else if (currentFragment instanceof FeedFragment) {
                        ((FeedFragment) currentFragment).refreshLanguage();
                    } else if (currentFragment instanceof FavoritesFragment) {
                        ((FavoritesFragment) currentFragment).refreshLanguage();
                    }
                    return true;
                });

                popup.show();
            });
        }
        // При запуске открываем Ленту
        openFragment(new FeedFragment());
        bottomNavigation.setSelectedItemId(R.id.nav_feed);

        // Нижняя навигация
        bottomNavigation.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_feed) {

                currentPage = 0;
                openFragment(new FeedFragment());

            } else if (item.getItemId() == R.id.nav_swipe) {

                currentPage = 1;
                openFragment(new SwipeFragment());

            } else if (item.getItemId() == R.id.nav_favorites) {

                currentPage = 2;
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

                                if (currentPage == 2) {

                                    // Избранное → Свайпы
                                    currentPage = 1;

                                    bottomNavigation.setSelectedItemId(R.id.nav_swipe);

                                } else if (currentPage == 1) {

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

    private void openFragment(Fragment fragment) {

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }
}
