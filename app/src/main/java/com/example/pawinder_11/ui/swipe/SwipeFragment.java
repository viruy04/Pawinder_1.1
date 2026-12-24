package com.example.pawinder_11.ui.swipe;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.example.pawinder_11.R;
import com.example.pawinder_11.api.ApiClient;
import com.example.pawinder_11.model.Pet;
import com.example.pawinder_11.ui.pet.PetDetailsActivity;
import com.example.pawinder_11.utils.CustomToast;
import com.example.pawinder_11.utils.SessionManager;
import com.example.pawinder_11.utils.TranslationManager;
import com.example.pawinder_11.utils.UiText;
import com.google.android.material.button.MaterialButton;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SwipeFragment extends Fragment {

    private static final int PETS_PAGE_SIZE = 30;
    private static final int MAX_PET_PAGES = 100;
    private static final int AGE_GROUP_FIRST_YEAR = 1;
    private static final int AGE_GROUP_THREE_YEARS = 3;
    private static final int AGE_GROUP_SEVEN_YEARS = 7;
    private static final String FILTER_ANY = "Любой";
    private static final String FILTER_ANY_FEMININE = "Любая";
    private static final String FILTER_CATS = "Кошки";
    private static final String FILTER_DOGS = "Собаки";
    private static final String SMART_ENABLED_KEY = "enabled";
    private static final String SWIPE_SEEN_IDS_KEY = "swipe_seen_ids";
    private static final String SWIPE_LIKED_IDS_KEY = "swipe_liked_ids";
    private static final String SWIPE_PAGING_LOG_TAG = "SWIPE_PAGING";

    private View progressBar;
    private View contentContainer;
    private SwipeCardView petCardView;

    private ImageView ivPetPhoto;
    private ScrollView swipeCardText;
    private TextView tvPetName;
    private TextView tvPetDescription;

    private View btnDislike;
    private View btnLike;

    // allPets хранит полный ответ сервера, petList — только результат фильтрации.
    private List<Pet> allPets = new ArrayList<>();
    private List<Pet> petList = new ArrayList<>();
    private int currentIndex = 0;
    private int displayRequestToken = 0;
    private boolean isSwiping = false;
    private boolean initialSwipeContentShown = false;
    private boolean favoritesLoadedForSwipe = false;

    private View btnSwipeFilters;
    private View btnSmartMode;
    private TextView tvSwipeEmpty;
    private MaterialButton btnRestartSwipes;

    // Настройки и история умного подбора хранятся отдельно для каждого пользователя.
    private static final String SMART_PREFS = "smart_pet_recommendations";
    private boolean smartModeEnabled = false;
    private SharedPreferences smartPrefs;
    private int currentUserId = -1;

    private String selectedType = FILTER_ANY;
    private String selectedSex = FILTER_ANY;
    private String selectedAge = FILTER_ANY;
    private String selectedBreed = FILTER_ANY_FEMININE;
    private String selectedActivity = FILTER_ANY_FEMININE;

    private String currentPhotoUrl = ""; // Для хранения текущей ссылки на фото

    public SwipeFragment() {
        super(R.layout.fragment_swipe);
    }

    // Обновление языка для текущей карточки без сброса позиции
    public void refreshLanguage() {
        if (getView() != null) UiText.apply(requireContext(), getView());
        updateSmartButton();
        if (petList != null && !petList.isEmpty() && currentIndex < petList.size()) {
            displayPet(petList.get(currentIndex));
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        int padding = view.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(
                view,
                (v, insets) -> {
                    Insets bars =
                            insets.getInsets(
                                    WindowInsetsCompat.Type.statusBars()
                                            | WindowInsetsCompat.Type.displayCutout());
                    v.setPadding(
                            padding + bars.left, padding + bars.top, padding + bars.right, padding);
                    return insets;
                });
        ViewCompat.requestApplyInsets(view);

        progressBar = view.findViewById(R.id.progressBar);
        contentContainer = view.findViewById(R.id.contentContainer);
        petCardView = view.findViewById(R.id.petCardView);

        ivPetPhoto = view.findViewById(R.id.ivPetPhoto);
        swipeCardText = view.findViewById(R.id.swipeCardText);
        configureLandscapeCard(view);
        swipeCardText.getChildAt(0).setOnClickListener(v -> openCurrentPetDetails());
        tvPetName = view.findViewById(R.id.tvPetName);
        tvPetDescription = view.findViewById(R.id.tvPetDescription);
        btnSwipeFilters = view.findViewById(R.id.btnSwipeFilters);
        btnSmartMode = view.findViewById(R.id.btnSmartMode);
        tvSwipeEmpty = view.findViewById(R.id.tvSwipeEmpty);
        btnRestartSwipes = view.findViewById(R.id.btnRestartSwipes);
        currentUserId = SessionManager.getUserId(requireContext());
        smartPrefs = requireContext().getSharedPreferences(SMART_PREFS, Context.MODE_PRIVATE);
        smartModeEnabled = smartPrefs.getBoolean(userKey(SMART_ENABLED_KEY), false);
        restoreSwipeFilters();
        UiText.apply(requireContext(), view);
        updateSmartButton();
        btnSwipeFilters.setOnClickListener(v -> showFiltersDialog());
        btnSmartMode.setOnClickListener(v -> showSmartModeDialog());
        btnRestartSwipes.setOnClickListener(v -> {
            if (!hasSkippedMatches()) {
                showFiltersDialog();
                return;
            }
            if (smartPrefs != null) {
                // Повторно показываем только пропущенных; лайкнутые остаются исключёнными.
                smartPrefs.edit().remove(historyKey(SWIPE_SEEN_IDS_KEY)).apply();
            }
            applySwipeFilters();
        });

        btnDislike = view.findViewById(R.id.btnDislike);
        btnLike = view.findViewById(R.id.btnLike);

        setupSwipeAndLongPressGesture();

        btnDislike.setOnClickListener(v -> swipeCard(false));
        btnLike.setOnClickListener(v -> swipeCard(true));

        progressBar.setVisibility(View.VISIBLE);
        contentContainer.setVisibility(View.GONE);

        loadPetsFromApi();
    }

    private void configureLandscapeCard(View view) {
        if (getResources().getConfiguration().orientation != Configuration.ORIENTATION_LANDSCAPE)
            return;
        LinearLayout content = view.findViewById(R.id.swipeCardContent);
        content.setOrientation(LinearLayout.HORIZONTAL);
        ivPetPhoto.setLayoutParams(
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.15f));
        swipeCardText.setLayoutParams(
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        ivPetPhoto.setScaleType(ImageView.ScaleType.FIT_CENTER);
    }

    private void loadPetsFromApi() {
        initialSwipeContentShown = false;
        favoritesLoadedForSwipe = false;
        allPets = new ArrayList<>();
        petList = new ArrayList<>();
        currentIndex = 0;
        progressBar.setVisibility(View.VISIBLE);
        contentContainer.setVisibility(View.GONE);
        Map<String, Pet> collectedPets = new LinkedHashMap<>();
        loadPetsPage(0, collectedPets);
    }

    /**
     * GET /api/pets без параметров может вернуть только первую страницу (обычно 10 записей).
     * Загружаем страницы через уже существующий метод getPets(page, size), пока сервер не вернёт
     * пустую страницу или следующая страница не перестанет добавлять новые ID.
     */
    private void loadPetsPage(int page, Map<String, Pet> collectedPets) {
        if (!isAdded()) return;
        if (page >= MAX_PET_PAGES) {
            finishLoadingPets(collectedPets);
            Log.w(SWIPE_PAGING_LOG_TAG, "Достигнут защитный предел страниц: " + MAX_PET_PAGES);
            return;
        }

        ApiClient.getApi()
                .getPets(page, PETS_PAGE_SIZE)
                .enqueue(
                        new Callback<List<Pet>>() {
                            @Override
                            public void onResponse(
                                    Call<List<Pet>> call, Response<List<Pet>> response) {
                                if (!isAdded()) return;
                                if (!response.isSuccessful() || response.body() == null) {
                                    Log.e(
                                            SWIPE_PAGING_LOG_TAG,
                                            "Ошибка страницы "
                                                    + page
                                                    + ": HTTP "
                                                    + response.code());
                                    finishLoadingPets(collectedPets);
                                    return;
                                }

                                int before = collectedPets.size();
                                for (Pet pet : response.body()) {
                                    if (pet == null) continue;
                                    String id = String.valueOf(pet.getId());
                                    if (!"0".equals(id) && !"null".equals(id)) {
                                        collectedPets.put(id, pet);
                                    }
                                }
                                int added = collectedPets.size() - before;
                                Log.d(
                                        SWIPE_PAGING_LOG_TAG,
                                        "Страница "
                                                + page
                                                + ": получено "
                                                + response.body().size()
                                                + ", новых "
                                                + added
                                                + ", всего уникальных "
                                                + collectedPets.size());

                                // Первую карточку показываем сразу после первой страницы.
                                // Остальные страницы продолжают загружаться в фоне.
                                if (page == 0 && !initialSwipeContentShown) {
                                    allPets = new ArrayList<>(collectedPets.values());
                                    initialSwipeContentShown = true;
                                    applySwipeFilters();
                                    loadFavoriteIdsInBackground();
                                } else if (added > 0 && initialSwipeContentShown) {
                                    appendNewSwipePets(response.body());
                                }

                                // Если страница пуста или API повторило предыдущий набор, дальше
                                // идти некуда.
                                if (response.body().isEmpty() || added == 0) {
                                    finishLoadingPets(collectedPets);
                                } else {
                                    loadPetsPage(page + 1, collectedPets);
                                }
                            }

                            @Override
                            public void onFailure(Call<List<Pet>> call, Throwable t) {
                                Log.e(
                                        SWIPE_PAGING_LOG_TAG,
                                        "Не удалось загрузить страницу " + page,
                                        t);
                                if (isAdded()) finishLoadingPets(collectedPets);
                            }
                        });
    }

    private void finishLoadingPets(Map<String, Pet> collectedPets) {
        if (!isAdded()) return;
        if (!initialSwipeContentShown) {
            allPets = new ArrayList<>(collectedPets.values());
            initialSwipeContentShown = true;
            Log.i(
                    SWIPE_PAGING_LOG_TAG,
                    "Первая карточка будет показана после завершения первой страницы");
            if (allPets.isEmpty()) {
                progressBar.setVisibility(View.GONE);
                if (getContext() != null) {
                    CustomToast.showError(requireContext(), "Список питомцев пуст");
                }
                return;
            }
            applySwipeFilters();
            loadFavoriteIdsInBackground();
        }
        Log.i(SWIPE_PAGING_LOG_TAG, "Всего загружено уникальных питомцев: " + collectedPets.size());
    }

    private void appendNewSwipePets(List<Pet> pagePets) {
        if (!isAdded() || pagePets == null || pagePets.isEmpty()) return;
        boolean wasEmpty = petList.isEmpty();
        Set<String> existing = new HashSet<>();
        for (Pet pet : allPets) existing.add(String.valueOf(pet.getId()));
        for (Pet pet : pagePets) {
            if (pet == null) continue;
            String id = String.valueOf(pet.getId());
            if (!existing.add(id)) continue;
            allPets.add(pet);
            if (!isAlreadySeenOrLiked(pet) && matchesSwipeFilters(pet)) {
                petList.add(pet);
            }
        }
        // Не перерисовываем текущую карточку: новые варианты добавляются в конец очереди.
        // Если первая страница не дала подходящих питомцев, показываем найденные на следующих.
        if (!petList.isEmpty() && (wasEmpty || currentIndex >= petList.size())) {
            currentIndex = 0;
            showCurrentPetOrEmpty();
        }
    }

    private String historyKey(String suffix) {
        return "user_" + currentUserId + "_" + suffix;
    }

    private Set<String> readIdSet(String key) {
        if (smartPrefs == null) return new HashSet<>();
        return new HashSet<>(smartPrefs.getStringSet(historyKey(key), new HashSet<>()));
    }

    private void saveIdSet(String key, Set<String> ids) {
        if (smartPrefs != null) {
            smartPrefs.edit().putStringSet(historyKey(key), new HashSet<>(ids)).apply();
        }
    }

    private boolean isAlreadySeenOrLiked(Pet pet) {
        if (pet == null) return true;
        String id = String.valueOf(pet.getId());
        return readIdSet(SWIPE_SEEN_IDS_KEY).contains(id)
                || readIdSet(SWIPE_LIKED_IDS_KEY).contains(id);
    }

    private void markCurrentPetSeen(boolean liked) {
        if (petList == null || currentIndex < 0 || currentIndex >= petList.size()) return;
        Pet pet = petList.get(currentIndex);
        String id = String.valueOf(pet.getId());
        Set<String> seen = readIdSet(SWIPE_SEEN_IDS_KEY);
        seen.add(id);
        saveIdSet(SWIPE_SEEN_IDS_KEY, seen);
        if (liked) {
            Set<String> likedIds = readIdSet(SWIPE_LIKED_IDS_KEY);
            likedIds.add(id);
            saveIdSet(SWIPE_LIKED_IDS_KEY, likedIds);
        }
    }

    /** Старые лайки загружаются параллельно с показом карточек и не задерживают старт свайпов. */
    private void loadFavoriteIdsInBackground() {
        if (favoritesLoadedForSwipe || !isAdded() || currentUserId == -1) return;
        favoritesLoadedForSwipe = true;
        ApiClient.getApi()
                .getFavorites(currentUserId)
                .enqueue(
                        new Callback<List<Pet>>() {
                            @Override
                            public void onResponse(
                                    Call<List<Pet>> call, Response<List<Pet>> response) {
                                if (!isAdded()
                                        || !response.isSuccessful()
                                        || response.body() == null) return;
                                String currentPetId = null;
                                if (petList != null
                                        && currentIndex >= 0
                                        && currentIndex < petList.size()) {
                                    currentPetId =
                                            String.valueOf(petList.get(currentIndex).getId());
                                }
                                Set<String> liked = readIdSet(SWIPE_LIKED_IDS_KEY);
                                Set<String> seen = readIdSet(SWIPE_SEEN_IDS_KEY);
                                for (Pet favorite : response.body()) {
                                    if (favorite == null) continue;
                                    String id = String.valueOf(favorite.getId());
                                    liked.add(id);
                                    seen.add(id);
                                }
                                saveIdSet(SWIPE_LIKED_IDS_KEY, liked);
                                saveIdSet(SWIPE_SEEN_IDS_KEY, seen);

                                List<Pet> filtered = new ArrayList<>();
                                for (Pet pet : allPets) {
                                    if (!isAlreadySeenOrLiked(pet) && matchesSwipeFilters(pet))
                                        filtered.add(pet);
                                }
                                sortBySmartPreferences(filtered);
                                petList = filtered;
                                currentIndex = 0;
                                if (currentPetId != null) {
                                    for (int i = 0; i < petList.size(); i++) {
                                        if (currentPetId.equals(
                                                String.valueOf(petList.get(i).getId()))) {
                                            currentIndex = i;
                                            break;
                                        }
                                    }
                                }
                                showCurrentPetOrEmpty();
                            }

                            @Override
                            public void onFailure(Call<List<Pet>> call, Throwable t) {
                                Log.w(
                                        "SWIPE_HISTORY",
                                        "Не удалось загрузить избранное; используется локальная история",
                                        t);
                            }
                        });
    }

    private void restoreSwipeFilters() {
        if (smartPrefs == null) return;
        selectedType = smartPrefs.getString(userKey("filter_type"), FILTER_ANY);
        selectedSex = smartPrefs.getString(userKey("filter_sex"), FILTER_ANY);
        selectedAge = smartPrefs.getString(userKey("filter_age"), FILTER_ANY);
        selectedBreed = smartPrefs.getString(userKey("filter_breed"), FILTER_ANY_FEMININE);
        selectedActivity = smartPrefs.getString(userKey("filter_activity"), FILTER_ANY_FEMININE);
    }

    private void saveSwipeFilters() {
        if (smartPrefs == null) return;
        smartPrefs
                .edit()
                .putString(userKey("filter_type"), selectedType)
                .putString(userKey("filter_sex"), selectedSex)
                .putString(userKey("filter_age"), selectedAge)
                .putString(userKey("filter_breed"), selectedBreed)
                .putString(userKey("filter_activity"), selectedActivity)
                .apply();
    }

    private void styleDialogButtons(AlertDialog dialog) {
        int brown = Color.parseColor("#8A5A2E");
        int sage = Color.parseColor("#7FA089");
        if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.WHITE);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setBackgroundTintList(android.content.res.ColorStateList.valueOf(brown));
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setBackgroundResource(R.drawable.bg_dialog_button);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setElevation(0f);
        }
        if (dialog.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(brown);
        }
        if (dialog.getButton(AlertDialog.BUTTON_NEUTRAL) != null) {
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(sage);
        }
    }

    private void showFiltersDialog() {
        if (!isAdded()) return;

        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);
        form.setBackgroundColor(Color.parseColor("#F3E8DC"));
        int horizontal = dpToPx(20);
        form.setPadding(horizontal, dpToPx(8), horizontal, dpToPx(4));

        FilterDropdown typeSpinner =
                addFilterSpinner(
                        form,
                        "Вид животного",
                        new String[] {FILTER_ANY, "Кошки", "Собаки"},
                        selectedType);
        FilterDropdown sexSpinner =
                addFilterSpinner(
                        form, "Пол", new String[] {FILTER_ANY, "Мальчик", "Девочка"}, selectedSex);
        FilterDropdown ageSpinner =
                addFilterSpinner(
                        form,
                        "Возраст",
                        new String[] {
                            FILTER_ANY, "До 1 года", "1–3 года", "4–7 лет", "8 лет и старше"
                        },
                        selectedAge);
        FilterDropdown breedSpinner =
                addFilterSpinner(
                        form,
                        "Порода",
                        getBreedOptions(typeSpinner.getSelectedItem()),
                        selectedBreed);
        typeSpinner.onSelection =
                () -> breedSpinner.updateOptions(getBreedOptions(typeSpinner.getSelectedItem()));
        FilterDropdown activitySpinner =
                addFilterSpinner(
                        form,
                        "Активность",
                        new String[] {FILTER_ANY_FEMININE, "Низкая", "Умеренная", "Высокая"},
                        selectedActivity);

        ScrollView scrollView = new ScrollView(requireContext());
        scrollView.setFillViewport(true);
        scrollView.addView(form);

        AlertDialog dialog =
                new AlertDialog.Builder(requireContext())
                        .setTitle(tr("Фильтры питомцев"))
                        .setView(scrollView)
                        .setNegativeButton(tr("Отмена"), null)
                        .setNeutralButton(tr("Сбросить"), null)
                        .setPositiveButton(tr("Применить"), null)
                        .create();

        dialog.setOnShowListener(ignored -> {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawableResource(R.drawable.bg_paw_dialog);
            }
            styleDialogButtons(dialog);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {
                        selectedType = typeSpinner.getSelectedItem();
                        selectedSex = sexSpinner.getSelectedItem();
                        selectedAge = ageSpinner.getSelectedItem();
                        selectedBreed = breedSpinner.getSelectedItem();
                        selectedActivity = activitySpinner.getSelectedItem();
                        saveSwipeFilters();
                        applySwipeFilters();
                        dialog.dismiss();
                    });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                    .setOnClickListener(v -> {
                        selectedType = FILTER_ANY;
                        selectedSex = FILTER_ANY;
                        selectedAge = FILTER_ANY;
                        selectedBreed = FILTER_ANY_FEMININE;
                        selectedActivity = FILTER_ANY_FEMININE;
                        saveSwipeFilters();
                        applySwipeFilters();
                        dialog.dismiss();
                    });
        });
        dialog.show();
    }

    private void showSmartModeDialog() {
        if (!isAdded()) return;

        LinearLayout content = new LinearLayout(requireContext());
        content.setOrientation(LinearLayout.VERTICAL);
        content.setBackgroundColor(Color.parseColor("#F3E8DC"));
        content.setPadding(dpToPx(22), dpToPx(8), dpToPx(22), dpToPx(8));

        CheckBox enabled = new CheckBox(requireContext());
        enabled.setText(tr("Использовать умный подбор"));
        enabled.setTextSize(16);
        enabled.setChecked(smartModeEnabled);
        enabled.setButtonTintList(
                android.content.res.ColorStateList.valueOf(Color.parseColor("#8A5A2E")));
        content.addView(enabled);

        TextView explanation = new TextView(requireContext());
        explanation.setText(
                tr(
                        "Подбор постепенно учитывает питомцев, которых вы лайкаете: вид, породу, размер собаки, активность и возраст. Прогресс сохраняется отдельно от фильтров и не пропадает при выключении режима."));
        explanation.setTextSize(14);
        explanation.setTextColor(Color.DKGRAY);
        LinearLayout.LayoutParams explanationParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        explanationParams.topMargin = dpToPx(8);
        content.addView(explanation, explanationParams);

        ScrollView scroll = new ScrollView(requireContext());
        scroll.addView(content);
        AlertDialog dialog =
                new AlertDialog.Builder(requireContext())
                        .setTitle(tr("Умный подбор"))
                        .setView(scroll)
                        .setNegativeButton(tr("Закрыть"), null)
                        .setNeutralButton(tr("Сбросить прогресс"), null)
                        .setPositiveButton(tr("Сохранить"), null)
                        .create();

        dialog.setOnShowListener(ignored -> {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawableResource(R.drawable.bg_paw_dialog);
            }
            styleDialogButtons(dialog);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {
                        smartModeEnabled = enabled.isChecked();
                        smartPrefs
                                .edit()
                                .putBoolean(userKey(SMART_ENABLED_KEY), smartModeEnabled)
                                .apply();
                        updateSmartButton();
                        applySwipeFilters();
                        dialog.dismiss();
                    });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                    .setOnClickListener(v ->
                            new AlertDialog.Builder(requireContext())
                                    .setTitle(tr("Сбросить обучение?"))
                                    .setMessage(
                                            tr(
                                                    "История лайков для умного подбора будет очищена. Сам режим и установленные фильтры останутся без изменений."))
                                    .setNegativeButton(tr("Отмена"), null)
                                    .setPositiveButton(
                                            tr("Сбросить"),
                                            (d, which) -> {
                                                resetSmartProgress();
                                                applySwipeFilters();
                                                if (isAdded())
                                                    Toast.makeText(
                                                                    requireContext(),
                                                                    tr(
                                                                            "Прогресс умного подбора сброшен"),
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                            })
                                    .show());
        });
        dialog.show();
    }

    private void updateSmartButton() {
        if (btnSmartMode == null) return;
        if (btnSmartMode instanceof MaterialButton) {
            ((MaterialButton) btnSmartMode)
                    .setText(tr(smartModeEnabled ? "Умный подбор: вкл." : "Умный подбор: выкл."));
        }
    }

    private String tr(String ru) {
        return UiText.t(getContext(), ru);
    }

    private String userKey(String suffix) {
        return "user_" + currentUserId + "_" + suffix;
    }

    private void resetSmartProgress() {
        if (smartPrefs == null) return;
        smartPrefs
                .edit()
                .remove(userKey("liked_pet_ids"))
                .remove(userKey(SMART_ENABLED_KEY))
                .putBoolean(userKey(SMART_ENABLED_KEY), smartModeEnabled)
                .apply();
        String prefix = userKey("count_");
        SharedPreferences.Editor editor = smartPrefs.edit();
        for (String key : smartPrefs.getAll().keySet()) {
            if (key.startsWith(prefix)) editor.remove(key);
        }
        editor.apply();
    }

    private void recordLikePreference(Pet pet) {
        if (smartPrefs == null || pet == null || currentUserId == -1) return;
        String likedKey = userKey("liked_pet_ids");
        Set<String> likedIds = new HashSet<>(smartPrefs.getStringSet(likedKey, new HashSet<>()));
        String petId = String.valueOf(pet.getId());
        if (!likedIds.add(petId)) return;

        SharedPreferences.Editor editor = smartPrefs.edit();
        editor.putStringSet(likedKey, likedIds);
        incrementPreference(editor, "type", getPetType(pet));
        incrementPreference(editor, "breed", normalized(pet.getBreed()));
        incrementPreference(editor, "activity", normalized(pet.getActivityLevel()));
        incrementPreference(editor, "age", getAgeGroup(pet));
        if (isDog(pet)) incrementPreference(editor, "dog_size", getDogSize(pet));
        editor.apply();
    }

    private void incrementPreference(
            SharedPreferences.Editor editor, String category, String value) {
        if (value == null || value.isEmpty()) return;
        String key =
                userKey("count_" + category + "_" + value.replaceAll("[^\\p{L}\\p{N}_-]", "_"));
        int current = smartPrefs.getInt(key, 0);
        editor.putInt(key, current + 1);
    }

    private String normalized(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private String getPetType(Pet pet) {
        return pet.getType() == null ? "" : normalized(pet.getType().getTypeName());
    }

    private boolean isDog(Pet pet) {
        String type = getPetType(pet);
        return type.contains("dog") || type.contains("соб");
    }

    private int getAgeInYears(String birthdayStr) {
        if (birthdayStr == null || birthdayStr.trim().isEmpty()) return -1;
        try {
            LocalDate birthDate = LocalDate.parse(birthdayStr.trim());
            LocalDate today = LocalDate.now();
            if (birthDate.isAfter(today)) return -1;
            return Math.max(Period.between(birthDate, today).getYears(), 0);
        } catch (DateTimeParseException e) {
            return -1;
        }
    }

    private String getAgeGroup(Pet pet) {
        if (pet == null) return "";
        int age = getAgeInYears(pet.getBirthday());
        if (age < 0) return "";
        if (age < AGE_GROUP_FIRST_YEAR) return "до_года";
        if (age <= AGE_GROUP_THREE_YEARS) return "1_3_года";
        if (age <= AGE_GROUP_SEVEN_YEARS) return "4_7_лет";
        return "8_лет_и_старше";
    }

    private String getDogSize(Pet pet) {
        String breed = normalized(pet.getBreed());
        String[] smallBreeds = {
            "chihuahua",
            "чихуахуа",
            "yorkshire",
            "йорк",
            "pomeranian",
            "померан",
            "spitz",
            "шпиц",
            "toy",
            "той-",
            "той терьер",
            "малый пудель",
            "мальтезе",
            "maltese",
            "shih tzu",
            "ши-тцу",
            "ши тцу",
            "pug",
            "мопс",
            "dachshund",
            "такса",
            "jack russell",
            "джек рассел",
            "французский бульдог",
            "french bulldog"
        };
        for (String token : smallBreeds) {
            if (breed.contains(token)) return "маленькая";
        }
        return "другая";
    }

    private double preferenceWeight(String category, String value) {
        if (value == null || value.isEmpty()) return 0;
        String key =
                userKey("count_" + category + "_" + value.replaceAll("[^\\p{L}\\p{N}_-]", "_"));
        return Math.log1p(smartPrefs.getInt(key, 0));
    }

    private double getSmartScore(Pet pet) {
        if (!smartModeEnabled || smartPrefs == null) return 0;
        double score = 5.0 * preferenceWeight("type", getPetType(pet));
        score += 3.5 * preferenceWeight("breed", normalized(pet.getBreed()));
        score += 1.8 * preferenceWeight("activity", normalized(pet.getActivityLevel()));
        score += 1.2 * preferenceWeight("age", getAgeGroup(pet));
        if (isDog(pet)) score += 3.0 * preferenceWeight("dog_size", getDogSize(pet));
        return score;
    }

    private void sortBySmartPreferences(List<Pet> pets) {
        if (!smartModeEnabled || pets == null || pets.size() < 2) return;

        // Считываем настройки один раз на питомца, а не десятки раз из компаратора.
        Map<Integer, Double> scores = new HashMap<>();
        for (Pet pet : pets) {
            if (pet != null) scores.put(pet.getId(), getSmartScore(pet));
        }

        // Перемешивание сохраняет разнообразие среди питомцев с одинаковым баллом.
        Collections.shuffle(pets, new Random(System.currentTimeMillis()));
        Collections.sort(
                pets,
                (left, right) ->
                        Double.compare(
                                scores.getOrDefault(right.getId(), 0.0),
                                scores.getOrDefault(left.getId(), 0.0)));
    }

    /** Кастомный выпадающий список без системного Spinner popup и затемнения окна. */
    private final class FilterDropdown extends LinearLayout {
        private final TextView valueView;
        private String[] options;
        private Runnable onSelection;
        private String selectedValue;
        private PopupWindow popupWindow;

        FilterDropdown(String[] options, String selected) {
            super(requireContext());
            this.selectedValue = selected;
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(dpToPx(14), 0, dpToPx(14), 0);
            setBackground(
                    createRoundedBackground(Color.parseColor("#EFD9A0"), 12, Color.TRANSPARENT));
            setClickable(true);
            setFocusable(true);
            setMinimumHeight(dpToPx(48));

            valueView = new TextView(requireContext());
            valueView.setTextColor(Color.parseColor("#3B2A1A"));
            valueView.setTextSize(15);
            valueView.setSingleLine(true);
            valueView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            updateOptions(options);
            LayoutParams textParams = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
            addView(valueView, textParams);

            TextView arrow = new TextView(requireContext());
            arrow.setText("▾");
            arrow.setTextSize(22);
            arrow.setTextColor(Color.parseColor("#7A5230"));
            arrow.setGravity(Gravity.CENTER);
            addView(arrow, new LayoutParams(dpToPx(24), LayoutParams.MATCH_PARENT));
            setOnClickListener(v -> showOptions());
        }

        void updateOptions(String... choices) {
            options = choices.clone();
            if (!java.util.Arrays.asList(options).contains(selectedValue))
                selectedValue = options[0];
            valueView.setText(tr(selectedValue));
        }

        String getSelectedItem() {
            return selectedValue;
        }

        private void showOptions() {
            if (popupWindow != null && popupWindow.isShowing()) {
                popupWindow.dismiss();
                return;
            }

            LinearLayout optionsContainer = new LinearLayout(requireContext());
            optionsContainer.setOrientation(VERTICAL);
            optionsContainer.setPadding(dpToPx(5), dpToPx(5), dpToPx(5), dpToPx(5));

            for (String option : options) {
                TextView item = new TextView(requireContext());
                item.setText(tr(option));
                item.setTextSize(15);
                item.setTextColor(Color.parseColor("#3B2A1A"));
                item.setGravity(Gravity.CENTER_VERTICAL);
                item.setPadding(dpToPx(13), 0, dpToPx(13), 0);
                item.setMinHeight(dpToPx(44));

                item.setBackground(
                        createRoundedBackground(
                                option.equals(selectedValue)
                                        ? Color.parseColor("#EFC9A0")
                                        : Color.TRANSPARENT,
                                9,
                                Color.TRANSPARENT));

                item.setOnClickListener(v -> {
                    selectedValue = option;
                    valueView.setText(tr(option));
                    if (onSelection != null) onSelection.run();
                    if (popupWindow != null) {
                        popupWindow.dismiss();
                    }
                });

                optionsContainer.addView(
                        item, new LayoutParams(LayoutParams.MATCH_PARENT, dpToPx(44)));
            }

            ScrollView optionsScroll = new ScrollView(requireContext());
            optionsScroll.setFillViewport(true);
            optionsScroll.setVerticalScrollBarEnabled(false);
            optionsScroll.addView(optionsContainer);

            GradientDrawable popupBackground =
                    createRoundedBackground(
                            Color.parseColor("#FFF8EF"), 13, Color.parseColor("#D8B78F"));

            // Определяем доступное пространство над и под полем.
            Rect visibleFrame = new Rect();
            getWindowVisibleDisplayFrame(visibleFrame);

            int[] location = new int[2];
            getLocationOnScreen(location);

            int spaceAbove = location[1] - visibleFrame.top - dpToPx(8);

            int spaceBelow = visibleFrame.bottom - (location[1] + getHeight()) - dpToPx(8);

            int desiredHeight = Math.min(dpToPx(options.length * 44 + 10), dpToPx(260));

            // Открываем список там, где больше свободного места.
            boolean openAbove = spaceAbove > spaceBelow;

            int availableSpace = Math.max(1, openAbove ? spaceAbove : spaceBelow);

            int popupHeight = Math.min(desiredHeight, availableSpace);

            popupWindow = new PopupWindow(optionsScroll, getWidth(), popupHeight, true);

            popupWindow.setBackgroundDrawable(popupBackground);
            popupWindow.setOutsideTouchable(true);
            popupWindow.setElevation(dpToPx(8));
            popupWindow.setAnimationStyle(0);
            popupWindow.setClippingEnabled(true);

            if (openAbove) {
                popupWindow.showAsDropDown(this, 0, -getHeight() - popupHeight - dpToPx(4));
            } else {
                popupWindow.showAsDropDown(this, 0, dpToPx(4));
            }
        }
    }

    private GradientDrawable createRoundedBackground(int fillColor, int radiusDp, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fillColor);
        drawable.setCornerRadius(dpToPx(radiusDp));
        if (strokeColor != Color.TRANSPARENT) drawable.setStroke(dpToPx(1), strokeColor);
        return drawable;
    }

    private FilterDropdown addFilterSpinner(
            LinearLayout parent, String label, String[] options, String selected) {
        TextView title = new TextView(requireContext());
        title.setText(tr(label));
        title.setTextSize(14);
        title.setTextColor(Color.parseColor("#2B1D10"));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams titleParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dpToPx(10);
        parent.addView(title, titleParams);

        FilterDropdown dropdown = new FilterDropdown(options, selected);
        dropdown.setContentDescription(tr(label));
        LinearLayout.LayoutParams dropdownParams =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(48));
        dropdownParams.topMargin = dpToPx(3);
        parent.addView(dropdown, dropdownParams);
        return dropdown;
    }

    private String[] getBreedOptions(String type) {
        Set<String> breeds = new LinkedHashSet<>();
        for (Pet pet : allPets) {
            if (matchesType(pet, type)
                    && pet.getBreed() != null
                    && !pet.getBreed().trim().isEmpty()) {
                breeds.add(pet.getBreed().trim());
            }
        }
        List<String> options = new ArrayList<>();
        options.add(FILTER_ANY_FEMININE);
        options.addAll(breeds);
        return options.toArray(new String[0]);
    }

    private void applySwipeFilters() {
        List<Pet> filtered = new ArrayList<>();
        for (Pet pet : allPets) {
            if (!isAlreadySeenOrLiked(pet) && matchesSwipeFilters(pet)) filtered.add(pet);
        }
        sortBySmartPreferences(filtered);
        petList = filtered;
        currentIndex = 0;
        showCurrentPetOrEmpty();
    }

    private boolean matchesSwipeFilters(Pet pet) {
        if (!FILTER_ANY.equals(selectedType) && !matchesType(pet, selectedType)) return false;

        String sex = pet.getSex() == null ? "" : safeLower(pet.getSex().getSexName());
        if ("Мальчик".equals(selectedSex)
                && !(sex.contains("маль") || sex.contains("male") || "m".equals(sex))) {
            return false;
        }
        if ("Девочка".equals(selectedSex)
                && !(sex.contains("дев")
                        || sex.contains("жен")
                        || sex.contains("female")
                        || "f".equals(sex))) {
            return false;
        }

        if (!FILTER_ANY.equals(selectedAge) && !matchesAge(pet, selectedAge)) return false;

        if (!FILTER_ANY_FEMININE.equals(selectedBreed)) {
            if (pet.getBreed() == null || !selectedBreed.equalsIgnoreCase(pet.getBreed().trim()))
                return false;
        }

        if (!FILTER_ANY_FEMININE.equals(selectedActivity)) {
            String activity = safeLower(pet.getActivityLevel());
            if (!activity.contains(safeLower(selectedActivity))) return false;
        }
        return true;
    }

    private boolean matchesType(Pet pet, String filter) {
        String type = pet.getType() == null ? "" : safeLower(pet.getType().getTypeName());
        if (FILTER_CATS.equals(filter)) return type.contains("кош") || type.contains("cat");
        if (FILTER_DOGS.equals(filter)) return type.contains("соб") || type.contains("dog");
        return true;
    }

    private boolean matchesAge(Pet pet, String ageFilter) {
        if (pet == null || pet.getBirthday() == null || pet.getBirthday().trim().isEmpty())
            return false;
        int years = getAgeInYears(pet.getBirthday());
        if (years < 0) {
            Log.w("SWIPE_FILTER", "Некорректная дата рождения: " + pet.getBirthday());
            return false;
        }
        switch (ageFilter) {
            case "До 1 года":
                return years < 1;
            case "1–3 года":
                return years >= 1 && years <= 3;
            case "4–7 лет":
                return years >= 4 && years <= 7;
            case "8 лет и старше":
                return years >= 8;
            default:
                return true;
        }
    }

    private String safeLower(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private boolean hasSkippedMatches() {
        Set<String> seen = readIdSet(SWIPE_SEEN_IDS_KEY);
        Set<String> liked = readIdSet(SWIPE_LIKED_IDS_KEY);
        for (Pet pet : allPets) {
            String id = String.valueOf(pet.getId());
            if (seen.contains(id) && !liked.contains(id) && matchesSwipeFilters(pet)) return true;
        }
        return false;
    }

    private void showCurrentPetOrEmpty() {
        if (petList == null || petList.isEmpty()) {
            progressBar.setVisibility(View.GONE);
            contentContainer.setVisibility(View.VISIBLE);
            petCardView.setVisibility(View.GONE);
            View buttons = contentContainer.findViewById(R.id.buttonsLayout);
            if (buttons != null) buttons.setVisibility(View.GONE);
            boolean skipped = hasSkippedMatches();
            tvSwipeEmpty.setText(
                    tr(
                            allPets.stream().anyMatch(this::matchesSwipeFilters)
                                    ? "Вы просмотрели все подходящие карточки"
                                    : "Нет питомцев по выбранным фильтрам"));
            btnRestartSwipes.setText(
                    tr(skipped ? "Показать пропущенных снова" : "Изменить фильтры"));
            tvSwipeEmpty.setVisibility(View.VISIBLE);
            if (btnRestartSwipes != null) btnRestartSwipes.setVisibility(View.VISIBLE);
            return;
        }
        tvSwipeEmpty.setVisibility(View.GONE);
        if (btnRestartSwipes != null) btnRestartSwipes.setVisibility(View.GONE);
        petCardView.setVisibility(View.VISIBLE);
        View buttons = contentContainer.findViewById(R.id.buttonsLayout);
        if (buttons != null) buttons.setVisibility(View.VISIBLE);
        displayPet(petList.get(currentIndex));
    }

    private void displayPet(Pet pet) {
        swipeCardText.scrollTo(0, 0);
        // Карточку показываем сразу: сетевой перевод не должен блокировать фотографии.
        displayRequestToken++;
        final int requestToken = displayRequestToken;
        // После свайпа карточка уезжает за экран. Перед показом следующей
        // обязательно возвращаем View в исходное положение.
        petCardView.animate().cancel();
        isSwiping = false;
        petCardView.setSwipeEnabled(true);
        petCardView.setTranslationX(0f);
        petCardView.setTranslationY(0f);
        petCardView.setRotation(0f);
        petCardView.setAlpha(1f);
        progressBar.setVisibility(View.GONE);
        contentContainer.setVisibility(View.VISIBLE);
        tvPetName.setText(TranslationManager.initialText(requireContext(), pet.getName()));
        tvPetDescription.setText(
                TranslationManager.initialText(requireContext(), pet.getDescription()));
        petCardView.setAlpha(0f);
        petCardView.animate().alpha(1f).setDuration(150).start();

        TranslationManager.translateForDisplay(
                requireContext(),
                pet.getName(),
                new TranslationManager.TranslationCallback() {
                    @Override
                    public void onSuccess(String translatedText) {
                        if (isAdded() && requestToken == displayRequestToken) {
                            tvPetName.setText(translatedText);
                        }
                    }

                    @Override
                    public void onError(Throwable t) {
                        // Исходное имя уже отображается.
                    }
                });

        TranslationManager.translateForDisplay(
                requireContext(),
                pet.getDescription(),
                new TranslationManager.TranslationCallback() {
                    @Override
                    public void onSuccess(String translatedText) {
                        if (isAdded() && requestToken == displayRequestToken) {
                            tvPetDescription.setText(translatedText);
                        }
                    }

                    @Override
                    public void onError(Throwable t) {
                        // Исходное описание уже отображается.
                    }
                });

        String photoUrl = pet.getPhotoUrl();
        if (photoUrl != null && !photoUrl.trim().isEmpty()) {
            if (photoUrl.startsWith("/")) {
                photoUrl = "https://pawinder-server.onrender.com/" + photoUrl;
            }
            final String loadedPhotoUrl = photoUrl.trim();
            currentPhotoUrl = loadedPhotoUrl;
            // Сразу показываем локальную заглушку, чтобы ImageView не оставался пустым,
            // пока Glide загружает удалённую фотографию.
            ivPetPhoto.setImageResource(R.drawable.pet_plug);
            RequestBuilder<Drawable> photoRequest =
                    Glide.with(ivPetPhoto)
                            .load(loadedPhotoUrl)
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .placeholder(R.drawable.pet_plug)
                            .fallback(R.drawable.pet_plug)
                            .error(R.drawable.pet_plug);
            if (ivPetPhoto.getScaleType() == ImageView.ScaleType.FIT_CENTER) {
                photoRequest = photoRequest.fitCenter();
            } else {
                photoRequest = photoRequest.centerCrop();
            }
            photoRequest
                    .listener(
                            new RequestListener<Drawable>() {
                                @Override
                                public boolean onLoadFailed(
                                        GlideException e,
                                        Object model,
                                        Target<Drawable> target,
                                        boolean isFirstResource) {
                                    Log.e(
                                            "PET_PHOTO",
                                            "Не удалось загрузить фото: " + loadedPhotoUrl,
                                            e);
                                    return false;
                                }

                                @Override
                                public boolean onResourceReady(
                                        Drawable resource,
                                        Object model,
                                        Target<Drawable> target,
                                        DataSource dataSource,
                                        boolean isFirstResource) {
                                    Log.d("PET_PHOTO", "Фото загружено: " + loadedPhotoUrl);
                                    return false;
                                }
                            })
                    .into(ivPetPhoto);
        } else {
            currentPhotoUrl = "";
            ivPetPhoto.setImageResource(R.drawable.pet_plug);
        }

        petCardView.setTranslationX(0);
        petCardView.setTranslationY(0);
        petCardView.setRotation(0);
    }

    private void showFullImageDialog(String url) {
        Dialog dialog = new Dialog(requireContext(), android.R.style.Theme_Translucent_NoTitleBar);

        FrameLayout rootLayout = new FrameLayout(requireContext());
        rootLayout.setLayoutParams(
                new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        rootLayout.setBackgroundColor(Color.parseColor("#B3000000"));

        ImageView fullImageView = new ImageView(requireContext());
        int horizontalMargin = dpToPx(12);
        FrameLayout.LayoutParams imageParams =
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        imageParams.gravity = Gravity.CENTER;
        imageParams.setMargins(horizontalMargin, 0, horizontalMargin, 0);
        fullImageView.setLayoutParams(imageParams);
        fullImageView.setAdjustViewBounds(true);
        fullImageView.setMaxHeight(dpToPx(600));
        fullImageView.setScaleType(ImageView.ScaleType.FIT_CENTER);

        Glide.with(requireContext())
                .load(url)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(fullImageView);

        rootLayout.addView(fullImageView);

        dialog.setContentView(rootLayout);

        rootLayout.setAlpha(0f);
        fullImageView.setScaleX(0.9f);
        fullImageView.setScaleY(0.9f);

        rootLayout.animate().alpha(1f).setDuration(200).start();
        fullImageView.animate().scaleX(1f).scaleY(1f).setDuration(200).start();

        View.OnClickListener dismissListener =
                v -> {
                    rootLayout
                            .animate()
                            .alpha(0f)
                            .setDuration(180)
                            .withEndAction(dialog::dismiss)
                            .start();
                    fullImageView.animate().scaleX(0.9f).scaleY(0.9f).setDuration(180).start();
                };

        rootLayout.setOnClickListener(dismissListener);
        fullImageView.setOnClickListener(dismissListener);

        dialog.show();
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }

    private void setupSwipeAndLongPressGesture() {
        petCardView.setOnSwipeListener(this::swipeCard);
        petCardView.setOnClickListener(v -> openCurrentPetDetails());
        ivPetPhoto.setOnClickListener(v -> {
            if (!currentPhotoUrl.isEmpty()) showFullImageDialog(currentPhotoUrl);
        });
        ivPetPhoto.setOnLongClickListener(v -> {
            if (currentPhotoUrl.isEmpty()) return false;
            showFullImageDialog(currentPhotoUrl);
            return true;
        });
    }

    private void openCurrentPetDetails() {
        if (petList == null || currentIndex >= petList.size()) return;
        Intent intent = new Intent(requireContext(), PetDetailsActivity.class);
        intent.putExtra(PetDetailsActivity.EXTRA_PET_ID, petList.get(currentIndex).getId());
        startActivity(intent);
    }

    private void swipeCard(boolean isRight) {
        if (isSwiping || petList == null || petList.isEmpty() || currentIndex >= petList.size())
            return;
        isSwiping = true;
        petCardView.setSwipeEnabled(false);

        if (isRight) {
            markCurrentPetSeen(true);
            recordLikePreference(petList.get(currentIndex));
            addCurrentPetToFavorites();
        } else {
            markCurrentPetSeen(false);
        }

        float targetX = isRight ? 1200f : -1200f;
        petCardView
                .animate()
                .translationX(targetX)
                .rotation(isRight ? 30f : -30f)
                .setDuration(220)
                .withEndAction(() -> {
                    showNextPet();
                    isSwiping = false;
                    petCardView.setSwipeEnabled(true);
                })
                .start();
    }

    private void addCurrentPetToFavorites() {
        if (getContext() == null) return;
        Pet pet = petList.get(currentIndex);
        int userId = SessionManager.getUserId(requireContext());
        if (userId == -1) return;

        ApiClient.getApi()
                .addFavorite(userId, pet.getId())
                .enqueue(
                        new Callback<Pet>() {
                            @Override
                            public void onResponse(Call<Pet> call, Response<Pet> response) {
                                if (!isAdded()) return;
                                if (!response.isSuccessful()
                                        && response.code() != 201
                                        && response.code() != 200) {
                                    toast("Не удалось добавить в избранное: " + response.code());
                                }
                            }

                            @Override
                            public void onFailure(Call<Pet> call, Throwable t) {
                                if (!isAdded()) return;
                                Log.e("FAVORITES", "add failed", t);
                                toast("Нет связи с сервером, питомец не добавлен в избранное");
                            }
                        });
    }

    private void toast(String text) {
        if (getContext() != null) {
            CustomToast.showError(requireContext(), text);
        }
    }

    private void showNextPet() {
        if (petList == null || petList.isEmpty()) return;

        // Текущий питомец уже отмечен в swipeCard(). Не пересортировываем
        // оставшиеся 100+ карточек после каждого свайпа: это давало заметные фризы.
        currentIndex++;
        if (currentIndex >= petList.size()) {
            petList = new ArrayList<>();
            showCurrentPetOrEmpty();
            return;
        }

        displayPet(petList.get(currentIndex));
    }
}
