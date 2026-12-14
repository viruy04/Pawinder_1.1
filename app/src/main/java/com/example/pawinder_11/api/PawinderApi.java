package com.example.pawinder_11.api;

import com.example.pawinder_11.model.Avatar;
import com.example.pawinder_11.model.AvatarUpdateRequest;
import com.example.pawinder_11.model.City;
import com.example.pawinder_11.model.Country;
import com.example.pawinder_11.model.LoginRequest;
import com.example.pawinder_11.model.Pet;
import com.example.pawinder_11.model.Profile;
import com.example.pawinder_11.model.ProfileUpdateRequest;
import com.example.pawinder_11.model.RegisterRequest;
import com.example.pawinder_11.model.User;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface PawinderApi {

    @GET("api/pets")
    Call<List<Pet>> getAllPets();

    // Подробная карточка одного питомца
    @GET("api/pets/{petId}")
    Call<Pet> getPetById(@Path("petId") int petId);

    @GET("api/pets")
    Call<List<Pet>> getPets(@Query("page") int page, @Query("size") int size);

    @GET("api/pets/type/{typeId}")
    Call<List<Pet>> getPetsByType(@Path("typeId") int typeId);

    @POST("api/auth/login")
    Call<User> login(@Body LoginRequest body);

    @POST("api/auth/register")
    Call<User> register(@Body RegisterRequest body);

    @GET("api/users/{id}")
    Call<Profile> getProfile(@Path("id") int userId);

    @PUT("api/users/{id}/profile")
    Call<Profile> updateProfile(@Path("id") int userId, @Body ProfileUpdateRequest body);

    @GET("api/avatars")
    Call<List<Avatar>> getAvatars();

    @PUT("api/users/{id}/avatar")
    Call<Profile> updateAvatar(@Path("id") int userId, @Body AvatarUpdateRequest body);

    @GET("api/countries")
    Call<List<Country>> getCountries();

    @GET("api/countries/{id}/cities")
    Call<List<City>> getCities(@Path("id") int countryId);

    // ---------- избранное ----------

    @GET("api/users/{id}/favorites")
    Call<List<Pet>> getFavorites(@Path("id") int userId);

    // 201 — добавлено, 200 — уже было в избранном (дубликат не создаётся)
    @POST("api/users/{id}/favorites/{petId}")
    Call<Pet> addFavorite(@Path("id") int userId, @Path("petId") int petId);

    @DELETE("api/users/{id}/favorites/{petId}")
    Call<Void> removeFavorite(@Path("id") int userId, @Path("petId") int petId);
}
