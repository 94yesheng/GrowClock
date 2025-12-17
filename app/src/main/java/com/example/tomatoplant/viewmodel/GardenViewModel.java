package com.example.tomatoplant.viewmodel;

import android.app.Application;
import android.os.CountDownTimer;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.tomatoplant.R; // 必须导入，用于引用颜色资源
import com.example.tomatoplant.data.dao.PointLogDao;
import com.example.tomatoplant.data.database.AppDatabase;
import com.example.tomatoplant.data.entity.PointLog;

public class GardenViewModel extends AndroidViewModel {

    private final PointLogDao pointLogDao;

    // --- 新增：当前植物类型 (默认番茄) ---
    private final MutableLiveData<String> currentPlantType = new MutableLiveData<>("tomato");

    // --- 升级：总分 (根据 plantType 动态变化) ---
    private final LiveData<Integer> totalPoints;

    // --- 升级：植物颜色资源ID (R.color.xxx) ---
    // 我们用颜色来代表植物状态，配合之前定义的 shape_plant_circle 使用
    private final LiveData<Integer> plantColorResId;

    // --- 新增：植物状态描述文字 ---
    private final LiveData<String> plantStageDescription;

    // --- 原有保留：倒计时变量 ---
    private final MutableLiveData<String> _timerText = new MutableLiveData<>("开始专注");
    private final MutableLiveData<Boolean> _isFocusing = new MutableLiveData<>(false);
    private CountDownTimer countDownTimer;

    public GardenViewModel(@NonNull Application application) {
        super(application);
        AppDatabase db = AppDatabase.getDatabase(application);
        pointLogDao = db.pointLogDao();

        // 1. 级联监听：当 "当前植物类型" 变化时，自动去查对应植物的分数
        // 这样切换植物时，分数会自动变
        totalPoints = Transformations.switchMap(currentPlantType, type ->
                pointLogDao.getTotalPoints(type));

        // 2. 核心逻辑升级：积分 -> 阶段 -> 颜色资源ID
        plantColorResId = Transformations.map(totalPoints, points -> {
            int p = (points == null) ? 0 : points;
            int stage = calculateStage(p); // 计算阶段 (-2 到 4)
            return getStageColorResId(currentPlantType.getValue(), stage); // 获取颜色
        });

        // 3. 辅助逻辑：积分 -> 阶段 -> 描述文字
        plantStageDescription = Transformations.map(totalPoints, points -> {
            int p = (points == null) ? 0 : points;
            int stage = calculateStage(p);
            return getStageName(stage);
        });
    }

    // ==========================================
    // Part 1: 新增的植物逻辑 (The Brain Upgrade)
    // ==========================================

    public void switchPlant(String newType) {
        // 切换当前植物类型，LiveData 会自动触发 totalPoints 更新
        currentPlantType.setValue(newType);
    }

    public String getCurrentPlantTypeStr() {
        return currentPlantType.getValue();
    }

    public LiveData<String> getCurrentPlantType() {
        return currentPlantType;
    }

    public LiveData<Integer> getTotalPoints() { return totalPoints; }
    public LiveData<Integer> getPlantColorResId() { return plantColorResId; }
    public LiveData<String> getPlantStageDescription() { return plantStageDescription; }

    // 算法：积分转阶段 (-2 ~ 4)
    private int calculateStage(int points) {
        if (points <= -100) return -2; // 枯萎
        if (points < 0) return -1;     // 枯黄
        if (points < 100) return 0;    // 种子
        if (points < 300) return 1;    // 幼苗
        if (points < 600) return 2;    // 成体
        if (points < 1000) return 3;   // 开花
        return 4;                      // 结果
    }

    // 映射：根据 类型+阶段 返回 colors.xml 里的颜色 ID
    private int getStageColorResId(String type, int stage) {
        // 处理通用死亡状态
        if (stage == -2) return R.color.plant_dead;
        if (stage == -1) return R.color.plant_withered;

        if ("tomato".equals(type)) {
            switch (stage) {
                case 0: return R.color.tomato_seed;
                case 1: return R.color.tomato_sprout;
                case 2: return R.color.tomato_adult;
                case 3: return R.color.tomato_flower;
                case 4: return R.color.tomato_fruit;
            }
        } else if ("daisy".equals(type)) {
            switch (stage) {
                case 0: return R.color.daisy_seed;
                case 1: return R.color.daisy_sprout;
                case 2: return R.color.daisy_adult;
                case 3: return R.color.daisy_flower;
                case 4: return R.color.daisy_fruit;
            }
        }
        return R.color.plant_dead; // 默认
    }

    private String getStageName(int stage) {
        switch (stage) {
            case -2: return "遗憾枯萎";
            case -1: return "急需拯救";
            case 0: return "小小种子";
            case 1: return "破土幼苗";
            case 2: return "茁壮成长";
            case 3: return "含苞待放";
            case 4: return "硕果累累";
            default: return "未知状态";
        }
    }

    // ==========================================
    // Part 2: 原有的倒计时与加分逻辑 (保留并微调)
    // ==========================================

    public LiveData<String> getTimerText() { return _timerText; }
    public LiveData<Boolean> getIsFocusing() { return _isFocusing; }

    public void startFocus(int durationMinutes) {
        if (Boolean.TRUE.equals(_isFocusing.getValue())) return;
        _isFocusing.setValue(true);

        long totalMillis = (long) durationMinutes * 60 * 1000;
        countDownTimer = new CountDownTimer(totalMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long minutes = millisUntilFinished / 1000 / 60;
                long seconds = (millisUntilFinished / 1000) % 60;
                _timerText.postValue(String.format("专注中 %02d:%02d", minutes, seconds));
            }

            @Override
            public void onFinish() {
                _timerText.postValue("完成！积分+50");
                _isFocusing.postValue(false);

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
            // ★★★ 关键修改：加分时，必须指定加给“当前正在种的植物” ★★★
            // 从 currentPlantType 获取类型，而不是写死 "tomato"
            String type = currentPlantType.getValue();
            if (type == null) type = "tomato"; // 防空

            pointLogDao.insert(new PointLog(points, System.currentTimeMillis(), reason, type));
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (countDownTimer != null) countDownTimer.cancel();
    }
}