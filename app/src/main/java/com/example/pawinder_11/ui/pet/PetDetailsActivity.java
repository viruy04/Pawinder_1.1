package com.example.pawinder_11.ui.pet;

import android.app.Dialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.pawinder_11.BuildConfig;
import com.example.pawinder_11.R;
import com.example.pawinder_11.api.ApiClient;
import com.example.pawinder_11.model.Pet;
import com.example.pawinder_11.utils.TranslationManager;
import com.example.pawinder_11.utils.UiText;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PetDetailsActivity extends AppCompatActivity {
    public static final String EXTRA_PET_ID = "pet_id";

    private static final int PLURAL_TEEN_START = 10;
    private static final int PLURAL_TEEN_END = 20;
    private static final int PLURAL_FEW_START = 1;
    private static final int PLURAL_FEW_END = 5;
    private static final int PLURAL_ONE_ENDING = 1;
    private static final int LAST_TWO_DIGITS_BASE = 100;
    private static final int LAST_DIGIT_BASE = 10;

    private ImageView photo;
    private ProgressBar progress;
    private TextView error;
    private TextView name;
    private TextView subtitle;
    private TextView sex;
    private TextView birthday;
    private TextView age;
    private TextView activity;
    private TextView description;
    private TextView habits;
    private TextView temperament;
    private TextView type;
    private String currentPhotoUrl = "";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pet_details);
        UiText.apply(this, findViewById(android.R.id.content));

        photo = findViewById(R.id.ivPetDetailsPhoto);
        progress = findViewById(R.id.progressPetDetails);
        error = findViewById(R.id.tvPetDetailsError);
        name = findViewById(R.id.tvPetDetailsName);
        subtitle = findViewById(R.id.tvPetDetailsSubtitle);
        sex = findViewById(R.id.tvPetDetailsSex);
        birthday = findViewById(R.id.tvPetDetailsBirthday);
        age = findViewById(R.id.tvPetDetailsAge);
        activity = findViewById(R.id.tvPetDetailsActivity);
        description = findViewById(R.id.tvPetDetailsDescription);
        habits = findViewById(R.id.tvPetDetailsHabits);
        temperament = findViewById(R.id.tvPetDetailsTemperament);
        type = findViewById(R.id.tvPetDetailsType);

        findViewById(R.id.btnPetDetailsBack).setOnClickListener(v -> finish());

        int petId = getIntent().getIntExtra(EXTRA_PET_ID, -1);
        if (petId <= 0) {
            showError(tr("Не удалось определить питомца."));
            return;
        }
        loadPet(petId);
    }

    private void loadPet(int petId) {
        progress.setVisibility(View.VISIBLE);
        error.setVisibility(View.GONE);

        ApiClient.getApi()
                .getPetById(petId)
                .enqueue(
                        new Callback<Pet>() {
                            @Override
                            public void onResponse(Call<Pet> call, Response<Pet> response) {
                                progress.setVisibility(View.GONE);
                                if (response.isSuccessful() && response.body() != null) {
                                    renderPet(response.body());
                                } else {
                                    showError(
                                            tr("Не удалось загрузить карточку. Код")
                                                    + ": "
                                                    + response.code());
                                }
                            }

                            @Override
                            public void onFailure(Call<Pet> call, Throwable t) {
                                progress.setVisibility(View.GONE);
                                showError(
                                        tr(
                                                "Нет связи с сервером. Проверь подключение к интернету."));
                            }
                        });
    }

    private String tr(String ru) {
        return UiText.t(this, ru);
    }

    private void renderPet(Pet pet) {
        translateInto(name, valueOr(pet.getName(), tr("Без имени")));

        String subtitleText = valueOr(pet.getBreed(), tr("Порода не указана"));
        Pet.Shelter shelter = pet.getShelter();
        if (shelter != null && shelter.getCity() != null) {
            String cityName = shelter.getCity().getName();
            if (cityName != null && !cityName.isBlank()) {
                subtitleText += " · " + cityName;
            }
        }
        translateInto(subtitle, subtitleText);
        translateInto(
                type,
                pet.getType() == null
                        ? tr("Питомец")
                        : valueOr(pet.getType().getTypeName(), tr("Питомец")));

        translateInto(
                sex,
                pet.getSex() == null
                        ? tr("Не указан")
                        : valueOr(pet.getSex().getSexName(), tr("Не указан")));

        birthday.setText(formatBirthday(pet.getBirthday()));
        age.setText(formatAge(pet.getBirthday()));
        translateInto(activity, valueOr(pet.getActivityLevel(), tr("Не указана")));

        translateInto(
                description, valueOr(pet.getDescription(), tr("Описание пока не добавлено.")));

        translateInto(habits, valueOr(pet.getHabits(), tr("Привычки пока не указаны.")));
        translateInto(temperament, valueOr(pet.getTemperament(), tr("Не указан")));

        String photoUrl = pet.getPhotoUrl();
        if (photoUrl != null && !photoUrl.trim().isEmpty()) {
            if (photoUrl.startsWith("/")) {
                photoUrl = BuildConfig.SERVER_BASE_URL.replaceAll("/$", "") + photoUrl;
            }
            final String loadedPhotoUrl = photoUrl.trim();
            currentPhotoUrl = loadedPhotoUrl;
            photo.setImageResource(R.drawable.pet_plug);
            Glide.with(photo)
                    .load(loadedPhotoUrl)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .centerCrop()
                    .placeholder(R.drawable.pet_plug)
                    .fallback(R.drawable.pet_plug)
                    .error(R.drawable.pet_plug)
                    .into(photo);
        } else {
            currentPhotoUrl = "";
            photo.setImageResource(R.drawable.pet_plug);
        }

        photo.setOnClickListener(v -> {
            if (!currentPhotoUrl.isEmpty()) {
                showFullImageDialog(currentPhotoUrl);
            }
        });
    }

    private void showFullImageDialog(String url) {
        Dialog dialog = new Dialog(this, android.R.style.Theme_Translucent_NoTitleBar);

        FrameLayout rootLayout = new FrameLayout(this);
        rootLayout.setLayoutParams(
                new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        rootLayout.setBackgroundColor(Color.parseColor("#B3000000"));

        ImageView fullImageView = new ImageView(this);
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

        Glide.with(this).load(url).diskCacheStrategy(DiskCacheStrategy.ALL).into(fullImageView);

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

    private void translateInto(TextView view, String sourceText) {
        view.setText(sourceText);
        TranslationManager.translateText(
                this,
                sourceText,
                new TranslationManager.TranslationCallback() {
                    @Override
                    public void onSuccess(String translatedText) {
                        if (!isFinishing() && !isDestroyed()) {
                            view.setText(translatedText);
                        }
                    }

                    @Override
                    public void onError(Throwable t) {
                        // При недоступности сервиса оставляем исходный текст.
                    }
                });
    }

    private String formatBirthday(String birthdayValue) {
        if (birthdayValue == null || birthdayValue.trim().isEmpty()) return tr("Не указана");
        try {
            LocalDate date = LocalDate.parse(birthdayValue.trim());
            DateTimeFormatter formatter =
                    DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.getDefault());
            return date.format(formatter);
        } catch (DateTimeParseException ex) {
            return birthdayValue;
        }
    }

    private String formatAge(String birthdayValue) {
        if (birthdayValue == null || birthdayValue.trim().isEmpty()) {
            return tr("Возраст не указан");
        }
        try {
            LocalDate birthDate = LocalDate.parse(birthdayValue.trim());
            LocalDate today = LocalDate.now();
            if (birthDate.isAfter(today)) {
                return tr("Дата рождения указана некорректно");
            }

            Period agePeriod = Period.between(birthDate, today);
            int years = agePeriod.getYears();
            int months = agePeriod.getMonths();

            if (UiText.isEnglish(this)) {
                if (years == 0 && months == 0) return tr("Меньше месяца");
                if (years == 0) return months + (months == 1 ? " month" : " months");
                String y = years + (years == 1 ? " year" : " years");
                if (months == 0) return y;
                return y + " " + months + (months == 1 ? " month" : " months");
            }

            if (years == 0 && months == 0) return "Меньше месяца";
            if (years == 0) {
                return months + " " + plural(months, "месяц", "месяца", "месяцев");
            }
            if (months == 0) return years + " " + plural(years, "год", "года", "лет");
            return years
                    + " "
                    + plural(years, "год", "года", "лет")
                    + " "
                    + months
                    + " "
                    + plural(months, "месяц", "месяца", "месяцев");
        } catch (DateTimeParseException ex) {
            return tr("Возраст не удалось определить");
        }
    }

    private String plural(int number, String one, String few, String many) {
        int n = Math.abs(number) % LAST_TWO_DIGITS_BASE;
        int n1 = n % LAST_DIGIT_BASE;
        if (n > PLURAL_TEEN_START && n < PLURAL_TEEN_END) return many;
        if (n1 > PLURAL_FEW_START && n1 < PLURAL_FEW_END) return few;
        if (n1 == PLURAL_ONE_ENDING) return one;
        return many;
    }

    private String valueOr(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }

    private void showError(String message) {
        error.setText(message);
        error.setVisibility(View.VISIBLE);
    }
}
