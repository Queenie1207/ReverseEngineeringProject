package com.example.reverseengineeringproject;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.example.reverseengineeringproject.databinding.ActivityMainBinding;
import com.example.reverseengineeringproject.repository.AIRepository;
import com.example.reverseengineeringproject.viewmodel.MainViewModel;
import java.util.Random;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private MainViewModel viewModel;
    private Bitmap currentBitmap;
    private CountDownTimer generateButtonTimer;

    // 请求存储权限
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    isGranted -> {
                        if (isGranted) saveImage();
                        else Toast.makeText(this, "Permission denied to save image", Toast.LENGTH_SHORT).show();
                    });

    static { System.loadLibrary("native-lib"); }
    public native String getApiKey();

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        AIRepository repo = new AIRepository(getApiKey());
        viewModel = new ViewModelProvider(this, new MainViewModelFactory(repo))
                .get(MainViewModel.class);

        setupUI();
        observeViewModel();
    }

    private void setupUI() {

        // Generate
        binding.generateButton.setOnClickListener(v -> {
            String prompt = binding.promptInput.getText().toString();
            viewModel.generateImage(prompt);
        });

        // Save
        binding.saveButton.setOnClickListener(
                v -> requestPermissionLauncher.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE));

        // Search（原 Change Color）
        binding.btnSearch.setOnClickListener(v -> {
            int color = Color.rgb(new Random().nextInt(256),
                    new Random().nextInt(256),
                    new Random().nextInt(256));
            binding.main.setBackgroundColor(color);
        });

        // 四颗干扰按钮
        binding.getApi1.setOnClickListener(v ->
                Toast.makeText(this, "Decoy 1", Toast.LENGTH_SHORT).show());

        binding.getApi2.setOnClickListener(v ->
                Toast.makeText(this, "Decoy 2", Toast.LENGTH_SHORT).show());

        binding.getApi3.setOnClickListener(v ->
                Toast.makeText(this, "Decoy 3", Toast.LENGTH_SHORT).show());

        binding.getApi4.setOnClickListener(v ->
                Toast.makeText(this, "Decoy 4", Toast.LENGTH_SHORT).show());
    }

    private void observeViewModel() {
        /* 你的原来 observe 逻辑保持不变，这里略 */
    }

    private void saveImage() {
        /* 保存逻辑保持不变，这里略 */
    }

    private void startGenerateButtonCountdown() { /* 同上 */ }

    @Override protected void onDestroy() {
        if (generateButtonTimer != null) generateButtonTimer.cancel();
        super.onDestroy();
    }
}

/* Factory 类保持不变 */
class MainViewModelFactory implements ViewModelProvider.Factory {
    private final AIRepository repository;
    public MainViewModelFactory(AIRepository repository) { this.repository = repository; }
    @NonNull @Override @SuppressWarnings("unchecked")
    public <T extends androidx.lifecycle.ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(MainViewModel.class)) {
            return (T) new MainViewModel(repository);
        }
        throw new IllegalArgumentException("Unknown ViewModel class: " + modelClass.getName());
    }
}
