package com.example.tomatoplant.viewmodel;

import android.app.Application;
import android.os.CountDownTimer;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.tomatoplant.R;
import com.example.tomatoplant.data.dao.PointLogDao;
import com.example.tomatoplant.data.database.AppDatabase;
import com.example.tomatoplant.data.entity.PointLog;

public class GardenViewModel extends AndroidViewModel {

    private final PointLogDao pointLogDao;

    // 当前植物类型 (默认番茄)
    private final MutableLiveData<String> currentPlantType = new MutableLiveData<>("tomato");

    // 总分 (注意：这是一个观察数据库的 LiveData，不能手动 setValue)
    private final LiveData<Integer> totalPoints;

    // 视频资源 ID (R.raw.xxx)
    private final LiveData<Integer> plantVideoResId;

    // 图片资源 ID (R.drawable.xxx) - 用于垫底防闪烁
    private final LiveData<Integer> plantImageResId;

    // 植物状态描述
    private final LiveData<String> plantStageDescription;

    // 倒计时变量
    private final MutableLiveData<String> _timerText = new MutableLiveData<>("开始专注");
    private final MutableLiveData<Boolean> _isFocusing = new MutableLiveData<>(false);
    // --- 新增：夜间模式状态 ---
    private final MutableLiveData<Boolean> _isNightMode = new MutableLiveData<>(false); // 默认关闭
    private CountDownTimer countDownTimer;

    private static final int POINTS_PER_STAGE = 200;
    private static final int MAX_STAGE = 5;

    public GardenViewModel(@NonNull Application application) {
        super(application);
        AppDatabase db = AppDatabase.getDatabase(application);
        pointLogDao = db.pointLogDao();

        // 1. 计算总分
        // 逻辑：当 currentPlantType 改变时，自动去数据库查该植物的分数
        totalPoints = Transformations.switchMap(currentPlantType, type ->
                pointLogDao.getTotalPoints(type));

        // 2. 计算视频 ID
        plantVideoResId = Transformations.map(totalPoints, points -> {
            int p = (points == null) ? 0 : points;
            int stage = calculateStage(p);
            return getStageVideoResId(currentPlantType.getValue(), stage);
        });

        // 3. 计算图片 ID
        plantImageResId = Transformations.map(totalPoints, points -> {
            int p = (points == null) ? 0 : points;
            int stage = calculateStage(p);
            return getStageImageResId(currentPlantType.getValue(), stage);
        });

        // 4. 状态描述
        plantStageDescription = Transformations.map(totalPoints, points -> {
            int p = (points == null) ? 0 : points;
            int stage = calculateStage(p);
            return getStageName(stage);
        });
    }

    /**
     * 切换植物类型
     * 修改点：去掉了 totalPoints.setValue(0)，因为 switchMap 会自动处理数据更新
     */
    public void setPlantType(String type) {
        if (type != null && !type.equals(currentPlantType.getValue())) {
            currentPlantType.setValue(type);
            // 这里不需要手动设置 totalPoints 为 0。
            // 流程：currentPlantType 变了 -> switchMap 触发 -> 数据库查询新植物积分 -> totalPoints 自动更新
        }
    }


    // 对外暴露观察者
    public LiveData<Boolean> getIsNightMode() {
        return _isNightMode;
    }

    // 切换夜间模式的方法
    public void toggleNightMode() {
        Boolean current = _isNightMode.getValue();
        _isNightMode.setValue(current == null ? true : !current);
    }

    public void switchPlant(String targetType) {
        setPlantType(targetType);
    }

    public LiveData<String> getCurrentPlantType() { return currentPlantType; }
    public String getCurrentPlantTypeStr() { return currentPlantType.getValue(); }
    public LiveData<Integer> getTotalPoints() { return totalPoints; }

    public LiveData<Integer> getPlantVideoResId() { return plantVideoResId; }
    public LiveData<Integer> getPlantImageResId() { return plantImageResId; }

    public LiveData<String> getPlantStageDescription() { return plantStageDescription; }

    private int calculateStage(int points) {
        if (points < 0) return 0;
        int stage = points / POINTS_PER_STAGE;
        if (stage > MAX_STAGE) return MAX_STAGE;
        return stage;
    }

    // 获取视频资源
    private int getStageVideoResId(String type, int stage) {
        int resId = R.raw.tomato_stage_0;
        if ("tomato".equals(type)) {
            switch (stage) {
                case 0: resId = R.raw.tomato_stage_0; break;
                case 1: resId = R.raw.tomato_stage_1; break;
                case 2: resId = R.raw.tomato_stage_2; break;
                case 3: resId = R.raw.tomato_stage_3; break;
                case 4: resId = R.raw.tomato_stage_4; break;
                case 5: resId = R.raw.tomato_stage_5; break;
                default: resId = R.raw.tomato_stage_0; break;
            }
        } else if ("daisy".equals(type)) {
            switch (stage) {
                case 0: resId = R.raw.daisy_stage_0; break;
                case 1: resId = R.raw.daisy_stage_1; break;
                case 2: resId = R.raw.daisy_stage_2; break;
                case 3: resId = R.raw.daisy_stage_3; break;
                case 4: resId = R.raw.daisy_stage_4; break;
                case 5: resId = R.raw.daisy_stage_5; break;
                default: resId = R.raw.daisy_stage_0; break;
            }
        }
        return resId;
    }

    // 获取图片资源
    private int getStageImageResId(String type, int stage) {
        int resId = R.drawable.tomato_stage_0;
        if ("tomato".equals(type)) {
            switch (stage) {
                case 0: resId = R.drawable.tomato_stage_0; break;
                case 1: resId = R.drawable.tomato_stage_1; break;
                case 2: resId = R.drawable.tomato_stage_2; break;
                case 3: resId = R.drawable.tomato_stage_3; break;
                case 4: resId = R.drawable.tomato_stage_4; break;
                case 5: resId = R.drawable.tomato_stage_5; break;
                default: resId = R.drawable.tomato_stage_0; break;
            }
        } else if ("daisy".equals(type)) {
            switch (stage) {
                case 0: resId = R.drawable.daisy_stage_0; break;
                case 1: resId = R.drawable.daisy_stage_1; break;
                case 2: resId = R.drawable.daisy_stage_2; break;
                case 3: resId = R.drawable.daisy_stage_3; break;
                case 4: resId = R.drawable.daisy_stage_4; break;
                case 5: resId = R.drawable.daisy_stage_5; break;
                default: resId = R.drawable.daisy_stage_0; break;
            }
        }
        return resId;
    }

    private String getStageName(int stage) {
        switch (stage) {
            case 0: return "沉睡种子";
            case 1: return "初见萌芽";
            case 2: return "茁壮成长";
            case 3: return "枝繁叶茂";
            case 4: return "含苞待放";
            case 5: return "硕果累累";
            default: return "未知状态";
        }
    }

    // --- 倒计时逻辑 ---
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

    public void addPoints(int points, String reason) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            String type = currentPlantType.getValue();
            if (type == null) type = "tomato";
            // 确保你的 PointLog 实体有 type 字段，如果没有，需要修改 PointLog
            pointLogDao.insert(new PointLog(points, System.currentTimeMillis(), reason, type));
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (countDownTimer != null) countDownTimer.cancel();
    }
}