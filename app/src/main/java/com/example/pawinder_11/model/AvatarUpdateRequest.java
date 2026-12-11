package com.example.pawinder_11.model;

/** Поле читается Gson через рефлексию при сериализации тела запроса. */
@SuppressWarnings("PMD.UnusedPrivateField")
public class AvatarUpdateRequest {
    private final Integer id_avatar;

    public AvatarUpdateRequest(Integer idAvatar) {
        this.id_avatar = idAvatar;
    }
}
