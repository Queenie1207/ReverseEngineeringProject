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
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.Button;
import android.widget.TextView;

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
import android.graphics.Color;
import java.util.Random;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private ActivityMainBinding binding;
    private MainViewModel viewModel;
    private Bitmap currentBitmap;
    private CountDownTimer generateButtonTimer;
    private Button logoutButton;
    private SharedPreferences sharedPreferences;

    // 添加混淆用的API相关变量
    private static final String API1_ENDPOINT = "https://api.example.com/v1/endpoint1";
    private static final String API2_ENDPOINT = "https://api.example.com/v1/endpoint2";
    private static final String API3_ENDPOINT = "https://api.example.com/v1/endpoint3";
    private static final String API4_ENDPOINT = "https://api.example.com/v1/endpoint4";
    private static final String API_KEY = "dummy_api_key_for_obfuscation";

    // 添加混淆用的API相关方法
    private void processAPI1Request() {
        // 空方法，仅用于混淆
        Log.d(TAG, "Processing API1 request to: " + API1_ENDPOINT);
    }

    private void processAPI2Request() {
        // 空方法，仅用于混淆
        Log.d(TAG, "Processing API2 request to: " + API2_ENDPOINT);
    }

    private void processAPI3Request() {
        // 空方法，仅用于混淆
        Log.d(TAG, "Processing API3 request to: " + API3_ENDPOINT);
    }

    private void processAPI4Request() {
        // 空方法，仅用于混淆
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

    // Declare new native methods
    public native byte[] getSignatureBytesNative();
    public native boolean checkSignatureHashNative(String hash);
    public native boolean checkCodeIntegrityNative();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);
            Log.d(TAG, "onCreate: Starting initialization");

            Log.d(TAG, "0210139201412");
            // 添加代码完整性检查
            boolean integrityCheck = false;
            try {
                Log.d(TAG, "开始调用native完整性检查");
                integrityCheck = checkCodeIntegrityNative();
                Toast.makeText(this, "native完整性检查完成，结果: " + integrityCheck, Toast.LENGTH_LONG).show();
                Log.d(TAG, "native完整性检查完成，结果: " + integrityCheck);
                
            } catch (UnsatisfiedLinkError e) {
                Log.e(TAG, "无法加载native库: " + e.getMessage(), e);
                integrityCheck = false;
            } catch (Exception e) {
                Log.e(TAG, "完整性检查异常: " + e.getMessage(), e);
                integrityCheck = false;
            }
            //999999999
            integrityCheck=true;
            if (!integrityCheck) {
                Log.e(TAG, "代码完整性检查失败");
                Toast.makeText(this, "應用完整性檢查失敗", Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            
            try {
                binding = ActivityMainBinding.inflate(getLayoutInflater());
                setContentView(binding.getRoot());
                Log.d(TAG, "onCreate: Content view set");
            } catch (Exception e) {
                Log.e(TAG, "设置视图失败: " + e.getMessage(), e);
                Toast.makeText(this, "應用初始化失敗", Toast.LENGTH_LONG).show();
                finish();
                return;
            }

            // Initialize UI components first
            try {
                setupUI();
                Log.d(TAG, "onCreate: UI setup completed");
            } catch (Exception e) {
                Log.e(TAG, "Error in setupUI: " + e.getMessage(), e);
                Toast.makeText(this, "UI初始化失敗", Toast.LENGTH_LONG).show();
                finish();
                return;
            }

            // --- Signature Check Logic ---
            byte[] signatureBytes = null;
            try {
                signatureBytes = getSignatureBytesNative();
                Log.d(TAG, "onCreate: Got signature bytes: " + (signatureBytes != null));
            } catch (Exception e) {
                Log.e(TAG, "获取签名失败: " + e.getMessage(), e);
                Toast.makeText(this, "簽名驗證失敗", Toast.LENGTH_LONG).show();
//                999999
//                finish();
//                return;
            }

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
                    Toast.makeText(this, "簽名驗證失敗", Toast.LENGTH_LONG).show();
//                    9999
//                    finish();
//                    return;
                }
            }

            boolean isSignatureValid = false;
            if (calculatedHash != null) {
                try {
                    Log.d(TAG, "Calling checkSignatureHashNative with: " + calculatedHash);
                    isSignatureValid = checkSignatureHashNative(calculatedHash);
                    Log.d(TAG, "Result of checkSignatureHashNative: " + isSignatureValid);
                } catch (Exception e) {
                    Log.e(TAG, "簽名驗證失敗: " + e.getMessage(), e);
                    Toast.makeText(this, "簽名驗證失敗", Toast.LENGTH_LONG).show();
//                    99999
//                    finish();
//                    return;
                }
            }

            // Initialize ViewModel based on signature validity
            AIRepository repository;
            try {
                //99999
                isSignatureValid=true;
                if (isSignatureValid) {
                    // Signature is valid, use the real API key from Native
                    String apiKey = getApiKey();
                    repository = new AIRepository(apiKey);
                    Log.d(TAG, "Using valid API Key: " + apiKey);
                } else {
                    // Signature is invalid, use a dummy/invalid key
                    repository = new AIRepository("DUMMY_INVALID_KEY");
                    Log.d(TAG, "Using dummy API Key due to invalid signature.");
                    Toast.makeText(this, "應用簽名無效，功能可能受限", Toast.LENGTH_LONG).show();
                }
                Log.d(TAG, "onCreate: Repository created");
            } catch (Exception e) {
                Log.e(TAG, "初始化Repository失败: " + e.getMessage(), e);
                Toast.makeText(this, "應用初始化失敗", Toast.LENGTH_LONG).show();
                finish();
                return;
            }

            // Initialize ViewModel after repository is created
            try {
                viewModel = new ViewModelProvider(this, new MainViewModelFactory(repository))
                        .get(MainViewModel.class);
                Log.d(TAG, "onCreate: ViewModel created");

                // Observe ViewModel after it's initialized
                observeViewModel();
                Log.d(TAG, "onCreate: ViewModel observation set up");
            } catch (Exception e) {
                Log.e(TAG, "Error initializing ViewModel: " + e.getMessage(), e);
                Toast.makeText(this, "應用初始化失敗", Toast.LENGTH_LONG).show();
                finish();
                return;
            }

            // Initialize SharedPreferences
            sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);

            // Check login status
            if (!sharedPreferences.getBoolean("isLoggedIn", false)) {
                // If not logged in, redirect to login activity
                startActivity(new Intent(this, LoginActivity.class));
                finish();
                return;
            }

            // 设置底部导航按钮点击事件
            binding.mainPageButton.setOnClickListener(v -> {
                processAPI1Request(); // 添加混淆代码
                Toast.makeText(this, "Main Page", Toast.LENGTH_SHORT).show();
            });
            
            binding.colorButton.setOnClickListener(v -> {
                processAPI2Request(); // 添加混淆代码
                changeBackgroundColor();
            });
            
            binding.searchButton.setOnClickListener(v -> {
                processAPI3Request(); // 添加混淆代码
                Toast.makeText(this, "Search", Toast.LENGTH_SHORT).show();
            });
            
            binding.saveButton.setOnClickListener(v -> {
                processAPI4Request(); // 添加混淆代码
                checkPermissionAndSave();
            });
            
            binding.logoutButton.setOnClickListener(v -> logout());

        } catch (Exception e) {
            Log.e(TAG, "Fatal error in onCreate: " + e.getMessage(), e);
            Toast.makeText(this, "應用初始化失敗", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        Log.d(TAG, "onSaveInstanceState: 保存Activity状态");
        try {
            if (binding != null && binding.promptInput != null) {
                outState.putString("prompt", binding.promptInput.getText().toString());
            }
            if (currentBitmap != null) {
                outState.putBoolean("hasImage", true);
            }
        } catch (Exception e) {
            Log.e(TAG, "保存状态时出错: " + e.getMessage(), e);
        }
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        Log.d(TAG, "onRestoreInstanceState: 恢复Activity状态");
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
            Log.e(TAG, "恢复状态时出错: " + e.getMessage(), e);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume: Activity resumed");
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
                        Log.e(TAG, "处理UI状态时出错: " + e.getMessage(), e);
                    }
                });
            }
        } catch (Exception e) {
            Log.e(TAG, "onResume时出错: " + e.getMessage(), e);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause: Activity paused");
        try {
            if (viewModel != null) {
                viewModel.getUiState().removeObservers(this);
            }
        } catch (Exception e) {
            Log.e(TAG, "onPause时出错: " + e.getMessage(), e);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop: Activity stopped");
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
            Log.d(TAG, "onDestroy: Activity destroyed");
        } catch (Exception e) {
            Log.e(TAG, "Error in onDestroy: " + e.getMessage(), e);
        } finally {
            super.onDestroy();
        }
    }

    @Override
    public void onBackPressed() {
        try {
            super.onBackPressed();
        } catch (Exception e) {
            Log.e(TAG, "Error in onBackPressed: " + e.getMessage(), e);
            finish();
        }
    }

    private void setupUI() {
        try {
            binding.generateButton.setOnClickListener(v -> {
                String prompt = binding.promptInput.getText().toString();
                viewModel.generateImage(prompt);
            });

            binding.saveButton.setOnClickListener(v -> checkPermissionAndSave());
            Log.d(TAG, "setupUI: UI components initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error in setupUI: " + e.getMessage(), e);
            throw e;
        }
    }

    private void observeViewModel() {
        try {
            viewModel.getImageUrl().observe(this, url -> {
                try {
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
                } catch (Exception e) {
                    Log.e(TAG, "Error in image URL observer: " + e.getMessage(), e);
                }
            });
            Log.d(TAG, "observeViewModel: ViewModel observers set up successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error in observeViewModel: " + e.getMessage(), e);
            throw e;
        }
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

    // Add the getApiKey method back in Java, but it calls the C++ function
    public native String getApiKey();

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
        // 生成随机颜色
        Random random = new Random();
        int color = Color.rgb(
            random.nextInt(256),
            random.nextInt(256),
            random.nextInt(256)
        );
        // 设置背景颜色
        View rootView = findViewById(R.id.main);
        rootView.setBackgroundColor(color);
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