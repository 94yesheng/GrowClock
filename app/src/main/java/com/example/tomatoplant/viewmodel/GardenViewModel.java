package com.example.tomatoplant.viewmodel;

import android.app.Application;
import android.os.CountDownTimer;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.tomatoplant.data.dao.PointLogDao;
import com.example.tomatoplant.data.database.AppDatabase;
import com.example.tomatoplant.data.entity.PointLog;

// 1. 改成继承 AndroidViewModel (为了获取数据库)
public class GardenViewModel extends AndroidViewModel {

    private final PointLogDao pointLogDao;
    private final LiveData<Integer> totalPoints; // 实时总分

    // 植物的状态 (Seed, Sprout, Flower...)
    // 我们用 Integer 代表图片资源ID (R.drawable.xxx)
    private final LiveData<Integer> plantResId;

    // 原有的倒计时变量
    private final MutableLiveData<String> _timerText = new MutableLiveData<>("开始专注");
    private final MutableLiveData<Boolean> _isFocusing = new MutableLiveData<>(false);
    private CountDownTimer countDownTimer;

    public GardenViewModel(@NonNull Application application) {
        super(application);
        // 初始化数据库
        AppDatabase db = AppDatabase.getDatabase(application);
        pointLogDao = db.pointLogDao();

        // 获取总分
        totalPoints = pointLogDao.getTotalPoints();

        // 核心逻辑：当 totalPoints 变化时，自动计算出应该显示哪张图
        plantResId = Transformations.map(totalPoints, points -> {
            if (points == null) points = 0;

            // --- 植物进化规则 ---
            if (points < 100) {
                return android.R.drawable.ic_menu_agenda; // 阶段1: 种子 (暂时用系统图标代替)
            } else if (points < 500) {
                return android.R.drawable.ic_menu_gallery; // 阶段2: 幼苗
            } else {
                return android.R.drawable.ic_menu_camera; // 阶段3: 开花
            }
        });
    }

    // 暴露给 Fragment
    public LiveData<String> getTimerText() { return _timerText; }
    public LiveData<Boolean> getIsFocusing() { return _isFocusing; }
    public LiveData<Integer> getTotalPoints() { return totalPoints; }
    public LiveData<Integer> getPlantResId() { return plantResId; }

    // --- 倒计时逻辑 (增加加分功能) ---
    public void startFocus(int durationMinutes) {
        if (Boolean.TRUE.equals(_isFocusing.getValue())) return;
        _isFocusing.setValue(true);

        long totalMillis = (long) durationMinutes * 60 * 1000;
        countDownTimer = new CountDownTimer(totalMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long minutes = millisUntilFinished / 1000 / 60;
                long seconds = (millisUntilFinished / 1000) % 60;
                _timerText.setValue(String.format("专注中 %02d:%02d", minutes, seconds));
            }

            @Override
            public void onFinish() {
                _timerText.setValue("完成！积分+50");
                _isFocusing.setValue(false);

                // 专注完成，加 50 分！
                addPoints(50, "专注完成");
            }
        };
        countDownTimer.start();
    }

    public void stopFocus() {
        if (countDownTimer != null) countDownTimer.cancel();
        _isFocusing.setValue(false);
        _timerText.setValue("开始专注");
    }

    // 辅助方法：增加积分 (后台线程执行)
    public void addPoints(int points, String reason) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            pointLogDao.insert(new PointLog(points, System.currentTimeMillis(), reason));
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (countDownTimer != null) countDownTimer.cancel();
    }
}