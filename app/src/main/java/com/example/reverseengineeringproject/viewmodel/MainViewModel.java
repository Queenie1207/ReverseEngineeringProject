package com.example.reverseengineeringproject.viewmodel;

import android.util.Log;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.example.reverseengineeringproject.repository.AIRepository;

public class MainViewModel extends ViewModel {
    private final MutableLiveData<UIState> uiState = new MutableLiveData<>();
    private final MutableLiveData<String> imageUrl = new MutableLiveData<>();
    private final AIRepository repository;

    public MainViewModel(AIRepository repository) {
        this.repository = repository;
        authenticate();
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
                Log.e("AI_IMAGE1", "產生圖片失敗: " + error);
                uiState.postValue(new UIState.Error("無法在短時間內重複操作，請休息30秒後再嘗試"));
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
                        Log.e("AI_IMAGE2", "產生圖片失敗: " + error);
                        uiState.postValue(new UIState.Error("無法在短時間內重複操作，請休息30秒後再嘗試"));
                    }
                });
            }

            @Override
            public void onError(String error) {
                Log.e("AI_IMAGE3", "產生圖片失敗: " + error);
                uiState.postValue(new UIState.Error("無法在短時間內重複操作，請休息30秒後再嘗試"));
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