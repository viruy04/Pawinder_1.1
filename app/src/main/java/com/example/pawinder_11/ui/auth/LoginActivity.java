package com.example.pawinder_11.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatActivity;
import com.example.pawinder_11.R;
import com.example.pawinder_11.api.ApiClient;
import com.example.pawinder_11.model.LoginRequest;
import com.example.pawinder_11.model.User;
import com.example.pawinder_11.ui.main.MainActivity;
import com.example.pawinder_11.utils.CustomToast;
import com.example.pawinder_11.utils.SessionManager;
import com.example.pawinder_11.utils.UiText;
import com.google.android.material.button.MaterialButton;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private static final int HTTP_UNAUTHORIZED = 401;

    private EditText etLogin;
    private EditText etPassword;
    private MaterialButton btnLogin;
    private View loadingOverlay;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.login);
        UiText.apply(this, findViewById(android.R.id.content));

        etLogin = findViewById(R.id.etLogin);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        loadingOverlay = findViewById(R.id.loadingOverlay);
        MaterialButton btnGoToRegister = findViewById(R.id.btnGoToRegister);

        btnLogin.setOnClickListener(v -> attemptLogin());
        btnGoToRegister.setOnClickListener(
                v -> startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void attemptLogin() {
        String nickname = etLogin.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (nickname.isEmpty()) {
            etLogin.setError(UiText.t(this, "Введите логин"));
            return;
        }
        if (password.isEmpty()) {
            etPassword.setError(UiText.t(this, "Введите пароль"));
            return;
        }

        // сервер на Render может "просыпаться" — показываем лапки и блокируем повторные нажатия
        setLoading(true);

        ApiClient.getApi()
                .login(new LoginRequest(nickname, password))
                .enqueue(
                        new Callback<User>() {
                            @Override
                            public void onResponse(Call<User> call, Response<User> response) {
                                setLoading(false);
                                if (response.isSuccessful() && response.body() != null) {
                                    SessionManager.save(LoginActivity.this, response.body());
                                    Intent intent =
                                            new Intent(LoginActivity.this, MainActivity.class);
                                    intent.addFlags(
                                            Intent.FLAG_ACTIVITY_NEW_TASK
                                                    | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                    finish();
                                } else if (response.code() == HTTP_UNAUTHORIZED) {
                                    toast("Неверный логин или пароль");
                                } else {
                                    toast("Ошибка сервера: " + response.code());
                                }
                            }

                            @Override
                            public void onFailure(Call<User> call, Throwable t) {
                                setLoading(false);
                                toast("Нет связи с сервером");
                            }
                        });
    }

    private void setLoading(boolean loading) {
        loadingOverlay.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
    }

    private void toast(String text) {
        CustomToast.showError(this, text);
    }
}
