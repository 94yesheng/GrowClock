package com.example.tomatoplant.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.viewpager2.widget.ViewPager2;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.example.tomatoplant.R;
import com.example.tomatoplant.service.DailySettlementWorker;
import com.example.tomatoplant.service.ReminderWorker;

import java.util.Calendar;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 1. 找到 ViewPager 并设置适配器
        ViewPager2 viewPager = findViewById(R.id.viewPager);
        MainPagerAdapter adapter = new MainPagerAdapter(this);
        viewPager.setAdapter(adapter);

        // 设置默认显示中间那一页 (GardenFragment)
        // 0=Task, 1=Garden, 2=Stats
        viewPager.setCurrentItem(1, false);

        // 2. 申请通知权限 (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        // 3. 启动后台定时任务
        scheduleDailyReminder();   // 任务1：每日 21:00 提醒
        scheduleDailySettlement(); // 任务2：每日 00:30 结算积分

    }

    /**
     * 调度每日提醒任务 (每天 21:00)
     */
    private void scheduleDailyReminder() {
        Calendar currentDate = Calendar.getInstance();
        Calendar dueDate = Calendar.getInstance();

        // 设置为晚上 21:00:00
        dueDate.set(Calendar.HOUR_OF_DAY, 21);
        dueDate.set(Calendar.MINUTE, 0);
        dueDate.set(Calendar.SECOND, 0);

        // 如果当前时间已经过了今晚 21点，就定在明晚 21点
        if (dueDate.before(currentDate)) {
            dueDate.add(Calendar.HOUR_OF_DAY, 24);
        }

        long timeDiff = dueDate.getTimeInMillis() - currentDate.getTimeInMillis();

        // 创建周期性任务 (24小时一次)
        PeriodicWorkRequest reminderRequest = new PeriodicWorkRequest.Builder(
                ReminderWorker.class,
                24, TimeUnit.HOURS)
                .setInitialDelay(timeDiff, TimeUnit.MILLISECONDS)
                .addTag("daily_reminder")
                .build();

        // 提交任务
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "daily_reminder",
                ExistingPeriodicWorkPolicy.KEEP, // 如果已有任务，保持不变
                reminderRequest
        );
    }

    /**
     * 调度每日结算任务 (每天凌晨 00:30)
     * 用来结算昨天的应用使用时长
     */
    private void scheduleDailySettlement() {
        Calendar currentDate = Calendar.getInstance();
        Calendar dueDate = Calendar.getInstance();

        // 设置为凌晨 00:30:00
        dueDate.set(Calendar.HOUR_OF_DAY, 0);
        dueDate.set(Calendar.MINUTE, 30);
        dueDate.set(Calendar.SECOND, 0);

        // 逻辑：必须是未来的时间。
        // 如果现在是 00:10，那 dueDate(00:30) 是还没发生的，可以直接用。
        // 如果现在是 10:00，那 dueDate(00:30) 已经是过去式了，必须加一天（明天凌晨）。
        if (dueDate.before(currentDate)) {
            dueDate.add(Calendar.DAY_OF_YEAR, 1);
        }

        long timeDiff = dueDate.getTimeInMillis() - currentDate.getTimeInMillis();

        PeriodicWorkRequest settlementRequest = new PeriodicWorkRequest.Builder(
                DailySettlementWorker.class,
                24, TimeUnit.HOURS)
                .setInitialDelay(timeDiff, TimeUnit.MILLISECONDS)
                .addTag("daily_settlement")
                .build();

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "daily_settlement",
                ExistingPeriodicWorkPolicy.KEEP,
                settlementRequest
        );
    }
}