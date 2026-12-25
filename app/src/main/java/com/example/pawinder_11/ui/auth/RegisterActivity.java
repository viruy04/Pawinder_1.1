package com.example.pawinder_11.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.example.pawinder_11.R;
import com.example.pawinder_11.model.RegisterRequest;
import com.example.pawinder_11.ui.main.MainActivity;
import com.example.pawinder_11.utils.CustomToast;
import com.example.pawinder_11.utils.PasswordValidator;
import com.example.pawinder_11.utils.SessionManager;
import com.example.pawinder_11.utils.UiText;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;

public class RegisterActivity extends AppCompatActivity {

    private static final int MAX_FIELD_LENGTH = 45;
    private static final int HTTP_BAD_REQUEST = 400;
    private static final int HTTP_CONFLICT = 409;

    private static final int COLOR_CRITERION_VALID = 0xFF2E7D32;
    private static final int COLOR_CRITERION_ERROR = 0xFFC62828;
    private static final int COLOR_CRITERION_NORMAL = 0xFF6B5B3E;

    private EditText etLogin;
    private EditText etEmail;
    private EditText etPassword;
    private EditText etPasswordRepeat;
    private MaterialButton btnRegister;
    private TextInputLayout passwordInput;
    private TextInputLayout passwordRepeatInput;

