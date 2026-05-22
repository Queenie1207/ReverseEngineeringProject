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
import android.app.AlertDialog;
import android.view.LayoutInflater;
import android.widget.EditText;
import android.widget.ImageView;
import java.util.Random;

public class MainActivity extends AppCompatActivity {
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
    public native String getApiKey();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Initialize ViewModel0101
        AIRepository repository = new AIRepository(getApiKey());
        Log.e("192192", "onCreate0: api"+ getApiKey());
//
//        AIRepository repository1 = new AIRepository(getApiKey());
//        Log.e("192192", "onCreate1: api"+ getApiKey());

//        grade.properties ggg11
//        AIRepository repository = new AIRepository(BuildConfig.API_KEY);
//        Log.e("192192", "onCreate: api"+ BuildConfig.API_KEY);

        viewModel = new ViewModelProvider(this, new MainViewModelFactory(repository))
                .get(MainViewModel.class);

        setupUI();
        observeViewModel();
    }

    private void setupUI() {
        binding.generateButton.setOnClickListener(v -> {
            String prompt = binding.promptInput.getText().toString();
            showVerificationDialog(prompt);
        });

        binding.saveButton.setOnClickListener(v -> checkPermissionAndSave());
    }

    private void observeViewModel() {
        viewModel.getUiState().observe(this, state -> {
            if (state == MainViewModel.UIState.LOADING) {
                Log.e("192191", "observeViewModel: LOADING");
                binding.progressBar.setVisibility(View.VISIBLE);
                binding.errorText.setVisibility(View.GONE);
                binding.generatedImage.setVisibility(View.GONE);
                binding.saveButton.setVisibility(View.GONE);
            } else if (state == MainViewModel.UIState.READY) {
                Log.e("192191", "observeViewModel: READY");
                binding.progressBar.setVisibility(View.GONE);
                binding.errorText.setVisibility(View.GONE);
            } else if (state instanceof MainViewModel.UIState.Error) {
                Log.e("192191", "observeViewModel: state instanceof MainViewModel.UIState.Error");
                binding.progressBar.setVisibility(View.GONE);
                String errorMsg = ((MainViewModel.UIState.Error) state).getMessage();
                binding.errorText.setText(errorMsg);
                binding.errorText.setVisibility(View.VISIBLE);

                if (errorMsg != null && errorMsg.contains("無法在短時間內重複操作，請休息30秒後再嘗試")) {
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
        generateButtonTimer = new CountDownTimer(30_000, 1000) {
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

    private void showVerificationDialog(String prompt) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_verification, null);
        
        ImageView verificationImage = dialogView.findViewById(R.id.verificationImage);
        EditText verificationInput = dialogView.findViewById(R.id.verificationInput);
        
        // 使用本地drawable资源中的图片99999
        int[] imageResources = {
            R.drawable.verification_1,
            R.drawable.verification_2,
            R.drawable.verification_3
        };
        int randomIndex = new Random().nextInt(imageResources.length);
        int randomImage = imageResources[randomIndex];
        verificationImage.setImageResource(randomImage);
        
        // 根据图片设置正确答案
        String correctAnswer;
        switch (randomIndex) {
            case 0:
                correctAnswer = "6";  // 第一张图片
                break;
            case 1:
                correctAnswer = "5";  // 第二张图片
                break;
            case 2:
                correctAnswer = "3";  // 第三张图片
                break;
            default:
                correctAnswer = "1";
        }
        
        builder.setView(dialogView)
               .setTitle("how many colors can you find in this picture?")
               .setCancelable(false);
        
        AlertDialog dialog = builder.create();
        
        dialogView.findViewById(R.id.verifyButton).setOnClickListener(v -> {
            String input = verificationInput.getText().toString();
            if (correctAnswer.equals(input)) {
                dialog.dismiss();
                viewModel.generateImage(prompt);
            } else {
                verificationInput.setError("答案错误，请重新输入");
            }
        });
        
        dialog.show();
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