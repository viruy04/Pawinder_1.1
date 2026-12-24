package com.example.pawinder_11.model;

import com.google.gson.annotations.SerializedName;

public class Pet {
    @SerializedName(
            value = "id",
            alternate = {"id_pet"})
    private int id;

    @SerializedName(
            value = "apiPetId",
            alternate = {"api_pet_id"})
    private String apiPetId;

    @SerializedName("name")
    private String name;

    @SerializedName("breed")
    private String breed;

    // LocalDate с backend приходит строкой вида yyyy-MM-dd.
    @SerializedName("birthday")
    private String birthday;

    @SerializedName("description")
    private String description;

    @SerializedName("habits")
    private String habits;

    @SerializedName("temperament")
    private String temperament;

    @SerializedName(
            value = "activityLevel",
            alternate = {"activity_level"})
    private String activityLevel;

    @SerializedName(
            value = "photoUrl",
            alternate = {"photo_url"})
    private String photoUrl;

    @SerializedName("sex")
    private Sex sex;

    @SerializedName("shelter")
    private Shelter shelter;

    @SerializedName("type")
    private PetType type;

    public int getId() {
        return id;
    }

    public String getApiPetId() {
        return apiPetId;
    }

    public String getName() {
        return name;
    }

    public String getBreed() {
        return breed;
    }

    public String getBirthday() {
        return birthday;
    }

    public String getDescription() {
        return description;
    }

    public String getHabits() {
        return habits;
    }

    public String getTemperament() {
        return temperament;
    }

    public String getActivityLevel() {
        return activityLevel;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public Sex getSex() {
        return sex;
    }

    public Shelter getShelter() {
        return shelter;
    }

    public PetType getType() {
        return type;
    }

    public static class Shelter {
        @SerializedName("phone")
        private String phone;

        public String getPhone() {
            return phone;
        }

        @SerializedName("name")
        private String name;

        @SerializedName("address")
        private String address;

        @SerializedName("city")
        private City city;

        public String getName() {
            return name;
        }

        public String getAddress() {
            return address;
        }

        public City getCity() {
            return city;
        }
    }

    public static class City {
        @SerializedName("name")
        private String name;

        public String getName() {
            return name;
        }
    }

    public static class Sex {
        @SerializedName(
                value = "id",
                alternate = {"id_sex"})
        private int id;

        @SerializedName("sexName")
        private String sexName;

        public int getId() {
            return id;
        }

        public String getSexName() {
            return sexName;
        }
    }

    public static class PetType {
        @SerializedName(
                value = "id",
                alternate = {"id_type"})
        private int id;

        @SerializedName("typeName")
        private String typeName;

        public int getId() {
            return id;
        }

        public String getTypeName() {
            return typeName;
        }
    }
}
