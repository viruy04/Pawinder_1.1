package com.example.pawinder_11.api;

import com.example.pawinder_11.BuildConfig;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    // мой домашний
    // private static final String BASE_URL = "http://192.168.99.108:8080/";
    // у кафтана 172
    // private static final String BASE_URL = "http://172.25.25.137:8080/";
    private static final String BASE_URL = BuildConfig.SERVER_BASE_URL;
    private static Retrofit retrofit;

    public static PawinderApi getApi() {
        if (retrofit == null) {
            OkHttpClient client =
                    new OkHttpClient.Builder()
                            .connectTimeout(90, TimeUnit.SECONDS)
                            .readTimeout(90, TimeUnit.SECONDS)
                            .writeTimeout(90, TimeUnit.SECONDS)
                            .build();

            retrofit =
                    new Retrofit.Builder()
                            .baseUrl(BASE_URL)
                            .client(client)
                            .addConverterFactory(GsonConverterFactory.create())
                            .build();
        }
        return retrofit.create(PawinderApi.class);
    }
}
