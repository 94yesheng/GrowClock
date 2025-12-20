package com.example.tomatoplant.service;
import android.Manifest;
import android.content.pm.PackageManager;
import androidx.core.content.ContextCompat;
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
import com.example.tomatoplant.data.dao.TaskDao; // 新增导入
import com.example.tomatoplant.data.database.AppDatabase;
import com.example.tomatoplant.data.entity.PointLog;
import com.example.tomatoplant.data.entity.Task; // 新增导入
import com.example.tomatoplant.utils.UsageStatsUtils;

import java.util.ArrayList; // 新增导入
import java.util.Calendar;
import java.util.HashSet;
import java.util.List; // 新增导入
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

        // --- 第一部分：每日积分结算逻辑 (保持不变) ---

        // 1. 确定结算日期 (昨天)
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -1);

        String yesterdayStr = String.format("%d-%d-%d",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH));

        String lastSettled = prefs.getString(KEY_LAST_SETTLED_DATE, "");
        if (yesterdayStr.equals(lastSettled)) {
            // 如果昨天已经结算过了，我们仍然要检查一下是否需要“重置今天的任务”
            // 但为了防止重复重置(虽然重置为false多次没关系)，通常放在一起执行是安全的
            // 只要 Worker 是每天运行一次，这里直接返回 success 也没大问题。
            // 但为了保险起见，建议把 "resetRecurringTasks" 放在这里之前，或者依赖昨天的结算标记。
            // 既然逻辑是 "每天凌晨刷新"，那么只要结算逻辑跑了，顺便刷新任务即可。
            return Result.success();
        }

        // 2. 获取数据 & 3. 计算时长 & 4. 奖罚计算 (代码保持不变...)
        int limit = prefs.getInt("daily_limit_minutes", 60);
        Set<String> packages = prefs.getStringSet("selected_packages", new HashSet<>());

        // 如果没有监控包，我们跳过积分结算，但不能跳过任务重置！
        // 所以我微调了这里的逻辑结构
        if (!packages.isEmpty()) {
            calendar.set(Calendar.HOUR_OF_DAY, 0); calendar.set(Calendar.MINUTE, 0); calendar.set(Calendar.SECOND, 0);
            long start = calendar.getTimeInMillis();
            calendar.set(Calendar.HOUR_OF_DAY, 23); calendar.set(Calendar.MINUTE, 59); calendar.set(Calendar.SECOND, 59);
            long end = calendar.getTimeInMillis();

            long timeMs = UsageStatsUtils.getUsageTime(context, packages, start, end);
            int actualMinutes = (int) (timeMs / 1000 / 60);

            int pointChange = 0;
            String reason = "";

            if (actualMinutes > limit) {
                int overtime = actualMinutes - limit;
                pointChange = -overtime;
                reason = "自律挑战失败：超时 " + overtime + " 分钟";
            } else {
                int savedTime = limit - actualMinutes;
                pointChange = savedTime;
                reason = "自律挑战成功：节省 " + savedTime + " 分钟";
            }

            if (pointChange != 0) {
                AppDatabase db = AppDatabase.getDatabase(context);
                db.pointLogDao().insert(new PointLog(pointChange, System.currentTimeMillis(), reason));
                sendNotification(context, pointChange, actualMinutes, limit);
            }
        }

        // 标记昨天已结算
        prefs.edit().putString(KEY_LAST_SETTLED_DATE, yesterdayStr).apply();

        // --- 第二部分：刷新待办事项状态 (新增逻辑) ---
        // 这一步在积分结算完成后立即执行
        resetRecurringTasks(context);

        return Result.success();
    }

    /**
     * 检查并重置循环任务的状态
     */
    private void resetRecurringTasks(Context context) {
        TaskDao taskDao = AppDatabase.getDatabase(context).taskDao();

        // 1. 找出所有“已完成”的任务
        List<Task> completedTasks = taskDao.getCompletedTasksSync();
        List<Task> tasksToUpdate = new ArrayList<>();

        // 2. 获取“今天”是星期几 (注意：Worker 运行的时候已经是“今天”了)
        Calendar today = Calendar.getInstance();
        int dayOfWeek = today.get(Calendar.DAY_OF_WEEK);
        // Calendar.MONDAY = 2, Calendar.FRIDAY = 6
        boolean isWorkday = (dayOfWeek >= Calendar.MONDAY && dayOfWeek <= Calendar.FRIDAY);

        for (Task task : completedTasks) {
            boolean needReset = false;

            // 0 = 单次 (不重置)
            // 1 = 每日 (每天都重置)
            // 2 = 工作日 (只在周一到周五重置)

            if (task.getFrequencyType() == 1) {
                // 每日任务：只要完成了，第二天(也就是现在)肯定要重置
                needReset = true;
            } else if (task.getFrequencyType() == 2) {
                // 工作日任务：如果今天是工作日，就重置
                // 逻辑解释：
                // 如果是周六(非工作日)，任务保持“完成”状态，不刷新。
                // 如果是周一(工作日)，任务会被重置为“未完成”，用户可以重新做。
                if (isWorkday) {
                    needReset = true;
                }
            }

            if (needReset) {
                task.setCompleted(false); // 重置为未完成
                tasksToUpdate.add(task);
            }
        }

        // 3. 批量更新回数据库
        if (!tasksToUpdate.isEmpty()) {
            taskDao.updateTasks(tasksToUpdate);
        }
    }

    private void sendNotification(Context context, int points, int actual, int limit) {
        // 1. Android 13+ 必须检查权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                // 如果没有权限，直接放弃发送通知，避免崩溃
                // (注意：这里是后台线程，不能弹出请求权限的对话框)
                return;
            }
        }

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

        // 2. 发送通知
        manager.notify(2, builder.build());
    }
}