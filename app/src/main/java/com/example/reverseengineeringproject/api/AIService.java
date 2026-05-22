package com.example.reverseengineeringproject.api;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;
import okhttp3.ResponseBody;

public interface AIService {
    @POST("/auth")
    Call<AuthResponse> authenticate(@Header("Authorization") String authHeader);

    @POST("/generate_image")
    Call<ResponseBody> generateImage(
        @Header("Authorization") String authHeader,
        @Body ImageGenerationRequest request
    );
} 