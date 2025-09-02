package com.example.myapplication;

import android.app.Service;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.IBinder;
import androidx.annotation.Nullable;

public class BackgroundMusicService extends Service {
    public static final String ACTION_PLAY = "com.example.myapplication.action.PLAY";
    public static final String ACTION_STOP = "com.example.myapplication.action.STOP";
    public static final String ACTION_PREVIEW = "com.example.myapplication.action.PREVIEW";
    public static final String ACTION_STOP_PREVIEW = "com.example.myapplication.action.STOP_PREVIEW";
    public static final String EXTRA_MUSIC_RESOURCE = "music_resource";
    public static final String EXTRA_VOLUME = "volume";

    private MediaPlayer mediaPlayer;
    private MediaPlayer previewPlayer;
    private float currentVolume = 0.5f;
    private int currentMusicResource = -1;

    @Override
    public void onCreate() {
        super.onCreate();
        mediaPlayer = new MediaPlayer();
        mediaPlayer.setLooping(true);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;

        String action = intent.getAction();
        if (action == null) return START_NOT_STICKY;

        switch (action) {
            case ACTION_PLAY:
                int musicResource = intent.getIntExtra(EXTRA_MUSIC_RESOURCE, -1);
                float volume = intent.getFloatExtra(EXTRA_VOLUME, currentVolume);
                playMusic(musicResource, volume);
                break;
            case ACTION_STOP:
                stopMusic();
                break;
            case ACTION_PREVIEW:
                int previewResource = intent.getIntExtra(EXTRA_MUSIC_RESOURCE, -1);
                float previewVolume = intent.getFloatExtra(EXTRA_VOLUME, currentVolume);
                previewMusic(previewResource, previewVolume);
                break;
            case ACTION_STOP_PREVIEW:
                stopPreview();
                break;
        }

        return START_NOT_STICKY;
    }

    private void playMusic(int musicResource, float volume) {
        try {
            if (mediaPlayer.isPlaying()) {
                if (musicResource == currentMusicResource) {
                    // 如果是同一首歌，只调整音量
                    mediaPlayer.setVolume(volume, volume);
                    currentVolume = volume;
                    return;
                }
                mediaPlayer.stop();
            }
            mediaPlayer.reset();
            
            if (musicResource != -1) {
                mediaPlayer.setDataSource(getResources().openRawResourceFd(musicResource));
                mediaPlayer.prepare();
                mediaPlayer.setVolume(volume, volume);
                mediaPlayer.start();
                currentMusicResource = musicResource;
                currentVolume = volume;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void stopMusic() {
        if (mediaPlayer.isPlaying()) {
            mediaPlayer.stop();
        }
        currentMusicResource = -1;
    }

    private void previewMusic(int musicResource, float volume) {
        try {
            stopPreview();
            
            if (musicResource != -1) {
                previewPlayer = new MediaPlayer();
                previewPlayer.setDataSource(getResources().openRawResourceFd(musicResource));
                previewPlayer.prepare();
                previewPlayer.setVolume(volume, volume);
                previewPlayer.start();
                
                // 预览播放完成后自动释放
                previewPlayer.setOnCompletionListener(mp -> {
                    mp.release();
                    previewPlayer = null;
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void stopPreview() {
        if (previewPlayer != null) {
            if (previewPlayer.isPlaying()) {
                previewPlayer.stop();
            }
            previewPlayer.release();
            previewPlayer = null;
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.stop();
            }
            mediaPlayer.release();
            mediaPlayer = null;
        }
        stopPreview();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}