package com.example.pawinder_11.model;

import com.google.gson.annotations.SerializedName;

public class Avatar {
    @SerializedName(
            value = "id_avatar",
            alternate = {"id", "idAvatar"})
    private int id_avatar;

    @SerializedName(
            value = "image_name",
            alternate = {"imageName", "avatar"})
    private String image_name;

    public Avatar() {}

    public Avatar(int id, String imageName) {
        this.id_avatar = id;
        this.image_name = imageName;
    }

    public int getId() {
        return id_avatar;
    }

    public String getImageName() {
        return image_name;
    }
}
