package com.example.pawinder_11.model;

import com.google.gson.annotations.SerializedName;

public class City {
    private int id_city;

    @SerializedName("city")
    private String cityName;

    private int id_country;

    public int getId() {
        return id_city;
    }

    public String getCity() {
        return cityName;
    }

    public int getIdCountry() {
        return id_country;
    }
}
