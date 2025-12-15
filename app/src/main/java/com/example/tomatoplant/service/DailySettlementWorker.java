package com.example.tomatoplant.service;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.tomatoplant.R;
import com.example.tomatoplant.data.database.AppDatabase;
import com.example.tomatoplant.data.entity.PointLog;
import com.example.tomatoplant.utils.UsageStatsUtils;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

public class DailySettlementWorker extends Worker {

    private static final String PREFS_NAME = "MonitorPrefs";
    private static final String KEY_LAST_SETTLED_DATE = "last_settled_date";

    public DailySettlementWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        // 1. 确定我们要结算的是哪一天 (通常是结算“昨天”的数据)
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -1); // 拨回昨天

        // 获取昨天的日期字符串作为Key (例如 "2023-12-14")，防止重复结算
        String yesterdayStr = String.format("%d-%d-%d",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH));

        // 检查是否已经结算过了
        String lastSettled = prefs.getString(KEY_LAST_SETTLED_DATE, "");
        if (yesterdayStr.equals(lastSettled)) {
            return Result.success(); // 昨天已经算过了，不用再算了
        }

        // 2. 获取昨天的限额和监控名单
        int limit = prefs.getInt("daily_limit_minutes", 60);
        Set<String> packages = prefs.getStringSet("selected_packages", new HashSet<>());

        if (packages.isEmpty()) return Result.success();

        // 3. 计算昨天的使用时长
        calendar.set(Calendar.HOUR_OF_DAY, 0); calendar.set(Calendar.MINUTE, 0); calendar.set(Calendar.SECOND, 0);
        long start = calendar.getTimeInMillis();
        calendar.set(Calendar.HOUR_OF_DAY, 23); calendar.set(Calendar.MINUTE, 59); calendar.set(Calendar.SECOND, 59);
        long end = calendar.getTimeInMillis();

        long timeMs = UsageStatsUtils.getUsageTime(context, packages, start, end);
        int actualMinutes = (int) (timeMs / 1000 / 60);

        // 4. 核心逻辑：计算积分奖罚
        // 设定比例：每 1 分钟 = 1 积分 (你可以自己调整这个比例)
        int pointChange = 0;
        String reason = "";

        if (actualMinutes > limit) {
            // 超时：扣分
            int overtime = actualMinutes - limit;
            pointChange = -overtime; // 扣除超出的分钟数
            reason = "自律挑战失败：超时 " + overtime + " 分钟";
        } else {
            // 达标：加分
            int savedTime = limit - actualMinutes;
            // 哪怕只省了1分钟也给分，或者你可以设置 savedTime > 10 才给分
            pointChange = savedTime;
            reason = "自律挑战成功：节省 " + savedTime + " 分钟";
        }

        // 5. 写入数据库
        if (pointChange != 0) {
            AppDatabase db = AppDatabase.getDatabase(context);
            // 插入积分记录
            db.pointLogDao().insert(new PointLog(pointChange, System.currentTimeMillis(), reason));

            // 发送通知告诉用户
            sendNotification(context, pointChange, actualMinutes, limit);
        }

        // 6. 标记昨天已结算
        prefs.edit().putString(KEY_LAST_SETTLED_DATE, yesterdayStr).apply();

        return Result.success();
    }

    private void sendNotification(Context context, int points, int actual, int limit) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = "settlement_channel";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "每日结算", NotificationManager.IMPORTANCE_HIGH);
            manager.createNotificationChannel(channel);
        }

        String title = points > 0 ? "🎉 昨日挑战成功！" : "⚠️ 昨日挑战失败";
        String content = "使用 " + actual + "分钟 (限额" + limit + ")，积分 " + (points > 0 ? "+" : "") + points;

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(content)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        manager.notify(2, builder.build());
    }
}