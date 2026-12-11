package com.example.pawinder_11.model;

/** Поля читаются Gson через рефлексию при сериализации тела запроса. */
@SuppressWarnings("PMD.UnusedPrivateField")
public class LoginRequest {
    private String nickname;
    private String password;

    public LoginRequest(String nickname, String password) {
        this.nickname = nickname;
        this.password = password;
    }
}
