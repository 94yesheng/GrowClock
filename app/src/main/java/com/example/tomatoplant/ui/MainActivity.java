package com.example.tomatoplant.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.TransitionDrawable;
import android.os.Build;
import android.os.Bundle;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.widget.ViewPager2;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.example.tomatoplant.R;
import com.example.tomatoplant.service.DailySettlementWorker;
import com.example.tomatoplant.service.ReminderWorker;
import com.example.tomatoplant.viewmodel.GardenViewModel;

import java.util.Calendar;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private GardenViewModel sharedViewModel;
    private ViewPager2 viewPager;
    private ImageView ivGlobalBackground; // 专门用于显示背景的 ImageView

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 1. 获取背景 ImageView (在 layout 中设置了 centerCrop 以防止拉伸)
        ivGlobalBackground = findViewById(R.id.iv_global_background);

        // 2. 设置 ViewPager
        viewPager = findViewById(R.id.viewPager);
        MainPagerAdapter adapter = new MainPagerAdapter(this);
        viewPager.setAdapter(adapter);
        viewPager.setCurrentItem(1, false); // 默认选中中间的花园页

        // 3. 获取 ViewModel 并观察主题
        sharedViewModel = new ViewModelProvider(this).get(GardenViewModel.class);
        sharedViewModel.getCurrentPlantType().observe(this, this::applyThemeBackground);

        // 4. 权限申请 (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        // 5. 调度后台任务
        scheduleDailyReminder();
        scheduleDailySettlement();
    }

    /**
     * 切换背景图片
     * 直接设置给 ImageView，依靠 XML 中的 scaleType="centerCrop" 保证图片比例正常
     */
    private void applyThemeBackground(String type) {
        int targetResId = "daisy".equals(type) ? R.drawable.flower_background : R.drawable.tomato_background;

        // 1. 获取目标图片
        Drawable nextDrawable = ContextCompat.getDrawable(this, targetResId);

        // 2. 获取当前正在显示的图片作为动画起点
        Drawable currentDrawable = ivGlobalBackground.getDrawable();

        // 如果当前没有图片，直接设置，不走动画
        if (currentDrawable == null) {
            ivGlobalBackground.setImageResource(targetResId);
            return;
        }

        // ★★★ 防止 TransitionDrawable 无限嵌套 ★★★
        // 如果用户点击很快，上一次动画还没结束，currentDrawable 本身就是一个 TransitionDrawable。
        // 我们需要从它里面提取出“最后一帧”作为新的起点，否则图层会越叠越多导致崩溃。
        if (currentDrawable instanceof TransitionDrawable) {
            TransitionDrawable oldTransition = (TransitionDrawable) currentDrawable;
            // 取出图层1 (即上一次动画的目标图)
            currentDrawable = oldTransition.getDrawable(1);
        }

        // 3. 创建过渡层：[旧图, 新图]
        TransitionDrawable transitionDrawable = new TransitionDrawable(new Drawable[]{
                currentDrawable,
                nextDrawable
        });

        // 4. 开启 CrossFade (让旧图渐隐的同时新图渐显，视觉更柔和)
        transitionDrawable.setCrossFadeEnabled(true);

        // 5. 设置给 ImageView 并开始播放
        ivGlobalBackground.setImageDrawable(transitionDrawable);
        transitionDrawable.startTransition(500); // 500毫秒动画时长
    }

    private void scheduleDailyReminder() {
        Calendar currentDate = Calendar.getInstance();
        Calendar dueDate = Calendar.getInstance();
        dueDate.set(Calendar.HOUR_OF_DAY, 21);
        dueDate.set(Calendar.MINUTE, 0);
        dueDate.set(Calendar.SECOND, 0);
        if (dueDate.before(currentDate)) dueDate.add(Calendar.HOUR_OF_DAY, 24);
        long timeDiff = dueDate.getTimeInMillis() - currentDate.getTimeInMillis();
        PeriodicWorkRequest reminderRequest = new PeriodicWorkRequest.Builder(ReminderWorker.class, 24, TimeUnit.HOURS)
                .setInitialDelay(timeDiff, TimeUnit.MILLISECONDS).addTag("daily_reminder").build();
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("daily_reminder", ExistingPeriodicWorkPolicy.KEEP, reminderRequest);
    }

    private void scheduleDailySettlement() {
        Calendar currentDate = Calendar.getInstance();
        Calendar dueDate = Calendar.getInstance();
        dueDate.set(Calendar.HOUR_OF_DAY, 0);
        dueDate.set(Calendar.MINUTE, 30);
        dueDate.set(Calendar.SECOND, 0);
        if (dueDate.before(currentDate)) dueDate.add(Calendar.DAY_OF_YEAR, 1);
        long timeDiff = dueDate.getTimeInMillis() - currentDate.getTimeInMillis();
        PeriodicWorkRequest settlementRequest = new PeriodicWorkRequest.Builder(DailySettlementWorker.class, 24, TimeUnit.HOURS)
                .setInitialDelay(timeDiff, TimeUnit.MILLISECONDS).addTag("daily_settlement").build();
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("daily_settlement", ExistingPeriodicWorkPolicy.KEEP, settlementRequest);
    }
}