package com.example.pawinder_11.api;

import com.example.pawinder_11.BuildConfig;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import okhttp3.Cookie;
import okhttp3.CookieJar;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    private static final String SESSION_COOKIE = "JSESSIONID";
    // мой домашний
    // private static final String BASE_URL = "http://192.168.99.108:8080/";
    // у кафтана 172
    // private static final String BASE_URL = "http://172.25.25.137:8080/";
    private static final String BASE_URL = "https://pawinder-server.onrender.com/";
    private static final HttpUrl ORIGIN = HttpUrl.get(baseUrl());
    private static final SessionCookies COOKIES = new SessionCookies();
    private static Retrofit retrofit;
    private static volatile boolean signInRequired;
    private static volatile Runnable signInListener;

    public static void onSignInRequired(Runnable listener) {
        signInListener = listener;
    }

    public static boolean requiresSignIn() {
        return signInRequired;
    }

    public static void signedIn() {
        signInRequired = false;
    }

    private static void notifyExpired() {
        signInRequired = true;
        Runnable listener = signInListener;
        if (listener != null) listener.run();
    }

    /**
     * Explicit Gradle override for isolated builds; otherwise use the manually selected address.
     */
    public static String baseUrl() {
        return BuildConfig.SERVER_BASE_URL.isEmpty() ? BASE_URL : BuildConfig.SERVER_BASE_URL;
    }

    public static PawinderApi getApi() {
        if (retrofit == null) {
            OkHttpClient client =
                    new OkHttpClient.Builder()
                            .cookieJar(COOKIES)
                            .addNetworkInterceptor(chain -> {
                                Response response = chain.proceed(chain.request());
                                if (response.code() == java.net.HttpURLConnection.HTTP_UNAUTHORIZED)
                                    COOKIES.expireIfSent(chain.request());
                                return response;
                            })
                            .connectTimeout(90, TimeUnit.SECONDS)
                            .readTimeout(90, TimeUnit.SECONDS)
                            .writeTimeout(90, TimeUnit.SECONDS)
                            .build();

            retrofit =
                    new Retrofit.Builder()
                            .baseUrl(baseUrl())
                            .client(client)
                            .addConverterFactory(GsonConverterFactory.create())
                            .build();
        }
        return retrofit.create(PawinderApi.class);
    }

    public static boolean hasSession() {
        return COOKIES.current() != null;
    }

    /** Invalidate this session even if a different account signs in before the response. */
    public static void endSession() {
        Cookie previous = COOKIES.take();
        if (previous == null) return;
        Request request =
                new Request.Builder()
                        .url(ORIGIN.resolve("api/auth/logout"))
                        .header("Cookie", previous.name() + "=" + previous.value())
                        .post(RequestBody.create(null, new byte[0]))
                        .build();
        new OkHttpClient.Builder()
                .followRedirects(false)
                .build()
                .newCall(request)
                .enqueue(
                        new okhttp3.Callback() {
                            @Override
                            public void onFailure(okhttp3.Call call, IOException exception) {
                                // The local session is gone; an unreachable server expires its
                                // copy.
                            }

                            @Override
                            public void onResponse(okhttp3.Call call, Response response) {
                                response.close();
                            }
                        });
    }

    private static final class SessionCookies implements CookieJar {
        private Cookie session;

        private static boolean sameOrigin(HttpUrl url) {
            return ORIGIN.scheme().equals(url.scheme())
                    && ORIGIN.host().equals(url.host())
                    && ORIGIN.port() == url.port();
        }

        @Override
        public synchronized void saveFromResponse(HttpUrl url, List<Cookie> cookies) {
            if (!sameOrigin(url)) return;
            for (Cookie cookie : cookies) {
                if (SESSION_COOKIE.equals(cookie.name())) session = cookie;
            }
        }

        @Override
        public synchronized List<Cookie> loadForRequest(HttpUrl url) {
            Cookie existing = current();
            return existing != null && sameOrigin(url) && existing.matches(url)
                    ? Collections.singletonList(existing)
                    : Collections.emptyList();
        }

        synchronized Cookie current() {
            return session == null || session.expiresAt() <= System.currentTimeMillis()
                    ? null
                    : session;
        }

        synchronized Cookie take() {
            Cookie previous = session;
            clear();
            return previous;
        }

        @SuppressWarnings("PMD.NullAssignment")
        private void clear() {
            session = null;
        }

        synchronized void expireIfSent(Request request) {
            if (!sameOrigin(request.url())
                    || !request.url().encodedPath().startsWith("/api/users/")) return;
            String sent = request.header("Cookie");
            if (session == null
                    ? sent != null
                    : !(session.name() + "=" + session.value()).equals(sent)) return;
            clear();
            notifyExpired();
        }
    }
}
