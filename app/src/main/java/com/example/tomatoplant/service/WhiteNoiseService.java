package com.example.tomatoplant.service;

import android.app.Service;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Binder;
import android.os.IBinder;

import androidx.annotation.Nullable;

import com.example.tomatoplant.R;

import java.util.HashMap;
import java.util.Map;

public class WhiteNoiseService extends Service {

    // 1. 定义四个播放器，分别对应四种声音
    private MediaPlayer playerRain;      // 雨声 - rain.mp3
    private MediaPlayer playerWave;      // 海浪 - wave.mp3
    private MediaPlayer playerWind;      // 风声 - wind.mp3
    private MediaPlayer playerWriting;   // 写字 - writing.mp3

    // 用于保存当前音量 (0.0f - 1.0f)
    private float volumeRain = 0f;
    private float volumeWave = 0f;
    private float volumeWind = 0f;
    private float volumeWriting = 0f;

    // Binder 实例，用于让 Activity 获取这个 Service
    private final IBinder binder = new LocalBinder();

    public class LocalBinder extends Binder {
        public WhiteNoiseService getService() {
            return WhiteNoiseService.this;
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        // 2. 初始化播放器 (创建实例，但不开始播放)
        // setLooping(true) 表示循环播放

        // 初始化播放器，正确匹配音轨文件
        playerRain = MediaPlayer.create(this, R.raw.rain);
        if (playerRain != null) playerRain.setLooping(true);

        playerWave = MediaPlayer.create(this, R.raw.wave);
        if (playerWave != null) playerWave.setLooping(true);

        playerWind = MediaPlayer.create(this, R.raw.wind);
        if (playerWind != null) playerWind.setLooping(true);

        playerWriting = MediaPlayer.create(this, R.raw.writing);
        if (playerWriting != null) playerWriting.setLooping(true);

        // 默认先全部静音并开始播放 (为了响应滑块，我们让它一直在后台“静音播放”)
        // 这样拖动滑块时声音会立刻出来，没有延迟
        updateVolume();
        startAll();
    }

    // 启动所有播放器
    private void startAll() {
        if (playerRain != null && !playerRain.isPlaying()) playerRain.start();
        if (playerWave != null && !playerWave.isPlaying()) playerWave.start();
        if (playerWind != null && !playerWind.isPlaying()) playerWind.start();
        if (playerWriting != null && !playerWriting.isPlaying()) playerWriting.start();
    }

    // 3. 核心方法：设置音量
    // progress: 0 - 100 (SeekBar 的数值)
    public void setVolume(String type, int progress) {
        // 把 0-100 转换成 0.0 - 1.0
        float volume = progress / 100f;

        switch (type) {
            case "rain":
                volumeRain = volume;
                if (playerRain != null) playerRain.setVolume(volumeRain, volumeRain);
                break;
            case "wave":
                volumeWave = volume;
                if (playerWave != null) playerWave.setVolume(volumeWave, volumeWave);
                break;
            case "wind":
                volumeWind = volume;
                if (playerWind != null) playerWind.setVolume(volumeWind, volumeWind);
                break;
            case "writing":
                volumeWriting = volume;
                if (playerWriting != null) playerWriting.setVolume(volumeWriting, volumeWriting);
                break;
            // TODO: 添加新音轨时，在此处添加对应的case分支
        }
    }

    // 初始化时设为静音
    private void updateVolume() {
        if (playerRain != null) playerRain.setVolume(0, 0);
        if (playerWave != null) playerWave.setVolume(0, 0);
        if (playerWind != null) playerWind.setVolume(0, 0);
        if (playerWriting != null) playerWriting.setVolume(0, 0);
    }

    public int getVolume(String type) {
        float volume = 0f;
        switch (type) {
            case "rain": volume = volumeRain; break;
            case "wave": volume = volumeWave; break;
            case "wind": volume = volumeWind; break;
            case "writing": volume = volumeWriting; break;
            // TODO: 添加新音轨时，在此处添加对应的case分支
        }
        // 把 0.5 变回 50
        return (int) (volume * 100);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        // 4. 释放资源 (非常重要，否则会内存泄漏)
        if (playerRain != null) { playerRain.stop(); playerRain.release(); }
        if (playerWave != null) { playerWave.stop(); playerWave.release(); }
        if (playerWind != null) { playerWind.stop(); playerWind.release(); }
        if (playerWriting != null) { playerWriting.stop(); playerWriting.release(); }
    }
}