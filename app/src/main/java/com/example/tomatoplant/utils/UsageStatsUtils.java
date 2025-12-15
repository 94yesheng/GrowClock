package com.example.tomatoplant.utils;

import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;

import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class UsageStatsUtils {

    /**
     * 获取指定应用集合在指定时间段内的总使用时长 (毫秒)
     */
    public static long getUsageTime(Context context, Set<String> packageNames, long startTime, long endTime) {
        if (packageNames == null || packageNames.isEmpty()) {
            return 0;
        }

        UsageStatsManager usm = (UsageStatsManager) context.getSystemService(Context.USAGE_STATS_SERVICE);

        // 查询指定时间段的使用情况
        // INTERVAL_DAILY 只是一个建议间隔，系统会返回这段时间内的数据
        List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime);

        if (stats == null || stats.isEmpty()) {
            return 0;
        }

        long totalTime = 0;

        // 遍历系统返回的所有应用数据
        for (UsageStats usage : stats) {
            // 如果这个应用在我们的“监控名单”里
            if (packageNames.contains(usage.getPackageName())) {
                totalTime += usage.getTotalTimeInForeground();
            }
        }

        return totalTime;
    }

    /**
     * 辅助方法：获取今天 0点 的时间戳
     */
    public static long getTodayStartTime() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }
}