package com.example.pawinder_11.ui.feed;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;
import com.example.pawinder_11.R;
import com.example.pawinder_11.api.ApiClient;
import com.example.pawinder_11.model.Pet;
import com.example.pawinder_11.utils.UiText;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FeedFragment extends Fragment {

    private static final int PAGE_SIZE = 15;
    private static final int PREFETCH_THRESHOLD = 5;

    private ViewPager2 viewPagerFeed;
    private View progressBarFeed;
    private TextView feedLoadMessage;
    private View retryFeed;
    private FeedAdapter feedAdapter;

    private final List<Pet> petList = new ArrayList<>();
    private final Set<Integer> loadedPetIds = new HashSet<>();

    private int currentPage = 0;
    private boolean isLoading = false;
    private boolean hasMore = true;

    public FeedFragment() {
        super(R.layout.fragment_feed);
    }

    // Обновление языка без сброса скролла
    public void refreshLanguage() {
        if (feedAdapter != null) {
            feedAdapter.notifyDataSetChanged();
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        UiText.apply(requireContext(), view);
        viewPagerFeed = view.findViewById(R.id.viewPagerFeed);
        progressBarFeed = view.findViewById(R.id.progressBarFeed);
        feedLoadMessage = view.findViewById(R.id.feedLoadMessage);
        retryFeed = view.findViewById(R.id.btnRetryFeed);
        retryFeed.setOnClickListener(v -> loadNextPage());
        isLoading = false;

        viewPagerFeed.setOrientation(ViewPager2.ORIENTATION_VERTICAL);

        feedAdapter = new FeedAdapter(requireContext(), petList);
        viewPagerFeed.setAdapter(feedAdapter);

        // Следим за приближением к концу ленты
        viewPagerFeed.registerOnPageChangeCallback(
                new ViewPager2.OnPageChangeCallback() {

                    @Override
                    public void onPageSelected(int position) {
                        super.onPageSelected(position);

                        if (retryFeed.getVisibility() != View.VISIBLE
                                && position >= petList.size() - PREFETCH_THRESHOLD) {
                            loadNextPage();
                        }
                    }
                });

        loadNextPage();
    }

    private void loadNextPage() {

        View screen = getView();
        if (isLoading || !hasMore || screen == null) {
            return;
        }

        isLoading = true;
        retryFeed.setVisibility(View.GONE);
        feedLoadMessage.setVisibility(View.GONE);

        // Показываем общий индикатор только при первой загрузке
        if (petList.isEmpty()) {
            progressBarFeed.setVisibility(View.VISIBLE);
        }

        // Fault Injection — только для первой загрузки
        if (currentPage == 0) {

            int faultScenario = FeedFaultInjector.getScenario(requireActivity());

            if (faultScenario == FeedFaultInjector.HTTP_500) {
                isLoading = false;
                handleLoadError("Не удалось загрузить ленту (HTTP 500)");
                return;
            }

            if (faultScenario == FeedFaultInjector.NETWORK_ERROR) {
                isLoading = false;
                handleLoadError("Ошибка сети: тестовый сетевой сбой");
                return;
            }
        }

        ApiClient.getApi()
                .getPets(currentPage, PAGE_SIZE)
                .enqueue(
                        new Callback<List<Pet>>() {

                            @Override
                            public void onResponse(
                                    @NonNull Call<List<Pet>> call,
                                    @NonNull Response<List<Pet>> response) {

                                if (getView() != screen) return;

                                isLoading = false;
                                progressBarFeed.setVisibility(View.GONE);

                                if (response.isSuccessful() && response.body() != null) {

                                    List<Pet> newPets = response.body();

                                    // Пустой ответ означает конец списка
                                    if (newPets.isEmpty()) {
                                        hasMore = false;
                                        if (petList.isEmpty())
                                            showLoadMessage("Список питомцев пуст", false);
                                        return;
                                    }

                                    int startPosition = petList.size();

                                    // Добавляем только ещё не загруженных животных
                                    for (Pet pet : newPets) {
                                        if (loadedPetIds.add(pet.getId())) {
                                            petList.add(pet);
                                        }
                                    }

                                    int addedCount = petList.size() - startPosition;

                                    if (addedCount > 0) {
                                        feedAdapter.notifyItemRangeInserted(
                                                startPosition, addedCount);
                                    }

                                    currentPage++;

                                    // Если животных мало, продолжаем загрузку,
                                    // чтобы пользователь не упёрся в короткий список
                                    if (petList.size() <= PREFETCH_THRESHOLD && hasMore) {
                                        loadNextPage();
                                    }

                                } else {
                                    handleLoadError("Ошибка сервера", response.code());
                                }
                            }

                            @Override
                            public void onFailure(
                                    @NonNull Call<List<Pet>> call, @NonNull Throwable t) {

                                if (getView() != screen) return;

                                isLoading = false;

                                Log.e("FeedFragment", "Network error", t);

                                handleLoadError("Нет связи с сервером");
                            }
                        });
    }

    private void handleLoadError(String message) {
        showLoadMessage(message, true);
    }

    private void handleLoadError(String message, int code) {
        showLoadMessage(message, true);
        feedLoadMessage.append(": " + code);
    }

    private void showLoadMessage(String message, boolean retry) {
        progressBarFeed.setVisibility(View.GONE);
        feedLoadMessage.setText(UiText.t(requireContext(), message));
        feedLoadMessage.setVisibility(View.VISIBLE);
        retryFeed.setVisibility(retry ? View.VISIBLE : View.GONE);
    }
}
