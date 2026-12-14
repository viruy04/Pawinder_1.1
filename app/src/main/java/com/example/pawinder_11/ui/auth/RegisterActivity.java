package com.example.pawinder_11.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatActivity;
import com.example.pawinder_11.R;
import com.example.pawinder_11.api.ApiClient;
import com.example.pawinder_11.model.RegisterRequest;
import com.example.pawinder_11.model.User;
import com.example.pawinder_11.ui.main.MainActivity;
import com.example.pawinder_11.utils.CustomToast;
import com.example.pawinder_11.utils.SessionManager;
import com.example.pawinder_11.utils.UiText;
import com.google.android.material.button.MaterialButton;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {

    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int MAX_FIELD_LENGTH = 45;
    private static final int HTTP_BAD_REQUEST = 400;
    private static final int HTTP_CONFLICT = 409;

    private EditText etLogin;
    private EditText etEmail;
    private EditText etPassword;
    private EditText etPasswordRepeat;
    private MaterialButton btnRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.register);
        UiText.apply(this, findViewById(android.R.id.content));

        etLogin = findViewById(R.id.etLogin);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etPasswordRepeat = findViewById(R.id.etPasswordRepeat);
        btnRegister = findViewById(R.id.btnRegister);
        MaterialButton btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> finish());
        btnRegister.setOnClickListener(v -> attemptRegister());
    }

    private void attemptRegister() {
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
        if (password.length() < MIN_PASSWORD_LENGTH) {
            etPassword.setError(UiText.t(this, "Минимум " + MIN_PASSWORD_LENGTH + " символов"));
            return;
        }
        if (!password.equals(repeat)) {
            etPasswordRepeat.setError(UiText.t(this, "Пароли не совпадают"));
            return;
        }

        btnRegister.setEnabled(false);

        ApiClient.getApi()
                .register(new RegisterRequest(nickname, email, password))
                .enqueue(
                        new Callback<User>() {
                            @Override
                            public void onResponse(Call<User> call, Response<User> response) {
                                btnRegister.setEnabled(true);
                                if (response.isSuccessful() && response.body() != null) {
                                    SessionManager.save(RegisterActivity.this, response.body());
                                    Intent intent =
                                            new Intent(RegisterActivity.this, MainActivity.class);
                                    intent.addFlags(
                                            Intent.FLAG_ACTIVITY_NEW_TASK
                                                    | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                    finish();
                                } else if (response.code() == HTTP_CONFLICT) {
                                    toast("Логин или почта уже заняты");
                                } else if (response.code() == HTTP_BAD_REQUEST) {
                                    toast("Проверьте введённые данные");
                                } else {
                                    toast("Ошибка сервера: " + response.code());
                                }
                            }

                            @Override
                            public void onFailure(Call<User> call, Throwable t) {
                                btnRegister.setEnabled(true);
                                toast("Нет связи с сервером");
                            }
                        });
    }

    private void toast(String text) {
        CustomToast.showError(this, text);
    }
}
