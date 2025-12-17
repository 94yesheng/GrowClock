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
    private final MutableLiveData<List<Integer>> usageDurationData = new MutableLiveData<>();
    private final MutableLiveData<Integer> dailyLimit = new MutableLiveData<>();

    // ★★★ 新增：监控的应用名单 ★★★
    private final MutableLiveData<Set<String>> monitoredPackages = new MutableLiveData<>();

    public StatsViewModel(@NonNull Application application) {
        super(application);
        AppDatabase db = AppDatabase.getDatabase(application);

        totalPoints = db.pointLogDao().getTotalPoints("tomato");
        long sevenDaysAgo = getSevenDaysAgoTimestamp();
        weeklyLogs = db.pointLogDao().getLogsSince(sevenDaysAgo);

        loadUsageStats();
    }

    // --- Getter ---
    public LiveData<List<PointLog>> getWeeklyLogs() { return weeklyLogs; }
    public LiveData<Integer> getTotalPoints() { return totalPoints; }
    public LiveData<List<Integer>> getUsageDurationData() { return usageDurationData; }
    public LiveData<Integer> getDailyLimit() { return dailyLimit; }

    // ★★★ 新增 Getter ★★★
    public LiveData<Set<String>> getMonitoredPackages() { return monitoredPackages; }

    // --- ★★★ 新增：保存每日限额 ★★★ ---
    public void setDailyLimit(int minutes) {
        dailyLimit.setValue(minutes);
        SharedPreferences prefs = getApplication().getSharedPreferences("MonitorPrefs", Context.MODE_PRIVATE);
        prefs.edit().putInt("daily_limit_minutes", minutes).apply();
    }

    // --- ★★★ 新增：保存监控应用名单 ★★★ ---
    public void setMonitoredPackages(Set<String> packages) {
        monitoredPackages.setValue(packages);
        SharedPreferences prefs = getApplication().getSharedPreferences("MonitorPrefs", Context.MODE_PRIVATE);
        prefs.edit().putStringSet("selected_packages", packages).apply();

        // 保存后立即刷新一下统计数据
        loadUsageStats();
    }

    // --- 核心逻辑：加载应用使用时长 ---
    public void loadUsageStats() {
        new Thread(() -> {
            Context context = getApplication();
            SharedPreferences prefs = context.getSharedPreferences("MonitorPrefs", Context.MODE_PRIVATE);

            // 1. 获取用户设置
            int limit = prefs.getInt("daily_limit_minutes", 60);
            dailyLimit.postValue(limit);

            Set<String> packages = prefs.getStringSet("selected_packages", new HashSet<>());
            monitoredPackages.postValue(packages); // 更新 LiveData

            // 2. 准备计算 7 天数据
            List<Integer> durations = new ArrayList<>();
            Calendar calendar = Calendar.getInstance();
            calendar.add(Calendar.DAY_OF_YEAR, -6);

            for (int i = 0; i < 7; i++) {
                calendar.set(Calendar.HOUR_OF_DAY, 0);
                calendar.set(Calendar.MINUTE, 0);
                calendar.set(Calendar.SECOND, 0);
                calendar.set(Calendar.MILLISECOND, 0);
                long start = calendar.getTimeInMillis();

                calendar.set(Calendar.HOUR_OF_DAY, 23);
                calendar.set(Calendar.MINUTE, 59);
                calendar.set(Calendar.SECOND, 59);
                long end = calendar.getTimeInMillis();

                long timeMs = UsageStatsUtils.getUsageTime(context, packages, start, end);
                int minutes = (int) (timeMs / 1000 / 60);
                durations.add(minutes);

                calendar.add(Calendar.DAY_OF_YEAR, 1);
            }

            usageDurationData.postValue(durations);

        }).start();
    }

    public void refreshUsageStats() {
        loadUsageStats();
    }

    private long getSevenDaysAgoTimestamp() {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -6);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        return calendar.getTimeInMillis();
    }
}