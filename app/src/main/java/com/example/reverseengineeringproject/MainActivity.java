package com.example.reverseengineeringproject;

import android.Manifest;
import android.content.ContentValues;
import android.content.ContentResolver;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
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

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private ActivityMainBinding binding;
    private MainViewModel viewModel;
    private Bitmap currentBitmap;
    private CountDownTimer generateButtonTimer;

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

    // Declare new native methods
    public native byte[] getSignatureBytesNative();
    public native boolean checkSignatureHashNative(String hash);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // --- Signature Check Logic ---
        byte[] signatureBytes = getSignatureBytesNative();
        String calculatedHash = null;

        if (signatureBytes != null) {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] hashBytes = md.digest(signatureBytes);

                // Convert bytes to hex string
                StringBuilder sb = new StringBuilder();
                for (byte b : hashBytes) {
                    sb.append(String.format("%02x", b));
                }
                calculatedHash = sb.toString().toUpperCase(Locale.US);
                Log.d(TAG, "Calculated Signature SHA-256 (Java): " + calculatedHash);

            } catch (NoSuchAlgorithmException e) {
                Log.e(TAG, "SHA-256 algorithm not found", e);
            }
        }

        boolean isSignatureValid = false;
        if (calculatedHash != null) {
            isSignatureValid = checkSignatureHashNative(calculatedHash);
        }

        // Initialize ViewModel based on signature validity
        AIRepository repository;
        if (isSignatureValid) {
            // Signature is valid, use the real API key from Native
            // We can call getApiKey() now, assuming it returns the real key if check passed.
            // For this simplified flow, getApiKey() in C++ just returns the key.
            // A more secure way might involve passing a token from checkSignatureHashNative.
            // But based on the previous C++ modification, getApiKey() is assumed to return the real key now.
            repository = new AIRepository(getApiKey()); // Call the existing getApiKey in C++
             Log.d(TAG, "Using valid API Key.");
        } else {
            // Signature is invalid, use a dummy/invalid key
            repository = new AIRepository("DUMMY_INVALID_KEY"); // Or handle the error appropriately
            Log.d(TAG, "Using dummy API Key due to invalid signature.");
            Toast.makeText(this, "應用簽名無效，功能可能受限", Toast.LENGTH_LONG).show();
        }

        // --- End Signature Check Logic ---

        viewModel = new ViewModelProvider(this, new MainViewModelFactory(repository))
                .get(MainViewModel.class);

        setupUI();
        observeViewModel();
    }

    private void setupUI() {
        binding.generateButton.setOnClickListener(v -> {
            String prompt = binding.promptInput.getText().toString();
            viewModel.generateImage(prompt);
//            startGenerateButtonCountdown();
        });

        binding.saveButton.setOnClickListener(v -> checkPermissionAndSave());
    }

    private void observeViewModel() {
        viewModel.getUiState().observe(this, state -> {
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

                if (errorMsg != null && errorMsg.contains("無法在短時間內重複操作，請休息1分鐘後再嘗試")) {
                    startGenerateButtonCountdown();
                } else {
                    binding.generateButton.setEnabled(true);
                    binding.generateButton.setText("Generate");
                }
            }
        });

        viewModel.getImageUrl().observe(this, url -> {
            Log.d("ImageURL", "載入圖片網址: " + url);
            Glide.with(this)
                .asBitmap()
                .load(url)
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
                        Toast.makeText(MainActivity.this, "圖片載入失敗", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {}
                });
        });
    }

    private void checkPermissionAndSave() {
        saveImage();
    }

    private void saveImage() {
        if (currentBitmap == null) {
            Toast.makeText(this, "沒有圖片可儲存", Toast.LENGTH_SHORT).show();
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
                binding.generateButton.setText("請稍候 (" + (millisUntilFinished / 1000) + "s)");
            }

            @Override
            public void onFinish() {
                binding.generateButton.setEnabled(true);
                binding.generateButton.setText("Generate");
            }
        }.start();
    }

    @Override
    protected void onDestroy() {
        if (generateButtonTimer != null) {
            generateButtonTimer.cancel();
        }
        super.onDestroy();
    }

    // Add the getApiKey method back in Java, but it calls the C++ function
    public native String getApiKey();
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