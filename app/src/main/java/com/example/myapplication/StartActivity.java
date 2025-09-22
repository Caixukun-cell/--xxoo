package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import com.google.android.material.button.MaterialButton;

public class StartActivity extends AppCompatActivity {
    // 额外板大小
    public static final String EXTRA_BOARD_SIZE = "board_size";
    // 偏好设置名称
    private static final String PREFS_NAME = "GameSettings";
    // 设置启动器
    private ActivityResultLauncher<Intent> settingsLauncher;

    @Override
    // 重写onCreate方法
    protected void onCreate(Bundle savedInstanceState) {
        // 调用父类onCreate方法
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_start);

        // 初始化设置启动器
        settingsLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    applySettings();
                }
            }
        );

        // 应用已保存的设置
        applySettings();

        // 设置难度按钮点击事件
        MaterialButton easyButton = findViewById(R.id.easyButton);
        MaterialButton normalButton = findViewById(R.id.normalButton);
        MaterialButton hardButton = findViewById(R.id.hardButton);
        MaterialButton bluetoothButton = findViewById(R.id.bluetoothButton);

        // 简单难度按钮点击事件
        easyButton.setOnClickListener(v -> startGame(6));
        normalButton.setOnClickListener(v -> startGame(8));
        hardButton.setOnClickListener(v -> startGame(10));
        
        // 蓝牙对战按钮点击事件
        bluetoothButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, MultiplayerActivity.class);
            startActivity(intent);
        });

        // 设置按钮点击事件
        findViewById(R.id.settingsButton).setOnClickListener(v -> {
            Intent intent = new Intent(this, SettingsActivity.class);
            settingsLauncher.launch(intent);
        });
    }

    // 开始游戏
    private void startGame(int boardSize) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(EXTRA_BOARD_SIZE, boardSize);
        startActivity(intent);
    }

    // 应用设置
    private void applySettings() {
        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        
        // 应用暗色模式设置
        boolean isDarkMode = preferences.getBoolean("darkMode", false);
        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
        
        // 应用背景颜色
        String color = preferences.getString("backgroundColor", "blue");
        int backgroundRes;
        switch (color) {
            case "green":
                backgroundRes = R.drawable.gradient_background_green;
                break;
            case "purple":
                backgroundRes = R.drawable.gradient_background_purple;
                break;
            default:
                backgroundRes = R.drawable.gradient_background_blue;
                break;
        }
        View root = findViewById(android.R.id.content);
        root.setBackgroundResource(backgroundRes);

        // 应用背景音乐
        int musicResource = preferences.getInt("musicResource", -1);
        float volume = preferences.getFloat("musicVolume", 0.5f);
        
        // 创建背景音乐Intent
        Intent musicIntent = new Intent(this, BackgroundMusicService.class);
        // 如果音乐资源不为-1
        if (musicResource != -1) {
            musicIntent.setAction(BackgroundMusicService.ACTION_PLAY);
            musicIntent.putExtra(BackgroundMusicService.EXTRA_MUSIC_RESOURCE, musicResource);
            musicIntent.putExtra(BackgroundMusicService.EXTRA_VOLUME, volume);
        } else {
            musicIntent.setAction(BackgroundMusicService.ACTION_STOP);
        }
        startService(musicIntent);
    }
} 