package com.example.reverseengineeringproject.api;

public class ImageGenerationRequest {
    private String signature;
    private String prompt;

    public ImageGenerationRequest(String signature, String prompt) {
        this.signature = signature;
        this.prompt = prompt;
    }

    public String getSignature() {
        return signature;
    }

    public void setSignature(String signature) {
        this.signature = signature;
    }

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }
} 