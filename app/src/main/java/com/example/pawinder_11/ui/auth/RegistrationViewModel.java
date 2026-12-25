package com.example.pawinder_11.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.example.pawinder_11.api.ApiClient;
import com.example.pawinder_11.model.RegisterRequest;
import com.example.pawinder_11.model.User;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Keeps one registration request across Activity recreation, never across explicit exit. */
public class RegistrationViewModel extends ViewModel {
    static final int NETWORK_ERROR = -1;

    enum Phase {
        IDLE,
        LOADING,
        SUCCESS,
        ERROR
    }

    static final class State {
        final Phase phase;
        final User user;
        final int errorCode;

        State(Phase phase, User user, int errorCode) {
            this.phase = phase;
            this.user = user;
            this.errorCode = errorCode;
        }
    }

    private final MutableLiveData<State> state =
            new MutableLiveData<>(new State(Phase.IDLE, null, 0));
    private Call<User> pending;

    LiveData<State> getState() {
        return state;
    }

    boolean isLoading() {
        return pending != null;
    }

    void register(RegisterRequest input) {
        if (isLoading()) return;
        Call<User> call = ApiClient.getApi().register(input);
        pending = call;
        state.setValue(new State(Phase.LOADING, null, 0));
        call.enqueue(
                new Callback<User>() {
                    @Override
                    public void onResponse(Call<User> completed, Response<User> response) {
                        if (completed != pending || completed.isCanceled()) return;
                        clearPending();
                        if (response.isSuccessful() && response.body() != null) {
                            state.setValue(new State(Phase.SUCCESS, response.body(), 0));
                        } else {
                            state.setValue(new State(Phase.ERROR, null, response.code()));
                        }
                    }

                    @Override
                    public void onFailure(Call<User> completed, Throwable error) {
                        if (completed != pending || completed.isCanceled()) return;
                        clearPending();
                        state.setValue(new State(Phase.ERROR, null, NETWORK_ERROR));
                    }
                });
    }

    void consumeResult() {
        state.setValue(new State(Phase.IDLE, null, 0));
    }

    @SuppressWarnings("PMD.NullAssignment") // No request is pending after it completes.
    private void clearPending() {
        pending = null;
    }

    @Override
    protected void onCleared() {
        Call<User> request = pending;
        clearPending();
        if (request != null) request.cancel();
        super.onCleared();
    }
}
