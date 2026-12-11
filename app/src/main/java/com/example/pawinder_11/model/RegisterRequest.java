package com.example.pawinder_11.model;

/** Поля читаются Gson через рефлексию при сериализации тела запроса. */
@SuppressWarnings("PMD.UnusedPrivateField")
public class RegisterRequest {
    private String nickname;
    private String email;
    private String password;

    public RegisterRequest(String nickname, String email, String password) {
        this.nickname = nickname;
        this.email = email;
        this.password = password;
    }
}
