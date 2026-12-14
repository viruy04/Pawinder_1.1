package com.example.pawinder_11.model;

import com.google.gson.annotations.SerializedName;

public class Profile {
    @SerializedName(
            value = "id_user",
            alternate = {"id", "userId"})
    private int id_user;

    private String nickname;
    private String email;
    private String name;
    private String surname;

    @SerializedName(
            value = "id_country",
            alternate = {"countryId"})
    private Integer id_country;

    private String country;

    @SerializedName(
            value = "id_city",
            alternate = {"cityId"})
    private Integer id_city;

    private String city;

    @SerializedName(
            value = "id_avatar",
            alternate = {"idAvatar", "avatarId"})
    private Integer id_avatar;

    @SerializedName(
            value = "avatar",
            alternate = {"image_name", "imageName"})
    private String avatar; // имя файла аватарки из таблицы avatar

    public int getId() {
        return id_user;
    }

    public String getNickname() {
        return nickname;
    }

    public String getEmail() {
        return email;
    }

    public String getName() {
        return name;
    }

    public String getSurname() {
        return surname;
    }

    public Integer getIdCountry() {
        return id_country;
    }

    public String getCountry() {
        return country;
    }

    public Integer getIdCity() {
        return id_city;
    }

    public String getCity() {
        return city;
    }

    public Integer getIdAvatar() {
        return id_avatar;
    }

    public String getAvatar() {
        return avatar;
    }
}
