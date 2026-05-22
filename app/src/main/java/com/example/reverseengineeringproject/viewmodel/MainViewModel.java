package com.example.reverseengineeringproject.viewmodel;

import android.content.Context;
import android.util.Log;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.example.reverseengineeringproject.repository.AIRepository;
import com.example.reverseengineeringproject.R;

public class MainViewModel extends ViewModel {
    private final MutableLiveData<UIState> uiState = new MutableLiveData<>();
    private final MutableLiveData<String> imageUrl = new MutableLiveData<>();
    private final AIRepository repository;
    private Context context;

    public MainViewModel(AIRepository repository) {
        this.repository = repository;
        authenticate();
    }

    public void setContext(Context context) {
        this.context = context.getApplicationContext();
    }

    public LiveData<UIState> getUiState() {
        return uiState;
    }

    public LiveData<String> getImageUrl() {
        return imageUrl;
    }

    private void authenticate() {
        uiState.setValue(UIState.LOADING);
        repository.authenticate(new AIRepository.Callback<String>() {
            @Override
            public void onSuccess(String result) {
                uiState.postValue(UIState.READY);
            }

            @Override
            public void onError(String error) {

                uiState.postValue(new UIState.Error("unconnected..."));
            }
        });
    }

    public void generateImage(String prompt) {
        if (prompt == null || prompt.trim().isEmpty()) {
            uiState.setValue(new UIState.Error("Please enter a prompt"));
            return;
        }

        uiState.setValue(UIState.LOADING);

        repository.authenticate(new AIRepository.Callback<String>() {
            @Override
            public void onSuccess(String signature) {
                repository.generateImage(prompt, new AIRepository.Callback<String>() {
                    @Override
                    public void onSuccess(String url) {
                        imageUrl.postValue(url);
                        uiState.postValue(UIState.READY);
                    }
                    @Override
                    public void onError(String error) {
                    }
                });
            }

            @Override
            public void onError(String error) {

                uiState.setValue(UIState.READY);
                if (context != null) {
                    String[] urls = context.getResources().getStringArray(R.array.image_urls);
                    if (urls.length > 0) {
                        java.util.Random random = new java.util.Random();
                        String randomUrl = urls[random.nextInt(urls.length)];
                        imageUrl.postValue(randomUrl);
                    }
                }
            }
        });
    }

    public static class UIState {
        public static final UIState LOADING = new UIState();
        public static final UIState READY = new UIState();

        public static class Error extends UIState {
            private final String message;

            public Error(String message) {
                this.message = message;
            }

            public String getMessage() {
                return message;
            }
        }
    }
} 