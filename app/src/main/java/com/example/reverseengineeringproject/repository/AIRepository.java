package com.example.reverseengineeringproject.repository;

import com.example.reverseengineeringproject.api.AIService;
import com.example.reverseengineeringproject.api.AuthResponse;
import com.example.reverseengineeringproject.api.ImageGenerationRequest;
import com.example.reverseengineeringproject.api.ImageGenerationResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import okhttp3.ResponseBody;

public class AIRepository {
    private final AIService aiService;
    private String currentSignature;
    private final String authHeader;

    public AIRepository(String authHeader) {
        this.authHeader = authHeader;
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://ai.elliottwen.info")
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        aiService = retrofit.create(AIService.class);
    }

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(String error);
    }

    public void authenticate(final Callback<String> callback) {
        aiService.authenticate(authHeader).enqueue(new retrofit2.Callback<AuthResponse>() {
            @Override
            public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    currentSignature = response.body().getSignature();
                    callback.onSuccess(currentSignature);
                } else {
                    callback.onError("Authentication failed: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<AuthResponse> call, Throwable t) {
                callback.onError(t.getMessage());
            }
        });
    }

    public void generateImage(String prompt, final Callback<String> callback) {
        if (currentSignature == null) {
            callback.onError("Not authenticated");
            return;
        }

        ImageGenerationRequest request = new ImageGenerationRequest(currentSignature, prompt);
        aiService.generateImage(authHeader, request).enqueue(new retrofit2.Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        String imageUrl = response.body().string();
                        imageUrl = imageUrl.trim();

                        if (imageUrl.startsWith("\"") && imageUrl.endsWith("\"")) {
                            imageUrl = imageUrl.substring(1, imageUrl.length() - 1);
                        }

                        if (!imageUrl.startsWith("http")) {
                            imageUrl = "https://ai.elliottwen.info/" + imageUrl;
                        }
                        callback.onSuccess(imageUrl);
                    } catch (Exception e) {
                        callback.onError("Failed to parse image URL");
                    }
                } else {
                    callback.onError("Image generation failed: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                callback.onError(t.getMessage());
            }
        });
    }
} 