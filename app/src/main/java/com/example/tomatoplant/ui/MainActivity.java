package com.example.tomatoplant.ui;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;
import com.example.tomatoplant.R;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 1. 找到 ViewPager
        ViewPager2 viewPager = findViewById(R.id.viewPager);

        // 2. 设置适配器
        MainPagerAdapter adapter = new MainPagerAdapter(this);
        viewPager.setAdapter(adapter);

        // 3. 关键点：设置默认显示中间那一页 (索引为 1)
        // 0=Task, 1=Garden, 2=Stats
        viewPager.setCurrentItem(1, false); // false 表示不要滑动动画，直接跳过去

        // 1. 申请通知权限 (Android 13+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        // 2. 调度每日任务
        java.util.Calendar currentDate = java.util.Calendar.getInstance();
        java.util.Calendar dueDate = java.util.Calendar.getInstance();

        // 设置为晚上 21:00
        dueDate.set(java.util.Calendar.HOUR_OF_DAY, 21);
        dueDate.set(java.util.Calendar.MINUTE, 0);
        dueDate.set(java.util.Calendar.SECOND, 0);

        if (dueDate.before(currentDate)) {
            dueDate.add(java.util.Calendar.HOUR_OF_DAY, 24); // 如果过了今天21点，就定明天
        }

        long timeDiff = dueDate.getTimeInMillis() - currentDate.getTimeInMillis();

        // 创建周期性任务
        androidx.work.PeriodicWorkRequest reminderRequest = new androidx.work.PeriodicWorkRequest.Builder(
                com.example.tomatoplant.service.ReminderWorker.class,
                24, java.util.concurrent.TimeUnit.HOURS)
                .setInitialDelay(timeDiff, java.util.concurrent.TimeUnit.MILLISECONDS)
                .addTag("daily_reminder")
                .build();

        // 提交任务
        androidx.work.WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "daily_reminder",
                androidx.work.ExistingPeriodicWorkPolicy.KEEP, // 如果已有任务，保持不变
                reminderRequest
        );

    }
}