package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.slider.Slider;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

public class SettingsActivity extends AppCompatActivity implements MusicAdapter.OnMusicItemClickListener {
    private static final String PREFS_NAME = "GameSettings";
    private static final String KEY_BACKGROUND_COLOR = "backgroundColor";
    private static final String KEY_MUSIC_RESOURCE = "musicResource";
    private static final String KEY_MUSIC_VOLUME = "musicVolume";

    private ChipGroup colorChipGroup;
    private RecyclerView musicRecyclerView;
    private MusicAdapter musicAdapter;
    private Slider volumeSlider;
    private SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        colorChipGroup = findViewById(R.id.colorChipGroup);
        musicRecyclerView = findViewById(R.id.musicRecyclerView);
        volumeSlider = findViewById(R.id.volumeSlider);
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

        saveButton.setOnClickListener(v -> saveSettings());
    }

    private void loadSettings() {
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

    private void saveSettings() {
        SharedPreferences.Editor editor = preferences.edit();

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

        // 通知MainActivity设置已更改
        setResult(RESULT_OK);
        finish();
    }

    private List<MusicAdapter.MusicItem> getMusicList() {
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

    private void loadMusicList() {
        musicAdapter.setMusicList(getMusicList());
    }

    @Override
    public void onMusicSelected(MusicAdapter.MusicItem item) {
        // 播放音乐预览
        Intent intent = new Intent(this, BackgroundMusicService.class);
        intent.setAction(BackgroundMusicService.ACTION_PREVIEW);
        intent.putExtra(BackgroundMusicService.EXTRA_MUSIC_RESOURCE, item.getResourceId());
        intent.putExtra(BackgroundMusicService.EXTRA_VOLUME, volumeSlider.getValue());
        startService(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 停止音乐预览
        Intent intent = new Intent(this, BackgroundMusicService.class);
        intent.setAction(BackgroundMusicService.ACTION_STOP_PREVIEW);
        startService(intent);
    }
} 