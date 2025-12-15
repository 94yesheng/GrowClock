package com.example.tomatoplant.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.tomatoplant.data.database.AppDatabase;
import com.example.tomatoplant.data.entity.PointLog;

import java.util.Calendar;
import java.util.List;

public class StatsViewModel extends AndroidViewModel {

    private final LiveData<List<PointLog>> weeklyLogs;
    private final LiveData<Integer> totalPoints;

    public StatsViewModel(@NonNull Application application) {
        super(application);
        AppDatabase db = AppDatabase.getDatabase(application);

        // 1. 获取总分 (用于显示大数字)
        totalPoints = db.pointLogDao().getTotalPoints();

        // 2. 获取最近 7 天的记录
        long sevenDaysAgo = getSevenDaysAgoTimestamp();
        weeklyLogs = db.pointLogDao().getLogsSince(sevenDaysAgo);
    }

    public LiveData<List<PointLog>> getWeeklyLogs() { return weeklyLogs; }
    public LiveData<Integer> getTotalPoints() { return totalPoints; }

    // 辅助方法：计算7天前零点的时间戳
    private long getSevenDaysAgoTimestamp() {
        Calendar calendar = Calendar.getInstance();
        // 把时间拨回 6 天前 (加上今天一共 7 天)
        calendar.add(Calendar.DAY_OF_YEAR, -6);
        // 把时分秒清零，从当天的 00:00:00 开始算
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }
}