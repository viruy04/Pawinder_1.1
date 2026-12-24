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
import com.example.pawinder_11.utils.PetAge;
import com.example.pawinder_11.utils.PlaceText;
import com.example.pawinder_11.utils.TranslationManager;
import com.example.pawinder_11.utils.UiText;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PetDetailsActivity extends AppCompatActivity {
    public static final String EXTRA_PET_ID = "pet_id";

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
        String location = "";
        Pet.Shelter shelter = pet.getShelter();
        String phone = shelter == null ? null : shelter.getPhone();
        TextView contact = findViewById(R.id.tvPetDetailsContact);
        contact.setText(valueOr(phone, tr("Контакты не указаны")));
        if (shelter != null && shelter.getCity() != null) {
            String cityName = shelter.getCity().getName();
            if (cityName != null && !cityName.isBlank()) {
                location = " · " + PlaceText.display(this, cityName);
            }
        }
        translateInto(subtitle, subtitleText, location);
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
        age.setText(PetAge.format(this, pet.getBirthday()));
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
        translateInto(view, sourceText, "");
    }

    private void translateInto(TextView view, String sourceText, String suffix) {
        view.setText(TranslationManager.initialText(this, sourceText) + suffix);
        TranslationManager.translateForDisplay(
                this,
                sourceText,
                new TranslationManager.TranslationCallback() {
                    @Override
                    public void onSuccess(String translatedText) {
                        if (!isFinishing() && !isDestroyed()) {
                            view.setText(translatedText + suffix);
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

    private String valueOr(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }

    private void showError(String message) {
        error.setText(message);
        error.setVisibility(View.VISIBLE);
    }
}
