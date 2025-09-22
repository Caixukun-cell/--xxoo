package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

public class SettingsActivity extends AppCompatActivity implements MusicAdapter.OnMusicItemClickListener {
    // 偏好设置名称
    private static final String PREFS_NAME = "GameSettings";
    // 背景颜色键
    private static final String KEY_BACKGROUND_COLOR = "backgroundColor";
    // 音乐资源键
    private static final String KEY_MUSIC_RESOURCE = "musicResource";
    // 音乐音量键
    private static final String KEY_MUSIC_VOLUME = "musicVolume";
    // 暗色模式键
    private static final String KEY_DARK_MODE = "darkMode";

    // 颜色芯片组
    private ChipGroup colorChipGroup;
    // 音乐RecyclerView
    private RecyclerView musicRecyclerView;
    // 音乐适配器
    private MusicAdapter musicAdapter;
    // 音量Slider
    private Slider volumeSlider;
    // 暗色模式Switch
    private MaterialSwitch darkModeSwitch;
    // 偏好设置
    private SharedPreferences preferences;

    @Override
    // 创建设置Activity
    protected void onCreate(Bundle savedInstanceState) {
        // 调用父类onCreate方法
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        // 获取偏好设置
        preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        // 获取工具栏
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        // 设置工具栏返回按钮监听器
        toolbar.setNavigationOnClickListener(v -> finish());

        // 获取颜色芯片组
        colorChipGroup = findViewById(R.id.colorChipGroup);
        // 获取音乐RecyclerView
        musicRecyclerView = findViewById(R.id.musicRecyclerView);
        // 获取音量Slider
        volumeSlider = findViewById(R.id.volumeSlider);
        // 获取暗色模式Switch
        darkModeSwitch = findViewById(R.id.darkModeSwitch);
        // 获取保存按钮
        ExtendedFloatingActionButton saveButton = findViewById(R.id.saveButton);

        // 隐藏添加音乐按钮
        findViewById(R.id.addMusicButton).setVisibility(View.GONE);

        // 设置音乐列表
        musicAdapter = new MusicAdapter();
        musicAdapter.setOnMusicItemClickListener(this);
        musicRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        musicRecyclerView.setAdapter(musicAdapter);

        // 加载音乐列表
        loadMusicList();

        // 加载已保存的设置
        loadSettings();

        // 设置暗色模式开关监听器
        darkModeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // 只保存设置，不立即应用，避免Activity重新创建导致的无限循环
            preferences.edit().putBoolean(KEY_DARK_MODE, isChecked).apply();
        });

        // 设置背景色选择监听器（即时预览）
        colorChipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            applyBackgroundColorPreview(checkedId);
        });

        saveButton.setOnClickListener(v -> saveSettings());
    }

    private void loadSettings() {
        // 加载暗色模式设置
        boolean isDarkMode = preferences.getBoolean(KEY_DARK_MODE, false);
        darkModeSwitch.setChecked(isDarkMode);
        
        // 加载背景颜色设置
        String color = preferences.getString(KEY_BACKGROUND_COLOR, "blue");
        int chipId;
        switch (color) {
            case "green":
                chipId = R.id.colorChip2;
                break;
            case "purple":
                chipId = R.id.colorChip3;
                break;
            default:
                chipId = R.id.colorChip1;
                break;
        }
        ((Chip) findViewById(chipId)).setChecked(true);

        // 加载音量设置
        float volume = preferences.getFloat(KEY_MUSIC_VOLUME, 0.5f);
        volumeSlider.setValue(volume);

        // 加载已选择的音乐
        int musicResource = preferences.getInt(KEY_MUSIC_RESOURCE, -1);
        if (musicResource != -1) {
            for (int i = 0; i < musicAdapter.getItemCount(); i++) {
                if (musicResource == getMusicList().get(i).getResourceId()) {
                    musicAdapter.setSelectedPosition(i);
                    break;
                }
            }
        }
    }

    // 保存设置
    private void saveSettings() {
        // 获取偏好设置编辑器
        SharedPreferences.Editor editor = preferences.edit();

        // 保存暗色模式设置
        editor.putBoolean(KEY_DARK_MODE, darkModeSwitch.isChecked());

        // 保存背景颜色设置
        int selectedChipId = colorChipGroup.getCheckedChipId();
        String color;
        if (selectedChipId == R.id.colorChip2) {
            color = "green";
        } else if (selectedChipId == R.id.colorChip3) {
            color = "purple";
        } else {
            color = "blue";
        }
        editor.putString(KEY_BACKGROUND_COLOR, color);

        // 保存音量设置
        editor.putFloat(KEY_MUSIC_VOLUME, volumeSlider.getValue());

        // 保存选中的音乐
        int selectedPosition = musicAdapter.getSelectedPosition();
        if (selectedPosition != -1) {
            int musicResource = getMusicList().get(selectedPosition).getResourceId();
            editor.putInt(KEY_MUSIC_RESOURCE, musicResource);
        }

        editor.apply();

        Toast.makeText(this, "设置已保存", Toast.LENGTH_SHORT).show();

        // 通知MainActivity设置已更改
        setResult(RESULT_OK);
        finish();
    }

    // 获取音乐列表
    private List<MusicAdapter.MusicItem> getMusicList() {
        // 创建音乐列表
        List<MusicAdapter.MusicItem> musicList = new ArrayList<>();
        // 添加"关闭音乐"选项
        musicList.add(new MusicAdapter.MusicItem(getString(R.string.music_none), -1));

        // 获取R.raw类中的所有字段
        Field[] fields = R.raw.class.getFields();
        for (Field field : fields) {
            try {
                String name = formatMusicName(field.getName());
                int resourceId = field.getInt(null);
                musicList.add(new MusicAdapter.MusicItem(name, resourceId));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        return musicList;
    }

    // 格式化音乐名称
    private String formatMusicName(String rawName) {
        // 将下划线替换为空格，并将每个单词首字母大写
        String[] words = rawName.split("_");
        StringBuilder formattedName = new StringBuilder();
        for (String word : words) {
            if (formattedName.length() > 0) {
                formattedName.append(" ");
            }
            if (!word.isEmpty()) {
                formattedName.append(Character.toUpperCase(word.charAt(0)));
                if (word.length() > 1) {
                    formattedName.append(word.substring(1).toLowerCase());
                }
            }
        }
        return formattedName.toString();
    }

    // 加载音乐列表
    private void loadMusicList() {
        musicAdapter.setMusicList(getMusicList());
    }

    // 重写onMusicSelected方法
    @Override
    public void onMusicSelected(MusicAdapter.MusicItem item) {
        // 播放音乐预览
        Intent intent = new Intent(this, BackgroundMusicService.class);
        intent.setAction(BackgroundMusicService.ACTION_PREVIEW);
        intent.putExtra(BackgroundMusicService.EXTRA_MUSIC_RESOURCE, item.getResourceId());
        intent.putExtra(BackgroundMusicService.EXTRA_VOLUME, volumeSlider.getValue());
        startService(intent);
    }



    // 应用背景色预览
    private void applyBackgroundColorPreview(int checkedId) {
        String color;
        int backgroundRes;
        
        if (checkedId == R.id.colorChip2) {
            color = "green";
            backgroundRes = R.drawable.gradient_background_green;
        } else if (checkedId == R.id.colorChip3) {
            color = "purple";
            backgroundRes = R.drawable.gradient_background_purple;
        } else {
            color = "blue";
            backgroundRes = R.drawable.gradient_background_blue;
        }
        
        // 立即应用背景色预览
        View root = findViewById(android.R.id.content);
        root.setBackgroundResource(backgroundRes);
        
        Toast.makeText(this, "背景色已切换到" + getColorDisplayName(color), Toast.LENGTH_SHORT).show();
    }

    // 获取颜色显示名称
    private String getColorDisplayName(String color) {
        switch (color) {
            case "green":
                return "绿色";
            case "purple":
                return "紫色";
            case "blue":
            default:
                return "蓝色";
        }
    }

    // 重写onDestroy方法
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 停止音乐预览
        Intent intent = new Intent(this, BackgroundMusicService.class);
        intent.setAction(BackgroundMusicService.ACTION_STOP_PREVIEW);
        startService(intent);
    }
} 