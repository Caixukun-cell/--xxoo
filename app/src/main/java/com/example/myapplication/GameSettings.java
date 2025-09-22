package com.example.myapplication;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

// 游戏设置类
public class GameSettings {
    // 背景颜色
    private static final String KEY_BACKGROUND_COLOR = "background_color";
    // 音乐选择
    private static final String KEY_MUSIC_CHOICE = "music_choice";
    // 音乐音量
    private static final String KEY_MUSIC_VOLUME = "music_volume";

    // 共享偏好
    private final SharedPreferences prefs;

    // 构造函数
    public GameSettings(Context context) {
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
    }

    // 设置背景颜色
    public void setBackgroundColor(String color) {
        prefs.edit().putString(KEY_BACKGROUND_COLOR, color).apply();
    }

    // 获取背景颜色
    public String getBackgroundColor() {
        return prefs.getString(KEY_BACKGROUND_COLOR, "blue");
    }

    // 设置音乐选择
    public void setMusicChoice(String music) {
        prefs.edit().putString(KEY_MUSIC_CHOICE, music).apply();
    }

    // 获取音乐选择
    public String getMusicChoice() {
        return prefs.getString(KEY_MUSIC_CHOICE, "none");
    }

    // 设置音乐音量
    public void setMusicVolume(float volume) {
        prefs.edit().putFloat(KEY_MUSIC_VOLUME, volume).apply();
    }

    // 获取音乐音量
    public float getMusicVolume() {
        return prefs.getFloat(KEY_MUSIC_VOLUME, 1.0f);
    }

    // 获取背景颜色资源
    public int getBackgroundColorResource() {
        String color = getBackgroundColor();
        switch (color) {
            case "blue":
                return R.color.background_blue;
            case "green":
                return R.color.background_green;
            case "purple":
                return R.color.background_purple;
            default:
                return R.color.background_blue;
        }
    }

    // 获取背景渐变资源
    public int getBackgroundGradientResource() {
        String color = getBackgroundColor();
        switch (color) {
            case "blue":
                return R.drawable.gradient_background_blue;
            case "green":
                return R.drawable.gradient_background_green;
            case "purple":
                return R.drawable.gradient_background_purple;
            default:
                return R.drawable.gradient_background_blue;
        }
    }
} 