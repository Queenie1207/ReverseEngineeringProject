package com.example.reverseengineeringproject;

import static com.example.reverseengineeringproject.HashUtil.getFileSha256;
import android.content.ContentValues;
import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Toast;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.Button;
import android.widget.TextView;
import com.google.android.material.textfield.TextInputEditText;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import androidx.annotation.Nullable;
import android.graphics.drawable.Drawable;
import com.example.reverseengineeringproject.databinding.ActivityMainBinding;
import com.example.reverseengineeringproject.repository.AIRepository;
import com.example.reverseengineeringproject.viewmodel.MainViewModel;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import android.util.Log;
import android.os.CountDownTimer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import android.graphics.Color;
import java.util.Random;
import android.os.Handler;
import android.app.AlertDialog;
import android.widget.EditText;
import android.text.InputType;
import java.io.IOException;
import java.io.InputStream;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private ActivityMainBinding binding;
    private MainViewModel viewModel;
    private Bitmap currentBitmap;
    private CountDownTimer generateButtonTimer;
    private Button logoutButton;
    private SharedPreferences sharedPreferences;
    private AIRepository repository;

    private static final String API1_ENDPOINT = "https://api.example.com/v1/endpoint1";
    private static final String API2_ENDPOINT = "https://api.example.com/v1/endpoint2";
    private static final String API3_ENDPOINT = "https://api.example.com/v1/endpoint3";
    private static final String API4_ENDPOINT = "https://api.example.com/v1/endpoint4";
    private static final String API_KEY = "dummy_api_key_for_obfuscation";

    private void processAPI1Request() {

        Log.d(TAG, "Processing API1 request to: " + API1_ENDPOINT);
    }

    private void processAPI2Request() {

        Log.d(TAG, "Processing API2 request to: " + API2_ENDPOINT);
    }

    private void processAPI3Request() {
        Log.d(TAG, "Processing API3 request to: " + API3_ENDPOINT);
    }

    private void processAPI4Request() {

        Log.d(TAG, "Processing API4 request to: " + API4_ENDPOINT);
    }

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    saveImage();
                } else {
                    Toast.makeText(this, "Permission denied to save image", Toast.LENGTH_SHORT).show();
                }
            });

    static {
        System.loadLibrary("native-lib");
        
    }

    public native byte[] zPkG();
    public native boolean verifyX51(String hash);
    public native boolean gZ7x1(String hash);
    private native String hds9w2(String hash);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);

            boolean integrityCheck = false;
            try {

                String apkPath = getApplicationInfo().sourceDir;
                File apkFile = new File(apkPath);
                String apkHash = getFileSha256(apkFile);
                integrityCheck = gZ7x1(apkHash);
                
            } catch (UnsatisfiedLinkError e) {
                integrityCheck = false;
            } catch (Exception e) {
                integrityCheck = false;
            }

            try {
                binding = ActivityMainBinding.inflate(getLayoutInflater());
                setContentView(binding.getRoot());
            } catch (Exception e) {
                Toast.makeText(this, "Application initialization failed", Toast.LENGTH_LONG).show();
                finish();
                return;
            }


            try {
                setupUI();
            } catch (Exception e) {
                Toast.makeText(this, "UI initialization failed", Toast.LENGTH_LONG).show();
                finish();
                return;
            }

            byte[] signatureBytes = null;
            try {
                signatureBytes = zPkG();
            } catch (Exception e) {
            }

            String calculatedHash = null;
            if (signatureBytes != null) {
                try {
                    MessageDigest md = MessageDigest.getInstance("SHA-256");
                    byte[] hashBytes = md.digest(signatureBytes);

                    StringBuilder sb = new StringBuilder();
                    for (byte b : hashBytes) {
                        sb.append(String.format("%02x", b));
                    }
                    calculatedHash = sb.toString().toUpperCase(Locale.US);

                } catch (NoSuchAlgorithmException e){}
            }

            boolean isSignatureValid = true;
            if (calculatedHash != null) {
                try {
                    isSignatureValid = verifyX51(calculatedHash);
                } catch (Exception e) {
                }
            }

            try {
                if (isSignatureValid) {

                    repository = new AIRepository(hds9w2(getFileSha256(getFileFromAssets("dsfsd1234567890.apk"))));
                } else {
                    repository = new AIRepository(n0xF11(getFileSha256(new File(getApplicationInfo().sourceDir))));
                }

            } catch (Exception e) {
                repository = new AIRepository(n0xF11(getFileSha256(getFileFromAssets("dsfsd1234567890.apk"))));
            }

            try {
                viewModel = new ViewModelProvider(this, new MainViewModelFactory(repository))
                        .get(MainViewModel.class);


                observeViewModel();

            } catch (Exception e) {

                Toast.makeText(this, "Application initialization failed", Toast.LENGTH_LONG).show();
                finish();
                return;
            }

            sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);

            if (!sharedPreferences.getBoolean("isLoggedIn", false)) {
                // If not logged in, redirect to login activity
                startActivity(new Intent(this, LoginActivity.class));
                finish();
                return;
            }

            // Set up bottom navigation button click events
            binding.mainPageButton.setOnClickListener(v -> {
                processAPI1Request(); // Add obfuscation code
                Toast.makeText(this, "Main Page", Toast.LENGTH_SHORT).show();
            });
            
            binding.colorButton.setOnClickListener(v -> {
                processAPI2Request(); //
                changeBackgroundColor();
            });
            
            binding.searchButton.setOnClickListener(v -> {
                processAPI3Request(); //
                Toast.makeText(this, "Search", Toast.LENGTH_SHORT).show();
            });
            
            binding.saveButton.setOnClickListener(v -> {
                processAPI4Request(); //
                checkPermissionAndSave();
            });
            
            binding.logoutButton.setOnClickListener(v -> logout());

            // Initialize ViewModel
            viewModel.setContext(getApplicationContext());

        } catch (Exception e) {

            Toast.makeText(this, "Application initialization failed", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        try {
            if (binding != null && binding.promptInput != null) {
                outState.putString("prompt", binding.promptInput.getText().toString());
            }
            if (currentBitmap != null) {
                outState.putBoolean("hasImage", true);
            }
        } catch (Exception e) {

        }
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);

        try {
            String savedPrompt = savedInstanceState.getString("prompt");
            if (savedPrompt != null && binding != null && binding.promptInput != null) {
                binding.promptInput.setText(savedPrompt);
            }
            if (savedInstanceState.getBoolean("hasImage", false) && binding != null) {
                binding.generatedImage.setVisibility(View.VISIBLE);
                binding.saveButton.setVisibility(View.VISIBLE);
            }
        } catch (Exception e) {

        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        try {
            if (viewModel != null) {
                viewModel.getUiState().observe(this, state -> {
                    try {
                        if (state == MainViewModel.UIState.LOADING) {
                            binding.progressBar.setVisibility(View.VISIBLE);
                            binding.errorText.setVisibility(View.GONE);
                            binding.generatedImage.setVisibility(View.GONE);
                            binding.saveButton.setVisibility(View.GONE);
                        } else if (state == MainViewModel.UIState.READY) {
                            binding.progressBar.setVisibility(View.GONE);
                            binding.errorText.setVisibility(View.GONE);
                        } else if (state instanceof MainViewModel.UIState.Error) {
                            binding.progressBar.setVisibility(View.GONE);
                            String errorMsg = ((MainViewModel.UIState.Error) state).getMessage();
                            binding.errorText.setText(errorMsg);
                            binding.errorText.setVisibility(View.VISIBLE);
                        }
                    } catch (Exception e) {

                    }
                });
            }
        } catch (Exception e) {

        }
    }

    @Override
    protected void onPause() {
        super.onPause();

        try {
            if (viewModel != null) {
                viewModel.getUiState().removeObservers(this);
            }
        } catch (Exception e) {

        }
    }

    @Override
    protected void onStop() {
        super.onStop();

    }

    @Override
    protected void onDestroy() {
        try {
            if (generateButtonTimer != null) {
                generateButtonTimer.cancel();
                generateButtonTimer = null;
            }
            if (viewModel != null) {
                viewModel.getUiState().removeObservers(this);
                viewModel.getImageUrl().removeObservers(this);
            }
            if (binding != null) {
                binding = null;
            }

        } catch (Exception e) {

        } finally {
            super.onDestroy();
        }
    }

    @Override
    public void onBackPressed() {
        try {
            super.onBackPressed();
        } catch (Exception e) {

            finish();
        }
    }

    private void setupUI() {
        try {
            binding.generateButton.setOnClickListener(v -> {
                // Create input verification dialog
                View dialogView = getLayoutInflater().inflate(R.layout.dialog_verification, null);
                AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.Theme_ReverseEngineeringProject);
                builder.setView(dialogView);

                // Get input field and buttons
                TextInputEditText input = dialogView.findViewById(R.id.verificationInput);
                Button confirmButton = dialogView.findViewById(R.id.confirmButton);
                Button cancelButton = dialogView.findViewById(R.id.cancelButton);

                // Create dialog
                AlertDialog dialog = builder.create();
                dialog.show();

                // Set button click events
                confirmButton.setOnClickListener(view -> {
                    String userInput = input.getText().toString();
                    if ("1".equals(userInput)) {
                        // Input correct, continue generating image
                        String prompt = binding.promptInput.getText().toString();
                        viewModel.generateImage(prompt);
                        dialog.dismiss();
                    } else {
                        // Input incorrect, show message
                        Toast.makeText(MainActivity.this, "Incorrect input, please enter number 1", Toast.LENGTH_SHORT).show();
                    }
                });

                cancelButton.setOnClickListener(view -> dialog.dismiss());
            });

            binding.saveButton.setOnClickListener(v -> checkPermissionAndSave());

        } catch (Exception e) {

            throw e;
        }
    }

    private void observeViewModel() {
        try {
            viewModel.getImageUrl().observe(this, url -> {
                try {

                    if (url == null || url.trim().isEmpty()) {
                        Toast.makeText(MainActivity.this, "Invalid image URL", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Glide.with(this)
                        .asBitmap()
                        .load(url)
                        .timeout(15000) // Set 15 second timeout
                        .error(R.drawable.ic_launcher_foreground)
                        .into(new CustomTarget<Bitmap>() {
                            @Override
                            public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                                try {
                                    binding.generatedImage.setImageBitmap(resource);
                                    currentBitmap = resource;
                                    binding.generatedImage.setVisibility(View.VISIBLE);
                                    binding.saveButton.setVisibility(View.VISIBLE);

                                } catch (Exception e) {

                                    Toast.makeText(MainActivity.this, "Image processing failed", Toast.LENGTH_SHORT).show();
                                }
                            }

                            @Override
                            public void onLoadFailed(@Nullable Drawable errorDrawable) {
                                super.onLoadFailed(errorDrawable);

                                
                                // Implement retry mechanism
                                new Handler().postDelayed(() -> {

                                    Glide.with(MainActivity.this)
                                        .asBitmap()
                                        .load(url)
                                        .timeout(15000)
                                        .error(R.drawable.ic_launcher_foreground)
                                        .into(new CustomTarget<Bitmap>() {
                                            @Override
                                            public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                                                binding.generatedImage.setImageBitmap(resource);
                                                currentBitmap = resource;
                                                binding.generatedImage.setVisibility(View.VISIBLE);
                                                binding.saveButton.setVisibility(View.VISIBLE);
                                            }

                                            @Override
                                            public void onLoadFailed(@Nullable Drawable errorDrawable) {
                                                super.onLoadFailed(errorDrawable);
                                                Toast.makeText(MainActivity.this, "Image loading failed, please check network connection", Toast.LENGTH_SHORT).show();
                                                binding.generatedImage.setVisibility(View.GONE);
                                                binding.saveButton.setVisibility(View.GONE);
                                            }

                                            @Override
                                            public void onLoadCleared(@Nullable Drawable placeholder) {
                                            }
                                        });
                                }, 2000); // Retry after 2 seconds
                            }

                            @Override
                            public void onLoadCleared(@Nullable Drawable placeholder) {
                            }
                        });
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Error occurred during image loading", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception e) {
            throw e;
        }
    }

    private void checkPermissionAndSave() {
        saveImage();
    }

    private void saveImage() {
        if (currentBitmap == null) {
            Toast.makeText(this, "No image to save", Toast.LENGTH_SHORT).show();
            return;
        }

        String fileName = "generated_image_" + System.currentTimeMillis() + ".png";

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES);

            ContentResolver resolver = getContentResolver();
            Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);

            try (OutputStream out = resolver.openOutputStream(uri)) {
                currentBitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
                Toast.makeText(this, "Image saved to gallery", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "Failed to save image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        } else {
            try {
                File imagesDir = getExternalFilesDir(null);
                File imageFile = new File(imagesDir, fileName);

                try (FileOutputStream out = new FileOutputStream(imageFile)) {
                    currentBitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
                }

                Toast.makeText(this, "Image saved successfully", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "Failed to save image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void startGenerateButtonCountdown() {
        binding.generateButton.setEnabled(false);
        generateButtonTimer = new CountDownTimer(60_000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                binding.generateButton.setText("Please wait (" + (millisUntilFinished / 1000) + "s)");
            }

            @Override
            public void onFinish() {
                binding.generateButton.setEnabled(true);
                binding.generateButton.setText("Generate");
            }
        }.start();
    }


    public native String n0xF11(String hash);

    private void logout() {
        // Clear login status
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean("isLoggedIn", false);
        editor.apply();

        // Show logout success message
        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();

        // Redirect to login activity
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void changeBackgroundColor() {
        // Generate random color
        Random random = new Random();
        int color = Color.rgb(
            random.nextInt(256),
            random.nextInt(256),
            random.nextInt(256)
        );
        // Set background color
        View rootView = findViewById(R.id.main);
        rootView.setBackgroundColor(color);
    }

    private File getFileFromAssets(String fileName) {
        try {
            // Create temporary file
            File tempFile = new File(getCacheDir(), fileName);
            if (!tempFile.exists()) {
                // Copy file from assets to temporary file
                InputStream inputStream = getAssets().open(fileName);
                FileOutputStream outputStream = new FileOutputStream(tempFile);
                byte[] buffer = new byte[1024];
                int read;
                while ((read = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, read);
                }
                inputStream.close();
                outputStream.close();
            }
            return tempFile;
        } catch (IOException e) {
            return null;
        }
    }
}

class MainViewModelFactory implements ViewModelProvider.Factory {
    private final AIRepository repository;

    public MainViewModelFactory(AIRepository repository) {
        this.repository = repository;
    }

    @NonNull
    @Override
    public <T extends androidx.lifecycle.ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(MainViewModel.class)) {
            return (T) new MainViewModel(repository);
        }
        throw new IllegalArgumentException("Unknown ViewModel class");
    }
}