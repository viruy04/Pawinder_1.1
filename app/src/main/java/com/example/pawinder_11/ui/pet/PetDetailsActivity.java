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
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PetDetailsActivity extends AppCompatActivity {
    public static final String EXTRA_PET_ID = "pet_id";

    private ImageView photo;
    private ProgressBar progress;
    private TextView error;
    private TextView name, subtitle, sex, birthday, age, activity;
    private TextView description, habits, temperament, type;
    private String currentPhotoUrl = "";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pet_details);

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
            showError("Не удалось определить питомца.");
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
                                            "Не удалось загрузить карточку. Код: "
                                                    + response.code());
                                }
                            }

                            @Override
                            public void onFailure(Call<Pet> call, Throwable t) {
                                progress.setVisibility(View.GONE);
                                showError("Нет связи с сервером. Проверь подключение к интернету.");
                            }
                        });
    }

    private void renderPet(Pet pet) {
        String petName = valueOr(pet.getName(), "Без имени");
        name.setText(petName);

        String breed = valueOr(pet.getBreed(), "Порода не указана");
        String typeName =
                pet.getType() == null ? "Питомец" : valueOr(pet.getType().getTypeName(), "Питомец");
        subtitle.setText(breed);
        type.setText(typeName);

        String sexName =
                pet.getSex() == null
                        ? "Не указан"
                        : valueOr(pet.getSex().getSexName(), "Не указан");
        sex.setText(sexName);

        String birthdayValue = valueOr(pet.getBirthday(), "Не указана");
        birthday.setText(formatBirthday(birthdayValue));
        age.setText(formatAge(pet.getBirthday()));
        activity.setText(valueOr(pet.getActivityLevel(), "Не указана"));
        translateInto(description, valueOr(pet.getDescription(), "Описание пока не добавлено."));
        translateInto(habits, valueOr(pet.getHabits(), "Привычки пока не указаны."));
        translateInto(temperament, valueOr(pet.getTemperament(), "Не указан"));

        String photoUrl = pet.getPhotoUrl();
        if (photoUrl != null && !photoUrl.trim().isEmpty()) {
            if (photoUrl.startsWith("/")) {
                photoUrl = BuildConfig.SERVER_BASE_URL.replaceAll("/$", "") + photoUrl;
            }
            final String loadedPhotoUrl = photoUrl.trim();
            currentPhotoUrl = loadedPhotoUrl;
            photo.setImageResource(R.drawable.image_1);
            Glide.with(photo)
                    .load(loadedPhotoUrl)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .centerCrop()
                    .placeholder(R.drawable.image_1)
                    .fallback(R.drawable.image_1)
                    .error(R.drawable.image_1)
                    .into(photo);
        } else {
            currentPhotoUrl = "";
            photo.setImageResource(R.drawable.image_1);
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
        if (birthdayValue == null || birthdayValue.trim().isEmpty()) return "Не указана";
        try {
            SimpleDateFormat source = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
            source.setLenient(false);
            Date date = source.parse(birthdayValue);
            return date == null
                    ? birthdayValue
                    : new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(date);
        } catch (ParseException ex) {
            return birthdayValue;
        }
    }

    private String formatAge(String birthdayValue) {
        if (birthdayValue == null || birthdayValue.trim().isEmpty()) return "Возраст не указан";
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        format.setLenient(false);
        try {
            Date birthDate = format.parse(birthdayValue);
            if (birthDate == null) return "Возраст не удалось определить";

            Calendar birth = Calendar.getInstance();
            birth.setTime(birthDate);
            Calendar today = Calendar.getInstance();
            if (birth.after(today)) return "Дата рождения указана некорректно";

            int years = today.get(Calendar.YEAR) - birth.get(Calendar.YEAR);
            int months = today.get(Calendar.MONTH) - birth.get(Calendar.MONTH);
            if (today.get(Calendar.DAY_OF_MONTH) < birth.get(Calendar.DAY_OF_MONTH)) months--;
            if (months < 0) {
                years--;
                months += 12;
            }

            if (years == 0 && months == 0) return "Меньше месяца";
            if (years == 0) return months + " " + plural(months, "месяц", "месяца", "месяцев");
            if (months == 0) return years + " " + plural(years, "год", "года", "лет");
            return years
                    + " "
                    + plural(years, "год", "года", "лет")
                    + " "
                    + months
                    + " "
                    + plural(months, "месяц", "месяца", "месяцев");
        } catch (ParseException ex) {
            return "Возраст не удалось определить";
        }
    }

    private String plural(int number, String one, String few, String many) {
        int n = Math.abs(number) % 100;
        int n1 = n % 10;
        if (n > 10 && n < 20) return many;
        if (n1 > 1 && n1 < 5) return few;
        if (n1 == 1) return one;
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
