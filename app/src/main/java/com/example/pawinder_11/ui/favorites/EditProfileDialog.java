package com.example.pawinder_11.ui.favorites;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import com.example.pawinder_11.R;
import com.example.pawinder_11.api.ApiClient;
import com.example.pawinder_11.model.City;
import com.example.pawinder_11.model.Country;
import com.example.pawinder_11.model.Profile;
import com.example.pawinder_11.utils.CustomToast;
import com.example.pawinder_11.utils.ProfileName;
import com.example.pawinder_11.utils.UiText;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EditProfileDialog extends DialogFragment {

    static final String TAG = "edit-profile";
    private static final String NAME = "name";
    private static final String SURNAME = "surname";
    private static final String COUNTRY = "country";
    private static final String CITY = "city";
    private static final int NONE = -1;

    private EditText name;
    private EditText surname;
    private Spinner country;
    private Spinner city;
    private List<Country> countries = Collections.emptyList();
    private List<City> cities = Collections.emptyList();
    private int countryId = NONE;
    private int cityId = NONE;
    private boolean countriesReady;
    private boolean citiesReady;
    private Call<List<Country>> countriesCall;
    private Call<List<City>> citiesCall;

    static EditProfileDialog newInstance(Profile profile) {
        Bundle args = new Bundle();
        args.putString(NAME, profile.getName());
        args.putString(SURNAME, profile.getSurname());
        args.putInt(COUNTRY, profile.getIdCountry() == null ? NONE : profile.getIdCountry());
        args.putInt(CITY, profile.getIdCity() == null ? NONE : profile.getIdCity());

        EditProfileDialog dialog = new EditProfileDialog();
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Bundle draft = savedInstanceState == null ? requireArguments() : savedInstanceState;
        countryId = draft.getInt(COUNTRY, NONE);
        cityId = draft.getInt(CITY, NONE);

        View form =
                requireActivity().getLayoutInflater().inflate(R.layout.dialog_edit_profile, null);
        name = form.findViewById(R.id.etName);
        surname = form.findViewById(R.id.etSurname);
        country = form.findViewById(R.id.spCountry);
        city = form.findViewById(R.id.spCity);
        name.setText(draft.getString(NAME));
        surname.setText(draft.getString(SURNAME));
        // Their positions cannot be restored until the network lists are populated.
        country.setSaveEnabled(false);
        city.setSaveEnabled(false);
        country.setEnabled(false);
        city.setEnabled(false);
        UiText.apply(requireContext(), form);

        country.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent, View view, int position, long id) {
                        if (!countriesReady) return;
                        int selection = selectedId(country, countries, Country::getId);
                        if (selection != countryId) {
                            countryId = selection;
                            cityId = NONE;
                            loadCities();
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                });

        loadCountries();
        return new AlertDialog.Builder(requireContext(), R.style.Theme_Pawinder_Dialog)
                .setTitle(tr("Редактировать профиль"))
                .setView(form)
                .setPositiveButton(tr("Сохранить"), null)
                .setNegativeButton(tr("Отмена"), null)
                .create();
    }

    @Override
    public void onStart() {
        super.onStart();
        AlertDialog dialog = (AlertDialog) requireDialog();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(R.drawable.bg_paw_dialog);
        }
        styleDialogButtons(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> save());
        updateSaveButton();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (name == null) return;
        outState.putString(NAME, name.getText().toString());
        outState.putString(SURNAME, surname.getText().toString());
        int selectedCountry =
                countriesReady ? selectedId(country, countries, Country::getId) : countryId;
        outState.putInt(COUNTRY, selectedCountry);
        outState.putInt(
                CITY,
                selectedCountry != countryId
                        ? NONE
                        : citiesReady ? selectedId(city, cities, City::getId) : cityId);
    }

    @Override
    // Release view and request references when the dialog is destroyed.
    @SuppressWarnings("PMD.NullAssignment")
    public void onDestroyView() {
        if (countriesCall != null) countriesCall.cancel();
        if (citiesCall != null) citiesCall.cancel();
        countriesCall = null;
        citiesCall = null;
        countriesReady = false;
        citiesReady = false;
        name = null;
        surname = null;
        country = null;
        city = null;
        super.onDestroyView();
    }

    private void loadCountries() {
        countriesCall = ApiClient.getApi().getCountries();
        countriesCall.enqueue(
                new Callback<List<Country>>() {
                    @Override
                    public void onResponse(
                            Call<List<Country>> call, Response<List<Country>> response) {
                        if (call != countriesCall || !isAdded()) return;
                        if (!response.isSuccessful() || response.body() == null) {
                            showError("Не удалось загрузить страны");
                            return;
                        }
                        countries = response.body();
                        bind(
                                country,
                                countries,
                                Country::getCountry,
                                Country::getId,
                                "— страна не выбрана —",
                                countryId);
                        // Don't silently clear an existing location if the server doesn't return
                        // its country.
                        if (countryId != NONE
                                && selectedId(country, countries, Country::getId) != countryId) {
                            showError("Не удалось загрузить страны");
                            return;
                        }
                        country.setEnabled(true);
                        countriesReady = true;
                        loadCities();
                    }

                    @Override
                    public void onFailure(Call<List<Country>> call, Throwable error) {
                        if (call == countriesCall && isAdded() && !call.isCanceled()) {
                            showError("Не удалось загрузить страны");
                        }
                    }
                });
    }

    // Invalidate the cancelled call so late responses cannot update the new selection.
    @SuppressWarnings("PMD.NullAssignment")
    private void loadCities() {
        if (citiesCall != null) citiesCall.cancel();
        citiesCall = null;
        cities = Collections.emptyList();
        citiesReady = countryId == NONE;
        city.setEnabled(false);
        bind(city, cities, City::getCity, City::getId, "— город не выбран —", NONE);
        updateSaveButton();
        if (countryId == NONE) return;

        int requestedCountry = countryId;
        citiesCall = ApiClient.getApi().getCities(requestedCountry);
        citiesCall.enqueue(
                new Callback<List<City>>() {
                    @Override
                    public void onResponse(Call<List<City>> call, Response<List<City>> response) {
                        if (!isCurrentCitiesCall(call, requestedCountry)) return;
                        if (!response.isSuccessful() || response.body() == null) {
                            showError("Не удалось загрузить города");
                            return;
                        }
                        cities = response.body();
                        bind(
                                city,
                                cities,
                                City::getCity,
                                City::getId,
                                "— город не выбран —",
                                cityId);
                        citiesReady = true;
                        city.setEnabled(true);
                        updateSaveButton();
                    }

                    @Override
                    public void onFailure(Call<List<City>> call, Throwable error) {
                        if (isCurrentCitiesCall(call, requestedCountry)) {
                            showError("Не удалось загрузить города");
                        }
                    }
                });
    }

    private boolean isCurrentCitiesCall(Call<List<City>> call, int requestedCountry) {
        return call == citiesCall
                && isAdded()
                && !call.isCanceled()
                && selectedId(country, countries, Country::getId) == requestedCountry;
    }

    private <T> void bind(
            Spinner spinner,
            List<T> values,
            Function<T, String> label,
            ToIntFunction<T> id,
            String placeholder,
            int selectedId) {
        List<String> names = new ArrayList<>();
        names.add(tr(placeholder));
        int selection = 0;
        for (int i = 0; i < values.size(); i++) {
            T item = values.get(i);
            names.add(label.apply(item));
            if (id.applyAsInt(item) == selectedId) selection = i + 1;
        }
        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(requireContext(), R.layout.spinner_selected_item, names);
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setBackgroundResource(R.drawable.bg_spinner);
        spinner.setPopupBackgroundResource(R.drawable.bg_spinner_popup);
        spinner.setSelection(selection);
    }

    private static <T> int selectedId(Spinner spinner, List<T> values, ToIntFunction<T> id) {
        int position = spinner.getSelectedItemPosition();
        return position > 0 && position <= values.size()
                ? id.applyAsInt(values.get(position - 1))
                : NONE;
    }

    private void updateSaveButton() {
        AlertDialog dialog = (AlertDialog) getDialog();
        if (dialog != null && dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(countriesReady && citiesReady);
        }
    }

    private void save() {
        if (!countriesReady
                || !citiesReady
                || selectedId(country, countries, Country::getId) != countryId) return;
        int selection = selectedId(city, cities, City::getId);
        if (countryId != NONE && selection == NONE) {
            showError("Пожалуйста, выберите город");
            return;
        }
        String normalizedName = ProfileName.normalize(name.getText().toString());
        if (!ProfileName.valid(normalizedName)) {
            name.setError(
                    tr("Имя: от 1 до 45 букв. Между буквами допустимы пробел, дефис и апостроф."));
            name.requestFocus();
            return;
        }
        ((FavoritesFragment) requireParentFragment())
                .saveProfile(
                        normalizedName,
                        surname.getText().toString(),
                        selection == NONE ? null : selection);
        dismiss();
    }

    private String tr(String text) {
        return UiText.t(requireContext(), text);
    }

    private void showError(String text) {
        CustomToast.showError(requireContext(), tr(text));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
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
            positive.setPadding(dp(16), dp(8), dp(16), dp(8));
        }
        if (dialog.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(brown);
        }
    }
}
