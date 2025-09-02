package com.example.myapplication;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

public class GameSettings {
    private static final String KEY_BACKGROUND_COLOR = "background_color";
    private static final String KEY_MUSIC_CHOICE = "music_choice";
    private static final String KEY_MUSIC_VOLUME = "music_volume";

    private final SharedPreferences prefs;

    public GameSettings(Context context) {
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
    }

    public void setBackgroundColor(String color) {
        prefs.edit().putString(KEY_BACKGROUND_COLOR, color).apply();
    }

    public String getBackgroundColor() {
        return prefs.getString(KEY_BACKGROUND_COLOR, "blue");
    }

    public void setMusicChoice(String music) {
        prefs.edit().putString(KEY_MUSIC_CHOICE, music).apply();
    }

    public String getMusicChoice() {
        return prefs.getString(KEY_MUSIC_CHOICE, "none");
    }

    public void setMusicVolume(float volume) {
        prefs.edit().putFloat(KEY_MUSIC_VOLUME, volume).apply();
    }

    public float getMusicVolume() {
        return prefs.getFloat(KEY_MUSIC_VOLUME, 1.0f);
    }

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