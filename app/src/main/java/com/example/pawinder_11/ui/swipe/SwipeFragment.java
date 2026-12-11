package com.example.pawinder_11.ui.swipe;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.app.Dialog;
import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.pawinder_11.R;
import com.example.pawinder_11.BuildConfig;
import com.example.pawinder_11.utils.CustomToast;
import com.example.pawinder_11.utils.SessionManager;
import com.example.pawinder_11.utils.TranslationManager;
import com.example.pawinder_11.api.ApiClient;
import com.example.pawinder_11.model.Pet;
import com.example.pawinder_11.ui.pet.PetDetailsActivity;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeParseException;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SwipeFragment extends Fragment {

    private View progressBar;
    private View contentContainer;
    private CardView petCardView;

    private ImageView ivPetPhoto;
    private TextView tvPetName;
    private TextView tvPetDescription;

    private View btnDislike;
    private View btnLike;

    // allPets хранит полный ответ сервера, petList — только результат фильтрации.
    private List<Pet> allPets = new ArrayList<>();
    private List<Pet> petList = new ArrayList<>();
    private int currentIndex = 0;

    private View btnSwipeFilters;
    private TextView tvSwipeEmpty;

    private String selectedType = "Любой";
    private String selectedSex = "Любой";
    private String selectedAge = "Любой";
    private String selectedBreed = "Любая";
    private String selectedActivity = "Любая";

    private String currentPhotoUrl = ""; // Для хранения текущей ссылки на фото
    private boolean longPressTriggered = false;

    // Переменные для свайпа
    private float dX, dY;
    private float startX, startY;

    public SwipeFragment() {
        super(R.layout.fragment_swipe);
    }

    // Обновление языка для текущей карточки без сброса позиции
    public void refreshLanguage() {
        if (petList != null && !petList.isEmpty() && currentIndex < petList.size()) {
            displayPet(petList.get(currentIndex));
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        progressBar = view.findViewById(R.id.progressBar);
        contentContainer = view.findViewById(R.id.contentContainer);
        petCardView = view.findViewById(R.id.petCardView);

        ivPetPhoto = view.findViewById(R.id.ivPetPhoto);
        tvPetName = view.findViewById(R.id.tvPetName);
        tvPetDescription = view.findViewById(R.id.tvPetDescription);
        btnSwipeFilters = view.findViewById(R.id.btnSwipeFilters);
        tvSwipeEmpty = view.findViewById(R.id.tvSwipeEmpty);
        btnSwipeFilters.setOnClickListener(v -> showFiltersDialog());

        btnDislike = view.findViewById(R.id.btnDislike);
        btnLike = view.findViewById(R.id.btnLike);

        setupSwipeAndLongPressGesture();

        btnDislike.setOnClickListener(v -> swipeCard(false));
        btnLike.setOnClickListener(v -> swipeCard(true));

        progressBar.setVisibility(View.VISIBLE);
        contentContainer.setVisibility(View.GONE);

        loadPetsFromApi();
    }

    private void loadPetsFromApi() {
        ApiClient.getApi().getAllPets().enqueue(new Callback<List<Pet>>() {
            @Override
            public void onResponse(Call<List<Pet>> call, Response<List<Pet>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    allPets = new ArrayList<>(response.body());
                    petList = new ArrayList<>(allPets);
                    currentIndex = 0;

                    preloadAllPetImages();
                    showCurrentPetOrEmpty();
                } else {
                    progressBar.setVisibility(View.GONE);
                    if (getContext() != null) {
                        CustomToast.showError(requireContext(), "Список питомцев пуст");
                    }
                }
            }

            @Override
            public void onFailure(Call<List<Pet>> call, Throwable t) {
                progressBar.setVisibility(View.GONE);
                Log.e("API_ERROR", "Ошибка сети", t);
                if (getContext() != null) {
                    CustomToast.showError(requireContext(), "Ошибка сети: " + t.getMessage());
                }
            }
        });
    }

    private void showFiltersDialog() {
        if (!isAdded()) return;

        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);
        int horizontal = dpToPx(20);
        form.setPadding(horizontal, dpToPx(8), horizontal, dpToPx(4));

        Spinner typeSpinner = addFilterSpinner(form, "Вид животного", new String[]{"Любой", "Кошки", "Собаки"}, selectedType);
        Spinner sexSpinner = addFilterSpinner(form, "Пол", new String[]{"Любой", "Мальчик", "Девочка"}, selectedSex);
        Spinner ageSpinner = addFilterSpinner(form, "Возраст", new String[]{"Любой", "До 1 года", "1–3 года", "4–7 лет", "8 лет и старше"}, selectedAge);
        Spinner breedSpinner = addFilterSpinner(form, "Порода", getBreedOptions(), selectedBreed);
        Spinner activitySpinner = addFilterSpinner(form, "Активность", new String[]{"Любая", "Низкая", "Умеренная", "Высокая"}, selectedActivity);

        ScrollView scrollView = new ScrollView(requireContext());
        scrollView.setFillViewport(true);
        scrollView.addView(form);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Фильтры питомцев")
                .setView(scrollView)
                .setNegativeButton("Отмена", null)
                .setNeutralButton("Сбросить", null)
                .setPositiveButton("Применить", null)
                .create();

        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                selectedType = typeSpinner.getSelectedItem().toString();
                selectedSex = sexSpinner.getSelectedItem().toString();
                selectedAge = ageSpinner.getSelectedItem().toString();
                selectedBreed = breedSpinner.getSelectedItem().toString();
                selectedActivity = activitySpinner.getSelectedItem().toString();
                applySwipeFilters();
                dialog.dismiss();
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                selectedType = "Любой";
                selectedSex = "Любой";
                selectedAge = "Любой";
                selectedBreed = "Любая";
                selectedActivity = "Любая";
                applySwipeFilters();
                dialog.dismiss();
            });
        });
        dialog.show();
    }

    private Spinner addFilterSpinner(LinearLayout parent, String label, String[] options, String selected) {
        TextView title = new TextView(requireContext());
        title.setText(label);
        title.setTextSize(14);
        title.setTextColor(Color.BLACK);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dpToPx(10);
        parent.addView(title, titleParams);

        Spinner spinner = new Spinner(requireContext());
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        int selectedIndex = 0;
        for (int i = 0; i < options.length; i++) {
            if (options[i].equals(selected)) {
                selectedIndex = i;
                break;
            }
        }
        spinner.setSelection(selectedIndex);
        parent.addView(spinner, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(48)));
        return spinner;
    }

    private String[] getBreedOptions() {
        LinkedHashSet<String> breeds = new LinkedHashSet<>();
        for (Pet pet : allPets) {
            if (pet.getBreed() != null && !pet.getBreed().trim().isEmpty()) {
                breeds.add(pet.getBreed().trim());
            }
        }
        List<String> options = new ArrayList<>();
        options.add("Любая");
        options.addAll(breeds);
        return options.toArray(new String[0]);
    }

    private void applySwipeFilters() {
        List<Pet> filtered = new ArrayList<>();
        for (Pet pet : allPets) {
            if (matchesSwipeFilters(pet)) filtered.add(pet);
        }
        petList = filtered;
        currentIndex = 0;
        showCurrentPetOrEmpty();
    }

    private boolean matchesSwipeFilters(Pet pet) {
        if (!"Любой".equals(selectedType) && !matchesType(pet, selectedType)) return false;

        String sex = pet.getSex() == null ? "" : safeLower(pet.getSex().getSexName());
        if ("Мальчик".equals(selectedSex) && !(sex.contains("маль") || sex.contains("male") || sex.equals("m"))) return false;
        if ("Девочка".equals(selectedSex) && !(sex.contains("дев") || sex.contains("жен") || sex.contains("female") || sex.equals("f"))) return false;

        if (!"Любой".equals(selectedAge) && !matchesAge(pet, selectedAge)) return false;

        if (!"Любая".equals(selectedBreed)) {
            if (pet.getBreed() == null || !selectedBreed.equalsIgnoreCase(pet.getBreed().trim())) return false;
        }

        if (!"Любая".equals(selectedActivity)) {
            String activity = safeLower(pet.getActivityLevel());
            if (!activity.contains(safeLower(selectedActivity))) return false;
        }
        return true;
    }

    private boolean matchesType(Pet pet, String filter) {
        String type = pet.getType() == null ? "" : safeLower(pet.getType().getTypeName());
        if ("Кошки".equals(filter)) return type.contains("кош") || type.contains("cat");
        if ("Собаки".equals(filter)) return type.contains("соб") || type.contains("dog");
        return true;
    }

    private boolean matchesAge(Pet pet, String ageFilter) {
        if (pet.getBirthday() == null || pet.getBirthday().trim().isEmpty()) return false;
        try {
            LocalDate birthday = LocalDate.parse(pet.getBirthday().trim());
            int years = Period.between(birthday, LocalDate.now()).getYears();
            switch (ageFilter) {
                case "До 1 года": return years < 1;
                case "1–3 года": return years >= 1 && years <= 3;
                case "4–7 лет": return years >= 4 && years <= 7;
                case "8 лет и старше": return years >= 8;
                default: return true;
            }
        } catch (DateTimeParseException e) {
            Log.w("SWIPE_FILTER", "Некорректная дата рождения: " + pet.getBirthday());
            return false;
        }
    }

    private String safeLower(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private void showCurrentPetOrEmpty() {
        if (petList == null || petList.isEmpty()) {
            progressBar.setVisibility(View.GONE);
            contentContainer.setVisibility(View.VISIBLE);
            petCardView.setVisibility(View.GONE);
            View buttons = contentContainer.findViewById(R.id.buttonsLayout);
            if (buttons != null) buttons.setVisibility(View.GONE);
            tvSwipeEmpty.setVisibility(View.VISIBLE);
            return;
        }
        tvSwipeEmpty.setVisibility(View.GONE);
        petCardView.setVisibility(View.VISIBLE);
        View buttons = contentContainer.findViewById(R.id.buttonsLayout);
        if (buttons != null) buttons.setVisibility(View.VISIBLE);
        displayPet(petList.get(currentIndex));
    }

    private void preloadAllPetImages() {
        if (petList == null || getContext() == null) return;

        for (Pet p : petList) {
            String url = p.getPhotoUrl();
            if (url != null && !url.trim().isEmpty()) {
                if (url.startsWith("/")) {
                    url = BuildConfig.SERVER_BASE_URL + url.replaceFirst("^/", "");
                }
                Glide.with(requireContext())
                        .load(url)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .centerCrop()
                        .preload();
            }
        }
    }

    private void displayPet(Pet pet) {
        // Держим прогресс-бар включенным, а карточку скрытой до завершения перевода
        progressBar.setVisibility(View.VISIBLE);
        contentContainer.setVisibility(View.INVISIBLE);

        final boolean[] nameDone = {false};
        final boolean[] descDone = {false};

        Runnable checkReady = () -> {
            if (nameDone[0] && descDone[0]) {
                // Когда оба перевода готовы — прячем крутилку и показываем карточку
                progressBar.setVisibility(View.GONE);
                contentContainer.setVisibility(View.VISIBLE);
                petCardView.setAlpha(0f);
                petCardView.animate().alpha(1f).setDuration(150).start();
            }
        };

        // 1. Перевод имени через DeepL
        // 1. Перевод имени через DeepL (передаем requireContext())
        TranslationManager.translateText(requireContext(), pet.getName(), new TranslationManager.TranslationCallback() {
            @Override
            public void onSuccess(String translatedText) {
                tvPetName.setText(translatedText);
                nameDone[0] = true;
                checkReady.run();
            }
            @Override
            public void onError(Throwable t) {
                tvPetName.setText(pet.getName());
                nameDone[0] = true;
                checkReady.run();
            }
        });

        // 2. Перевод описания через DeepL (передаем requireContext())
        TranslationManager.translateText(requireContext(), pet.getDescription(), new TranslationManager.TranslationCallback() {
            @Override
            public void onSuccess(String translatedText) {
                tvPetDescription.setText(translatedText);
                descDone[0] = true;
                checkReady.run();
            }
            @Override
            public void onError(Throwable t) {
                tvPetDescription.setText(pet.getDescription());
                descDone[0] = true;
                checkReady.run();
            }
        });

        // Загрузка фото через Glide
        String photoUrl = pet.getPhotoUrl();
        if (photoUrl != null && !photoUrl.trim().isEmpty()) {
            if (photoUrl.startsWith("/")) {
                photoUrl = BuildConfig.SERVER_BASE_URL + photoUrl.replaceFirst("^/", "");
            }
            currentPhotoUrl = photoUrl;

            Glide.with(requireContext())
                    .load(photoUrl)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .centerCrop()
                    .into(ivPetPhoto);
        } else {
            currentPhotoUrl = "";
        }

        petCardView.setTranslationX(0);
        petCardView.setTranslationY(0);
        petCardView.setRotation(0);
    }

    // Красивое модальное окно с полупрозрачным фоном, закругленными углами и анимацией
    private void showFullImageDialog(String url) {
        Dialog dialog = new Dialog(requireContext(), android.R.style.Theme_Translucent_NoTitleBar);

        // Корневой макет с полупрозрачным темным фоном (70% чёрного)
        FrameLayout rootLayout = new FrameLayout(requireContext());
        rootLayout.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        rootLayout.setBackgroundColor(Color.parseColor("#B3000000"));

        // ImageView для фото (чуть шире карточки, без закругленных углов)
        ImageView fullImageView = new ImageView(requireContext());
        int horizontalMargin = dpToPx(12); // Чуть шире карточки (отступы по бокам всего 12dp)
        FrameLayout.LayoutParams imageParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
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

        // Начальное состояние для анимации появления (прозрачность 0, уменьшенный масштаб)
        rootLayout.setAlpha(0f);
        fullImageView.setScaleX(0.9f);
        fullImageView.setScaleY(0.9f);

        // Плавная анимация появления
        rootLayout.animate().alpha(1f).setDuration(200).start();
        fullImageView.animate().scaleX(1f).scaleY(1f).setDuration(200).start();

        // Закрытие по клику с плавной анимацией исчезновения
        View.OnClickListener dismissListener = v -> {
            rootLayout.animate()
                    .alpha(0f)
                    .setDuration(180)
                    .withEndAction(dialog::dismiss)
                    .start();
            fullImageView.animate()
                    .scaleX(0.9f)
                    .scaleY(0.9f)
                    .setDuration(180)
                    .start();
        };

        rootLayout.setOnClickListener(dismissListener);
        fullImageView.setOnClickListener(dismissListener);

        dialog.show();
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupSwipeAndLongPressGesture() {
        final Handler handler = new Handler(Looper.getMainLooper());
        final Runnable longPressRunnable = () -> {
            if (!currentPhotoUrl.isEmpty()) {
                longPressTriggered = true;
                showFullImageDialog(currentPhotoUrl);
            }
        };

        petCardView.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    longPressTriggered = false;
                    dX = v.getX() - event.getRawX();
                    dY = v.getY() - event.getRawY();
                    startX = event.getRawX();
                    startY = event.getRawY();

                    // Запускаем таймер зажима на 500мс
                    handler.postDelayed(longPressRunnable, 500);
                    return true;

                case MotionEvent.ACTION_MOVE:
                    float deltaXMove = Math.abs(event.getRawX() - startX);
                    float deltaYMove = Math.abs(event.getRawY() - startY);

                    // Если палец сдвинулся больше чем на 15 пикселей — это свайп, отменяем зажим
                    if (deltaXMove > 15 || deltaYMove > 15) {
                        handler.removeCallbacks(longPressRunnable);
                    }

                    float newX = event.getRawX() + dX;
                    v.setTranslationX(newX);
                    v.setRotation(newX / 25f);
                    return true;

                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    // Отменяем таймер зажима при отпускании пальца
                    handler.removeCallbacks(longPressRunnable);

                    float deltaX = event.getRawX() - startX;
                    float deltaY = event.getRawY() - startY;
                    if (longPressTriggered) {
                        // Долгое нажатие уже открыло увеличенное фото.
                        longPressTriggered = false;
                    } else if (Math.abs(deltaX) < 15 && Math.abs(deltaY) < 15) {
                        // Короткое нажатие открывает расширенную анкету.
                        if (petList != null && currentIndex < petList.size()) {
                            Intent intent = new Intent(requireContext(), PetDetailsActivity.class);
                            intent.putExtra(PetDetailsActivity.EXTRA_PET_ID,
                                    petList.get(currentIndex).getId());
                            startActivity(intent);
                        }
                    } else if (Math.abs(deltaX) > 250) {
                        swipeCard(deltaX > 0);
                    } else {
                        v.animate()
                                .translationX(0)
                                .translationY(0)
                                .rotation(0)
                                .setDuration(200)
                                .start();
                    }
                    return true;
            }
            return false;
        });
    }

    private void swipeCard(boolean isRight) {
        if (petList == null || petList.isEmpty() || currentIndex >= petList.size()) return;

        // Свайп вправо / правая кнопка — добавляем текущего питомца в избранное
        if (isRight) {
            addCurrentPetToFavorites();
        }

        float targetX = isRight ? 1200f : -1200f;
        petCardView.animate()
                .translationX(targetX)
                .rotation(isRight ? 30f : -30f)
                .setDuration(250)
                .withEndAction(this::showNextPet)
                .start();
    }

    private void addCurrentPetToFavorites() {
        if (getContext() == null) return;
        Pet pet = petList.get(currentIndex);
        int userId = SessionManager.getUserId(requireContext());
        if (userId == -1) return;

        ApiClient.getApi().addFavorite(userId, pet.getId()).enqueue(new Callback<Pet>() {
            @Override
            public void onResponse(Call<Pet> call, Response<Pet> response) {
                if (!isAdded()) return;
                // Успешные инфо-тосты ("Добавлено", "Уже в избранном") убраны.
                // Оставляем только тосты при ошибке сервера:
                if (!response.isSuccessful() && response.code() != 201 && response.code() != 200) {
                    toast("Не удалось добавить в избранное: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<Pet> call, Throwable t) {
                if (!isAdded()) return;
                Log.e("FAVORITES", "add failed", t);
                // Ошибочный тост оставляем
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

        currentIndex++;
        if (currentIndex >= petList.size()) {
            currentIndex = 0;
        }

        displayPet(petList.get(currentIndex));
    }
}