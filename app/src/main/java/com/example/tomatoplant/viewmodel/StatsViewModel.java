package com.example.tomatoplant.viewmodel;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.tomatoplant.data.database.AppDatabase;
import com.example.tomatoplant.data.entity.PointLog;
import com.example.tomatoplant.utils.UsageStatsUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class StatsViewModel extends AndroidViewModel {

    // ---原有：积分相关---
    private final LiveData<List<PointLog>> weeklyLogs;
    private final LiveData<Integer> totalPoints;

    // ---新增：时长相关---
    // 存储最近7天的使用时长（单位：分钟），List索引 0=6天前 ... 6=今天
    private final MutableLiveData<List<Integer>> usageDurationData = new MutableLiveData<>();
    // 存储当前的每日限额（单位：分钟）
    private final MutableLiveData<Integer> dailyLimit = new MutableLiveData<>();

    public StatsViewModel(@NonNull Application application) {
        super(application);
        AppDatabase db = AppDatabase.getDatabase(application);

        // 1. 初始化积分数据
        totalPoints = db.pointLogDao().getTotalPoints("tomato");
        long sevenDaysAgo = getSevenDaysAgoTimestamp();
        weeklyLogs = db.pointLogDao().getLogsSince(sevenDaysAgo);

        // 2. 初始化时长数据
        loadUsageStats();
    }

    // --- Getter ---
    public LiveData<List<PointLog>> getWeeklyLogs() { return weeklyLogs; }
    public LiveData<Integer> getTotalPoints() { return totalPoints; }
    public LiveData<List<Integer>> getUsageDurationData() { return usageDurationData; }
    public LiveData<Integer> getDailyLimit() { return dailyLimit; }

    // --- 核心逻辑：加载应用使用时长 ---
    public void loadUsageStats() {
        new Thread(() -> {
            Context context = getApplication();
            SharedPreferences prefs = context.getSharedPreferences("MonitorPrefs", Context.MODE_PRIVATE);

            // 1. 获取用户设置
            int limit = prefs.getInt("daily_limit_minutes", 60);
            dailyLimit.postValue(limit); // 通知 UI 更新限额线

            Set<String> packages = prefs.getStringSet("selected_packages", new HashSet<>());

            // 2. 准备计算 7 天数据
            List<Integer> durations = new ArrayList<>();
            Calendar calendar = Calendar.getInstance();

            // 倒推回 6 天前 (共7天)
            calendar.add(Calendar.DAY_OF_YEAR, -6);

            for (int i = 0; i < 7; i++) {
                // 设置当天的 00:00:00
                calendar.set(Calendar.HOUR_OF_DAY, 0);
                calendar.set(Calendar.MINUTE, 0);
                calendar.set(Calendar.SECOND, 0);
                calendar.set(Calendar.MILLISECOND, 0);
                long start = calendar.getTimeInMillis();

                // 设置当天的 23:59:59
                calendar.set(Calendar.HOUR_OF_DAY, 23);
                calendar.set(Calendar.MINUTE, 59);
                calendar.set(Calendar.SECOND, 59);
                long end = calendar.getTimeInMillis();

                // 查询工具类 (返回毫秒)
                long timeMs = UsageStatsUtils.getUsageTime(context, packages, start, end);
                int minutes = (int) (timeMs / 1000 / 60);

                durations.add(minutes);

                // 拨到下一天
                calendar.add(Calendar.DAY_OF_YEAR, 1);
            }

            // 推送数据给 UI
            usageDurationData.postValue(durations);

        }).start();
    }

    // 供 UI 调用：当用户从设置页回来时刷新数据
    public void refreshUsageStats() {
        loadUsageStats();
    }

    // 辅助：计算7天前的时间戳 (用于数据库查询)
    private long getSevenDaysAgoTimestamp() {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -6);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        return calendar.getTimeInMillis();
    }
}