package com.example.pawinder_11.ui.favorites;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import com.bumptech.glide.Glide;
import com.example.pawinder_11.R;
import com.example.pawinder_11.api.ApiClient;
import com.example.pawinder_11.model.Avatar;
import com.example.pawinder_11.model.AvatarUpdateRequest;
import com.example.pawinder_11.model.City;
import com.example.pawinder_11.model.Country;
import com.example.pawinder_11.model.Pet;
import com.example.pawinder_11.model.Profile;
import com.example.pawinder_11.model.ProfileUpdateRequest;
import com.example.pawinder_11.ui.auth.LoginActivity;
import com.example.pawinder_11.ui.main.MainActivity;
import com.example.pawinder_11.ui.pet.PetDetailsActivity;
import com.example.pawinder_11.utils.CustomToast;
import com.example.pawinder_11.utils.LanguageManager;
import com.example.pawinder_11.utils.PlaceText;
import com.example.pawinder_11.utils.ProfileName;
import com.example.pawinder_11.utils.SessionManager;
import com.example.pawinder_11.utils.TranslationManager;
import com.example.pawinder_11.utils.UiText;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FavoritesFragment extends Fragment {

    private static final String MSG_LOADING = "Загрузка…";
    private static final String AVATAR_LOG_TAG = "AVATAR";
    private static final String MSG_NO_CONNECTION = "Нет связи с сервером";
    private static final int HTTP_BAD_REQUEST = 400;

    private ImageView avatar;
    private TextView tvNickname;
    private TextView tvSurname;
    private TextView tvName;
    private TextView tvEmail;
    private TextView tvCountry;
    private TextView tvCity;

    private Profile profile;

    private final int[] avatars = {
        R.drawable.image_1,
        R.drawable.image_2,
        R.drawable.image_3,
        R.drawable.image_4,
        R.drawable.image_5,
        R.drawable.image_6,
        R.drawable.image_7,
        R.drawable.image_8,
        R.drawable.image_9
    };

    private LinearLayout favoritesList;

    public FavoritesFragment() {
        super(R.layout.fragment_favorites);
    }

    private String tr(String ru) {
        return UiText.t(getContext(), ru);
    }

    /** Перерисовывает весь экран профиля на выбранном языке. */
    public void refreshLanguage() {
        if (!isAdded() || getView() == null) return;
        UiText.apply(requireContext(), getView());
        updateLanguageButton();
        if (profile != null) {
            bindProfile();
        } else {
            showProfileLoadingState();
        }
        loadFavorites();
    }

    private void updateLanguageButton() {
        TextView btnLanguage = getView() == null ? null : getView().findViewById(R.id.btnLanguage);
        if (btnLanguage != null) {
            btnLanguage.setText(
                    LanguageManager.getLanguage(requireContext()).toUpperCase(Locale.ROOT));
        }
    }

    private void setupLanguageButton(View root) {
        TextView btnLanguage = root.findViewById(R.id.btnLanguage);
        if (btnLanguage == null) return;
        updateLanguageButton();
        btnLanguage.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(requireContext(), v);
            popup.getMenu().add("Русский (RU)");
            popup.getMenu().add("English (EN)");
            popup.setOnMenuItemClickListener(item -> {
                String selectedLang = item.getTitle().toString().contains("RU") ? "ru" : "en";
                if (selectedLang.equals(LanguageManager.getLanguage(requireContext()))) {
                    return true;
                }
                LanguageManager.setLanguage(requireContext(), selectedLang);
                // Нижняя навигация принадлежит Activity
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).onLanguageChanged();
                }
                refreshLanguage();
                return true;
            });
            popup.show();
        });
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        avatar = view.findViewById(R.id.ivAvatar);

        avatar.setOnClickListener(v -> showAvatarChooser());

        ImageView editAvatar = view.findViewById(R.id.ivEditAvatar);
        if (editAvatar != null) {
            editAvatar.setOnClickListener(v -> showAvatarChooser());
        }

        favoritesList = view.findViewById(R.id.favoritesList);
        tvNickname = view.findViewById(R.id.tvNickname);
        tvSurname = view.findViewById(R.id.tvSurname);
        tvName = view.findViewById(R.id.tvName);
        tvEmail = view.findViewById(R.id.tvEmail);
        tvCountry = view.findViewById(R.id.tvCountry);
        tvCity = view.findViewById(R.id.tvCity);

        tvNickname.setText(SessionManager.getNickname(requireContext()));

        UiText.apply(requireContext(), view);
        setupLanguageButton(view);

        showProfileLoadingState();
        loadProfile();

        view.findViewById(R.id.btnEditProfile).setOnClickListener(v -> showEditDialog());

        view.findViewById(R.id.btnLogout)
                .setOnClickListener(v -> {
                    SessionManager.logout(requireContext());
                    Intent intent = new Intent(requireContext(), LoginActivity.class);
                    intent.addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadFavorites();
    }

    // ---------- ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ КАСТОМНЫХ ТОСТОВ ----------

    private void showErrorToast(String text) {
        if (getContext() != null) {
            CustomToast.showError(requireContext(), text);
        }
    }

    private void showInfoToast(String text) {
        if (getContext() != null) {
            CustomToast.showInfo(requireContext(), text);
        }
    }

    // ---------- Избранное ----------

    private void loadFavorites() {
        int userId = SessionManager.getUserId(requireContext());
        if (userId == -1) return;

        showFavoritesMessage(tr(MSG_LOADING));
        ApiClient.getApi()
                .getFavorites(userId)
                .enqueue(
                        new Callback<List<Pet>>() {
                            @Override
                            public void onResponse(
                                    Call<List<Pet>> call, Response<List<Pet>> response) {
                                if (!isAdded()) return;
                                if (response.isSuccessful() && response.body() != null) {
                                    renderFavorites(response.body());
                                } else {
                                    showFavoritesMessage(
                                            tr("Не удалось загрузить избранное")
                                                    + ": "
                                                    + response.code());
                                }
                            }

                            @Override
                            public void onFailure(Call<List<Pet>> call, Throwable t) {
                                if (!isAdded()) return;
                                showFavoritesMessage(tr(MSG_NO_CONNECTION));
                            }
                        });
    }

    private void renderFavorites(List<Pet> favorites) {
        favoritesList.removeAllViews();
        if (favorites.isEmpty()) {
            showFavoritesMessage(tr("Пока ничего нет. Свайпните вправо, чтобы добавить питомца."));
            return;
        }

        for (Pet pet : favorites) {
            View item =
                    getLayoutInflater().inflate(R.layout.item_favorite_pet, favoritesList, false);
            TextView tvFavName = item.findViewById(R.id.tvFavName);
            TextView tvFavShelterInfo = item.findViewById(R.id.tvFavShelterInfo);
            ImageView ivFavPhoto = item.findViewById(R.id.ivFavPhoto);
            View btnFavRemove = item.findViewById(R.id.btnFavRemove);

            tvFavName.setText(TranslationManager.initialText(requireContext(), pet.getName()));

            Pet.Shelter shelter = pet.getShelter();
            StringBuilder shelterInfo = new StringBuilder();
            if (shelter != null) {
                if (shelter.getCity() != null
                        && shelter.getCity().getName() != null
                        && !shelter.getCity().getName().isBlank()) {
                    shelterInfo.append(
                            PlaceText.display(requireContext(), shelter.getCity().getName()));
                }
                if (shelter.getName() != null && !shelter.getName().isBlank()) {
                    if (shelterInfo.length() > 0) {
                        shelterInfo.append(" · ");
                    }
                    shelterInfo.append(PlaceText.display(requireContext(), shelter.getName()));
                }
                if (shelter.getAddress() != null && !shelter.getAddress().isBlank()) {
                    if (shelterInfo.length() > 0) {
                        shelterInfo.append("\n");
                    }
                    shelterInfo
                            .append(tr("Адрес"))
                            .append(": ")
                            .append(PlaceText.display(requireContext(), shelter.getAddress()));
                }
            }
            if (shelterInfo.length() > 0) {
                tvFavShelterInfo.setText(shelterInfo.toString());
                tvFavShelterInfo.setVisibility(View.VISIBLE);
            } else {
                tvFavShelterInfo.setVisibility(View.GONE);
            }

            TranslationManager.translateForDisplay(
                    requireContext(),
                    pet.getName(),
                    new TranslationManager.TranslationCallback() {
                        @Override
                        public void onSuccess(String translatedText) {
                            if (isAdded()) {
                                tvFavName.setText(translatedText);
                            }
                        }

                        @Override
                        public void onError(Throwable t) {
                            if (isAdded()) {
                                tvFavName.setText(pet.getName());
                            }
                        }
                    });

            String url = pet.getPhotoUrl();
            if (url != null && !url.trim().isEmpty()) {
                if (url.startsWith("/")) {
                    url = "https://pawinder-server.onrender.com" + url;
                }
                Glide.with(this).load(url).centerCrop().into(ivFavPhoto);
            }

            btnFavRemove.setOnClickListener(v -> removeFavorite(pet));
            item.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), PetDetailsActivity.class);
                intent.putExtra(PetDetailsActivity.EXTRA_PET_ID, pet.getId());
                startActivity(intent);
            });
            favoritesList.addView(item);
        }
    }

    private void removeFavorite(Pet pet) {
        int userId = SessionManager.getUserId(requireContext());
        ApiClient.getApi()
                .removeFavorite(userId, pet.getId())
                .enqueue(
                        new Callback<Void>() {
                            @Override
                            public void onResponse(Call<Void> call, Response<Void> response) {
                                if (!isAdded()) return;
                                if (response.isSuccessful()) {
                                    loadFavorites();
                                } else {
                                    showErrorToast(
                                            tr("Не удалось удалить") + ": " + response.code());
                                }
                            }

                            @Override
                            public void onFailure(Call<Void> call, Throwable t) {
                                if (!isAdded()) return;
                                showErrorToast(MSG_NO_CONNECTION);
                            }
                        });
    }

    private void showFavoritesMessage(String text) {
        favoritesList.removeAllViews();
        TextView message = new TextView(requireContext());
        message.setText(text);
        message.setTextColor(0xFF555555);
        message.setTextSize(16);
        favoritesList.addView(message);
    }

    // ---------- Профиль ----------

    private void showProfileLoadingState() {
        tvName.setText(tr(MSG_LOADING));
        tvSurname.setText("");
        tvEmail.setText(tr(MSG_LOADING));
        tvCountry.setText(tr(MSG_LOADING));
        tvCity.setText("");
    }

    private void showProfileErrorState(String message) {
        tvName.setText(message);
        tvSurname.setText("");
        tvEmail.setText("—");
        tvCountry.setText("—");
        tvCity.setText("");
    }

    private void loadProfile() {
        int userId = SessionManager.getUserId(requireContext());
        if (userId == -1) return;

        showProfileLoadingState();

        ApiClient.getApi()
                .getProfile(userId)
                .enqueue(
                        new Callback<Profile>() {
                            @Override
                            public void onResponse(Call<Profile> call, Response<Profile> response) {
                                if (!isAdded()) return;
                                if (response.isSuccessful() && response.body() != null) {
                                    profile = response.body();
                                    bindProfile();
                                } else {
                                    showProfileErrorState(tr("Не удалось загрузить"));
                                    showErrorToast(
                                            tr("Не удалось загрузить профиль")
                                                    + ": "
                                                    + response.code());
                                }
                            }

                            @Override
                            public void onFailure(Call<Profile> call, Throwable t) {
                                if (!isAdded()) return;
                                showProfileErrorState(tr(MSG_NO_CONNECTION));
                                showErrorToast(MSG_NO_CONNECTION);
                            }
                        });
    }

    private void bindProfile() {
        if (profile == null) return;

        tvNickname.setText(
                orDefault(profile.getNickname(), SessionManager.getNickname(requireContext())));

        int localAvatarId = SessionManager.getAvatarId(requireContext());
        Integer effectiveAvatarId = localAvatarId != -1 ? localAvatarId : profile.getIdAvatar();
        avatar.setImageResource(resolveAvatarResource(profile.getAvatar(), effectiveAvatarId));

        String name = profile.getName();
        String surname = profile.getSurname();
        boolean hasName = name != null && !name.trim().isEmpty();
        boolean hasSurname = surname != null && !surname.trim().isEmpty();

        if (hasName && hasSurname) {
            tvName.setText(name);
            tvSurname.setText(surname);
        } else if (hasName) {
            tvName.setText(name);
            tvSurname.setText("");
        } else if (hasSurname) {
            tvName.setText(surname);
            tvSurname.setText("");
        } else {
            tvName.setText(tr("Не указано"));
            tvSurname.setText("");
        }

        tvEmail.setText(orDefault(profile.getEmail(), tr("Не указана")));

        bindLocation(profile.getCountry(), profile.getCity());
    }

    /** Страна и город приходят с сервера на одном языке — переводим их под язык интерфейса. */
    private void bindLocation(String country, String city) {
        boolean hasCountry = country != null && !country.trim().isEmpty();
        boolean hasCity = city != null && !city.trim().isEmpty();

        if (!hasCountry && !hasCity) {
            tvCountry.setText(tr("Не указано"));
            tvCity.setText("");
            return;
        }

        showLocation(hasCountry ? country : city, hasCountry && hasCity ? city : null);

        if (hasCountry) {
            TranslationManager.translateText(
                    requireContext(),
                    country,
                    new TranslationManager.TranslationCallback() {
                        @Override
                        public void onSuccess(String translatedCountry) {
                            if (!isAdded() || profile == null) return;
                            if (hasCity) {
                                TranslationManager.translateText(
                                        requireContext(),
                                        city,
                                        new TranslationManager.TranslationCallback() {
                                            @Override
                                            public void onSuccess(String translatedCity) {
                                                if (isAdded()) {
                                                    showLocation(translatedCountry, translatedCity);
                                                }
                                            }

                                            @Override
                                            public void onError(Throwable t) {}
                                        });
                            } else {
                                showLocation(translatedCountry, null);
                            }
                        }

                        @Override
                        public void onError(Throwable t) {}
                    });
        } else {
            TranslationManager.translateText(
                    requireContext(),
                    city,
                    new TranslationManager.TranslationCallback() {
                        @Override
                        public void onSuccess(String translatedCity) {
                            if (isAdded()) showLocation(translatedCity, null);
                        }

                        @Override
                        public void onError(Throwable t) {}
                    });
        }
    }

    private void showLocation(String first, String second) {
        if (second != null) {
            tvCountry.setText(getString(R.string.country_with_separator, first));
            tvCity.setText(second);
        } else {
            tvCountry.setText(first);
            tvCity.setText("");
        }
    }

    private static String orDefault(String value, String fallback) {
        return (value == null || value.trim().isEmpty()) ? fallback : value;
    }

    // ---------- Редактирование профиля ----------

    private void showEditDialog() {
        if (profile == null) {
            showInfoToast("Профиль ещё загружается");
            return;
        }

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_edit_profile, null);
        EditText etName = dialogView.findViewById(R.id.etName);
        EditText etSurname = dialogView.findViewById(R.id.etSurname);
        Spinner spCountry = dialogView.findViewById(R.id.spCountry);
        Spinner spCity = dialogView.findViewById(R.id.spCity);

        etName.setText(profile.getName());
        etSurname.setText(profile.getSurname());

        List<Country> countries = new ArrayList<>();
        List<City> cities = new ArrayList<>();
        AtomicReference<Integer> cityToSelect = new AtomicReference<>(profile.getIdCity());

        spCountry.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent, View v, int position, long id) {
                        cities.clear();
                        if (position == 0) {
                            bindCities(spCity, cities, null);
                            return;
                        }
                        int countryId = countries.get(position - 1).getId();
                        ApiClient.getApi()
                                .getCities(countryId)
                                .enqueue(
                                        new Callback<List<City>>() {
                                            @Override
                                            public void onResponse(
                                                    Call<List<City>> call,
                                                    Response<List<City>> response) {
                                                if (!isAdded()) return;
                                                if (response.isSuccessful()
                                                        && response.body() != null) {
                                                    cities.clear();
                                                    cities.addAll(response.body());
                                                    bindCities(
                                                            spCity,
                                                            cities,
                                                            cityToSelect.getAndSet(null));
                                                }
                                            }

                                            @Override
                                            public void onFailure(
                                                    Call<List<City>> call, Throwable t) {
                                                if (!isAdded()) return;
                                                showErrorToast("Не удалось загрузить города");
                                            }
                                        });
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                });

        ApiClient.getApi()
                .getCountries()
                .enqueue(
                        new Callback<List<Country>>() {
                            @Override
                            public void onResponse(
                                    Call<List<Country>> call, Response<List<Country>> response) {
                                if (!isAdded()) return;
                                if (response.isSuccessful() && response.body() != null) {
                                    countries.addAll(response.body());
                                    List<String> names = new ArrayList<>();
                                    names.add(tr("— страна не выбрана —"));
                                    int selection = 0;
                                    for (int i = 0; i < countries.size(); i++) {
                                        names.add(countries.get(i).getCountry());
                                        if (profile.getIdCountry() != null
                                                && countries.get(i).getId()
                                                        == profile.getIdCountry()) {
                                            selection = i + 1;
                                        }
                                    }
                                    ArrayAdapter<String> countryAdapter =
                                            new ArrayAdapter<>(
                                                    requireContext(),
                                                    R.layout.spinner_selected_item,
                                                    names);
                                    countryAdapter.setDropDownViewResource(
                                            R.layout.spinner_dropdown_item);
                                    spCountry.setAdapter(countryAdapter);
                                    spCountry.setBackgroundResource(R.drawable.bg_spinner);
                                    spCountry.setPopupBackgroundResource(
                                            R.drawable.bg_spinner_popup);
                                    spCountry.setSelection(selection);
                                }
                            }

                            @Override
                            public void onFailure(Call<List<Country>> call, Throwable t) {
                                if (!isAdded()) return;
                                showErrorToast("Не удалось загрузить страны");
                            }
                        });

        AlertDialog dialog =
                new AlertDialog.Builder(requireContext(), R.style.Theme_Pawinder_Dialog)
                        .setTitle(tr("Редактировать профиль"))
                        .setView(dialogView)
                        .setPositiveButton(tr("Сохранить"), null)
                        .setNegativeButton(tr("Отмена"), null)
                        .create();

        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(R.drawable.bg_paw_dialog);
        }
        styleDialogButtons(dialog);
        UiText.apply(requireContext(), dialogView);

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    int countryPos = spCountry.getSelectedItemPosition();
                    int cityPos = spCity.getSelectedItemPosition();

                    if (countryPos > 0 && (cityPos <= 0 || cityPos > cities.size())) {
                        showErrorToast("Пожалуйста, выберите город");
                        return;
                    }

                    Integer idCity =
                            (cityPos > 0 && cityPos <= cities.size())
                                    ? cities.get(cityPos - 1).getId()
                                    : null;

                    String name = ProfileName.normalize(etName.getText().toString());
                    if (!ProfileName.valid(name)) {
                        etName.setError(
                                UiText.t(
                                        requireContext(),
                                        "Имя: от 1 до 45 букв. Между буквами допустимы пробел, дефис и апостроф."));
                        etName.requestFocus();
                        return;
                    }
                    saveProfile(name, etSurname.getText().toString(), idCity);

                    dialog.dismiss();
                });
    }

    private void styleDialogButtons(AlertDialog dialog) {
        int brown = android.graphics.Color.parseColor("#8A5A2E");
        if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(android.graphics.Color.WHITE);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setBackgroundTintList(android.content.res.ColorStateList.valueOf(brown));
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setBackgroundResource(R.drawable.bg_dialog_button);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setElevation(0f);
            android.widget.Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setMinWidth(0);
            positive.setMinimumWidth(0);
            positive.setMinHeight(0);
            positive.setMinimumHeight(0);
            positive.setPadding(dpToPx(16), dpToPx(8), dpToPx(16), dpToPx(8));
        }
        if (dialog.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(brown);
        }
    }

    private void bindCities(Spinner spinner, List<City> cities, Integer selectedId) {
        List<String> names = new ArrayList<>();
        names.add(tr("— город не выбран —"));
        int selection = 0;
        for (int i = 0; i < cities.size(); i++) {
            names.add(cities.get(i).getCity());
            if (selectedId != null && cities.get(i).getId() == selectedId) {
                selection = i + 1;
            }
        }
        ArrayAdapter<String> cityAdapter =
                new ArrayAdapter<>(requireContext(), R.layout.spinner_selected_item, names);
        cityAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinner.setAdapter(cityAdapter);
        spinner.setBackgroundResource(R.drawable.bg_spinner);
        spinner.setPopupBackgroundResource(R.drawable.bg_spinner_popup);
        spinner.setSelection(selection);
    }

    private void saveProfile(String name, String surname, Integer idCity) {
        int userId = SessionManager.getUserId(requireContext());
        ProfileUpdateRequest body = new ProfileUpdateRequest(name.trim(), surname.trim(), idCity);
        ApiClient.getApi()
                .updateProfile(userId, body)
                .enqueue(
                        new Callback<Profile>() {
                            @Override
                            public void onResponse(Call<Profile> call, Response<Profile> response) {
                                if (!isAdded()) return;
                                if (response.isSuccessful() && response.body() != null) {
                                    profile = response.body();
                                    bindProfile();
                                } else if (response.code() == HTTP_BAD_REQUEST) {
                                    showErrorToast("Проверьте введённые данные");
                                } else {
                                    showErrorToast(tr("Ошибка сервера") + ": " + response.code());
                                }
                            }

                            @Override
                            public void onFailure(Call<Profile> call, Throwable t) {
                                if (!isAdded()) return;
                                showErrorToast(MSG_NO_CONNECTION);
                            }
                        });
    }

    // ---------- Аватар ----------

    /**
     * Находит картинку по имени файла из таблицы avatar (с расширением или без). Если такого
     * ресурса нет — берём image_N по id аватара, иначе картинку по умолчанию.
     */
    private int resolveAvatarResource(@Nullable String imageName, @Nullable Integer avatarId) {
        if (imageName != null && !imageName.trim().isEmpty()) {
            String resName = imageName.trim().toLowerCase(Locale.ROOT);
            int dot = resName.lastIndexOf('.');
            if (dot > 0) {
                resName = resName.substring(0, dot);
            }
            int resId =
                    getResources()
                            .getIdentifier(resName, "drawable", requireContext().getPackageName());
            if (resId != 0) {
                return resId;
            }
        }
        if (avatarId != null && avatarId > 0) {
            if (avatarId >= 1 && avatarId <= avatars.length) {
                return avatars[avatarId - 1];
            }
            int index = (avatarId % 10000) - 1;
            if (index < 0) index = (avatarId % 10) - 1;
            if (index >= 0 && index < avatars.length) {
                return avatars[index];
            }
        }
        return R.drawable.image_def;
    }

    private void showAvatarChooser() {
        if (profile == null) {
            showInfoToast("Профиль ещё загружается");
            return;
        }
        ApiClient.getApi()
                .getAvatars()
                .enqueue(
                        new Callback<List<Avatar>>() {
                            @Override
                            public void onResponse(
                                    Call<List<Avatar>> call, Response<List<Avatar>> response) {
                                if (!isAdded()) return;
                                if (response.isSuccessful()
                                        && response.body() != null
                                        && !response.body().isEmpty()) {
                                    showAvatarDialog(response.body());
                                } else {
                                    Log.w(
                                            AVATAR_LOG_TAG,
                                            "Ошибка запроса аватарок ("
                                                    + response.code()
                                                    + "), используем резервный выбор");
                                    showLocalAvatarDialog();
                                }
                            }

                            @Override
                            public void onFailure(Call<List<Avatar>> call, Throwable t) {
                                if (!isAdded()) return;
                                Log.w(
                                        AVATAR_LOG_TAG,
                                        "Сбой сети при запросе аватарок, используем резервный выбор",
                                        t);
                                showLocalAvatarDialog();
                            }
                        });
    }

    private void showLocalAvatarDialog() {
        List<Avatar> localAvatars = new ArrayList<>();
        localAvatars.add(new Avatar(1, "image_1.png"));
        localAvatars.add(new Avatar(2, "image_2.png"));
        localAvatars.add(new Avatar(3, "image_3.png"));
        localAvatars.add(new Avatar(30004, "image_4.png"));
        localAvatars.add(new Avatar(30005, "image_5.png"));
        localAvatars.add(new Avatar(30006, "image_6.png"));
        localAvatars.add(new Avatar(30007, "image_7.png"));
        localAvatars.add(new Avatar(30008, "image_8.png"));
        localAvatars.add(new Avatar(30009, "image_9.png"));
        showAvatarDialog(localAvatars);
    }

    private void showAvatarDialog(List<Avatar> options) {
        GridLayout grid = new GridLayout(requireContext());
        grid.setColumnCount(3);

        int padding = dpToPx(10);
        grid.setPadding(padding, padding, padding, padding);

        ScrollView scroll = new ScrollView(requireContext());
        scroll.addView(grid);

        AlertDialog dialog =
                new AlertDialog.Builder(requireContext(), R.style.Theme_Pawinder_Dialog)
                        .setTitle(tr("Выберите аватар"))
                        .setView(scroll)
                        .create();

        for (Avatar option : options) {
            // аватар по умолчанию в выбор не попадает
            if (option.getImageName() != null
                    && option.getImageName().toLowerCase(Locale.ROOT).startsWith("image_def")) {
                continue;
            }
            ImageView imageView = new ImageView(requireContext());
            imageView.setImageResource(
                    resolveAvatarResource(option.getImageName(), option.getId()));
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = dpToPx(85);
            params.height = dpToPx(85);
            params.setMargins(dpToPx(5), dpToPx(5), dpToPx(5), dpToPx(5));
            imageView.setLayoutParams(params);

            imageView.setOnClickListener(v -> {
                dialog.dismiss();
                saveAvatar(option.getId());
            });

            grid.addView(imageView);
        }

        dialog.show();
    }

    private void saveAvatar(int avatarId) {
        SessionManager.saveAvatarId(requireContext(), avatarId);
        avatar.setImageResource(resolveAvatarResource(null, avatarId));

        int userId = SessionManager.getUserId(requireContext());
        if (userId == -1) return;

        ApiClient.getApi()
                .updateAvatar(userId, new AvatarUpdateRequest(avatarId))
                .enqueue(
                        new Callback<Profile>() {
                            @Override
                            public void onResponse(Call<Profile> call, Response<Profile> response) {
                                if (!isAdded()) return;
                                if (response.isSuccessful() && response.body() != null) {
                                    profile = response.body();
                                    bindProfile();
                                } else {
                                    Log.w(
                                            AVATAR_LOG_TAG,
                                            "Сервер вернул "
                                                    + response.code()
                                                    + " при сохранении аватара. Аватар сохранён локально.");
                                }
                            }

                            @Override
                            public void onFailure(Call<Profile> call, Throwable t) {
                                if (!isAdded()) return;
                                Log.w(
                                        AVATAR_LOG_TAG,
                                        "Сбой сети при сохранении аватара. Аватар сохранён локально.",
                                        t);
                            }
                        });
    }

    private int dpToPx(int dp) {
        return (int)
                TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }
}
