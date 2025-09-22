package com.example.myapplication;

import android.app.Service;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.IBinder;
import androidx.annotation.Nullable;


public class BackgroundMusicService extends Service {
    //定义常量
    public static final String ACTION_PLAY = "com.example.myapplication.action.PLAY";
    //停止音乐
    public static final String ACTION_STOP = "com.example.myapplication.action.STOP";
    //预览音乐
    public static final String ACTION_PREVIEW = "com.example.myapplication.action.PREVIEW";
    //停止预览音乐
    public static final String ACTION_STOP_PREVIEW = "com.example.myapplication.action.STOP_PREVIEW";
    //音乐资源
    public static final String EXTRA_MUSIC_RESOURCE = "music_resource";
    //音量
    public static final String EXTRA_VOLUME = "volume";

    //媒体播放器
    private MediaPlayer mediaPlayer;
    //预览媒体播放器
    private MediaPlayer previewPlayer;
    //当前音量
    private float currentVolume = 0.5f;
    //当前音乐资源
    private int currentMusicResource = -1;

    //创建媒体播放器
    @Override
    public void onCreate() {
        super.onCreate();
        mediaPlayer = new MediaPlayer();
        mediaPlayer.setLooping(true);
    }

    //启动服务
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        //如果intent为空，返回START_NOT_STICKY
        if (intent == null) return START_NOT_STICKY;

        //获取action
        String action = intent.getAction();
        //如果action为空，返回START_NOT_STICKY
        if (action == null) return START_NOT_STICKY;

        //根据action执行不同的操作
        switch (action) {
            case ACTION_PLAY:
                //获取音乐资源
                int musicResource = intent.getIntExtra(EXTRA_MUSIC_RESOURCE, -1);
                //获取音量
                float volume = intent.getFloatExtra(EXTRA_VOLUME, currentVolume);
                playMusic(musicResource, volume);
                break;
            //停止音乐
            case ACTION_STOP:
                stopMusic();
                break;
            //预览音乐
            case ACTION_PREVIEW:
                int previewResource = intent.getIntExtra(EXTRA_MUSIC_RESOURCE, -1);
                float previewVolume = intent.getFloatExtra(EXTRA_VOLUME, currentVolume);
                previewMusic(previewResource, previewVolume);
                break;
            //停止预览音乐
            case ACTION_STOP_PREVIEW:
                stopPreview();
                break;
        }

        return START_NOT_STICKY;
    }

    //播放音乐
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
            
            //如果音乐资源不为空，则设置媒体播放器
            if (musicResource != -1) {
                //设置媒体播放器
                mediaPlayer.setDataSource(getResources().openRawResourceFd(musicResource));
                mediaPlayer.prepare();
                //设置音量
                mediaPlayer.setVolume(volume, volume);
                //播放音乐
                mediaPlayer.start();
                currentMusicResource = musicResource;
                currentVolume = volume;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    //停止音乐
    private void stopMusic() {
        if (mediaPlayer.isPlaying()) {
            mediaPlayer.stop();
        }
        currentMusicResource = -1;
    }

    //预览音乐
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

    //停止预览音乐
    private void stopPreview() {
        //如果预览媒体播放器不为空，则停止预览音乐
        if (previewPlayer != null) {
            //如果预览媒体播放器正在播放，则停止预览音乐
            if (previewPlayer.isPlaying()) {
                //停止预览音乐
                previewPlayer.stop();
            }
            //释放预览媒体播放器
            previewPlayer.release();
            previewPlayer = null;
        }
    }

    //销毁服务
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