    private View loadingOverlay;
    private RegistrationViewModel registration;
    private TextView tvPasswordError;
    private TextView tvCriterionLength;
    private TextView tvCriterionUppercase;
    private TextView tvCriterionDigit;
    private TextView tvCriterionSymbol;
    private TextView tvCriterionNoSpaces;
    private TextView tvCriterionFirstChar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.register);
        UiText.apply(this, findViewById(android.R.id.content));

        etLogin = findViewById(R.id.etLogin);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etPasswordRepeat = findViewById(R.id.etPasswordRepeat);
        passwordInput = findViewById(R.id.passwordInput);
        passwordRepeatInput = findViewById(R.id.passwordRepeatInput);
        passwordInput.setEndIconContentDescription(UiText.t(this, "Показать или скрыть пароль"));
        passwordRepeatInput.setEndIconContentDescription(
                UiText.t(this, "Показать или скрыть повтор пароля"));
        btnRegister = findViewById(R.id.btnRegister);
        loadingOverlay = findViewById(R.id.loadingOverlay);
        MaterialButton btnBack = findViewById(R.id.btnBack);

        tvPasswordError = findViewById(R.id.tvPasswordError);
        tvCriterionLength = findViewById(R.id.tvCriterionLength);
        tvCriterionUppercase = findViewById(R.id.tvCriterionUppercase);
        tvCriterionDigit = findViewById(R.id.tvCriterionDigit);
        tvCriterionSymbol = findViewById(R.id.tvCriterionSymbol);
        tvCriterionNoSpaces = findViewById(R.id.tvCriterionNoSpaces);
        tvCriterionFirstChar = findViewById(R.id.tvCriterionFirstChar);

        etPassword.addTextChangedListener(
                new TextWatcher() {
                    @Override
                    public void beforeTextChanged(
                            CharSequence s, int start, int count, int after) {}

                    @Override
                    public void onTextChanged(CharSequence s, int start, int before, int count) {
                        tvPasswordError.setVisibility(View.GONE);
                        updatePasswordCriteria(s.toString(), false);
                    }

                    @Override
                    public void afterTextChanged(Editable s) {}
                });

        updatePasswordCriteria("", false);

        btnBack.setOnClickListener(v -> finish());
        btnRegister.setOnClickListener(v -> attemptRegister());
        registration = new ViewModelProvider(this).get(RegistrationViewModel.class);
        setLoading(registration.isLoading());
        registration.getState().observe(this, this::renderRegistration);
    }

    private void attemptRegister() {
        if (registration.isLoading()) return;
        String nickname = etLogin.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String repeat = etPasswordRepeat.getText().toString();

        if (nickname.isEmpty()) {
            etLogin.setError(UiText.t(this, "Введите логин"));
            return;
        }
        if (nickname.length() > MAX_FIELD_LENGTH) {
            etLogin.setError(UiText.t(this, "Не больше " + MAX_FIELD_LENGTH + " символов"));
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches() || email.length() > MAX_FIELD_LENGTH) {
            etEmail.setError(UiText.t(this, "Введите корректную почту"));
            return;
        }
        if (!PasswordValidator.isValid(password)) {
            updatePasswordCriteria(password, true);
            tvPasswordError.setText(UiText.t(this, "Пароль не соответствует всем требованиям"));
            tvPasswordError.setVisibility(View.VISIBLE);
            etPassword.requestFocus();
            return;
        }
        if (!password.equals(repeat)) {
            etPasswordRepeat.setError(UiText.t(this, "Пароли не совпадают"));
            return;
        }

        registration.register(new RegisterRequest(nickname, email, password));
    }

    private void setLoading(boolean loading) {
        btnRegister.setEnabled(!loading);
        etLogin.setEnabled(!loading);
        etEmail.setEnabled(!loading);
        passwordInput.setEnabled(!loading);
        passwordRepeatInput.setEnabled(!loading);
        loadingOverlay.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (loading) {
            View focused = getCurrentFocus();
            InputMethodManager keyboard = getSystemService(InputMethodManager.class);
            if (focused != null && keyboard != null)
                keyboard.hideSoftInputFromWindow(focused.getWindowToken(), 0);
        }
    }

    private void renderRegistration(RegistrationViewModel.State state) {
        setLoading(state.phase == RegistrationViewModel.Phase.LOADING);
        if (state.phase == RegistrationViewModel.Phase.IDLE
                || state.phase == RegistrationViewModel.Phase.LOADING
                || isFinishing()
                || isDestroyed()) return;
        registration.consumeResult();
        if (state.phase == RegistrationViewModel.Phase.SUCCESS) {
            SessionManager.save(this, state.user);
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        } else if (state.errorCode == HTTP_CONFLICT) {
            toast("Логин или почта уже заняты");
        } else if (state.errorCode == HTTP_BAD_REQUEST) {
            toast("Проверьте введённые данные");
        } else if (state.errorCode == RegistrationViewModel.NETWORK_ERROR) {
            toast("Нет связи с сервером");
        } else {
            toast("Ошибка сервера: " + state.errorCode);
        }
    }

    private void updatePasswordCriteria(String password, boolean showErrorHighlights) {
        boolean okLength = PasswordValidator.hasMinLength(password);
        boolean okUpper = PasswordValidator.hasUppercase(password);
        boolean okDigit = PasswordValidator.hasDigit(password);
        boolean okSymbol = PasswordValidator.hasSymbol(password);
        boolean okNoSpaces = PasswordValidator.hasNoSpaces(password);
        boolean okFirstChar = PasswordValidator.startsWithLetterOrDigit(password);

        setCriterionState(tvCriterionLength, okLength, "От 8 до 45 символов", showErrorHighlights);
        setCriterionState(tvCriterionUppercase, okUpper, "Заглавная буква", showErrorHighlights);
        setCriterionState(tvCriterionDigit, okDigit, "Цифра", showErrorHighlights);
        setCriterionState(tvCriterionSymbol, okSymbol, "Спецсимвол (!@#...)", showErrorHighlights);
        setCriterionState(tvCriterionNoSpaces, okNoSpaces, "Без пробелов", showErrorHighlights);
        setCriterionState(
                tvCriterionFirstChar,
                okFirstChar,
                "Начинается с буквы или цифры",
                showErrorHighlights);
    }

    private void setCriterionState(
            TextView tv, boolean isSatisfied, String labelText, boolean showError) {
        if (tv == null) return;
        String translatedLabel = UiText.t(this, labelText);
        if (isSatisfied) {
            tv.setText("✓ " + translatedLabel);
            tv.setTextColor(COLOR_CRITERION_VALID);
        } else if (showError) {
            tv.setText("✕ " + translatedLabel);
            tv.setTextColor(COLOR_CRITERION_ERROR);
        } else {
            tv.setText("• " + translatedLabel);
            tv.setTextColor(COLOR_CRITERION_NORMAL);
        }
    }

    private void toast(String text) {
        CustomToast.showError(this, text);
    }
}
