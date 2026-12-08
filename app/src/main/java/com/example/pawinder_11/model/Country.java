package com.example.pawinder_11.model;

import com.google.gson.annotations.SerializedName;

public class Country {
    private int id_country;

    @SerializedName("country")
    private String countryName;

    public int getId() {
        return id_country;
    }

    public String getCountry() {
        return countryName;
    }
}
