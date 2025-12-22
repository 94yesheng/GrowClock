package com.example.tomatoplant.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.TransitionDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsetsController;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.splashscreen.SplashScreen;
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
    private ImageView ivGlobalBackground;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        // ================== 新增：激活启动页 ==================
        // 这一行必须写在 super.onCreate() 之前！
        SplashScreen.installSplashScreen(this);
        // ====================================================
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ivGlobalBackground = findViewById(R.id.iv_global_background);
        viewPager = findViewById(R.id.viewPager);
        viewPager.setAdapter(new MainPagerAdapter(this));
        viewPager.setCurrentItem(1, false);

        sharedViewModel = new ViewModelProvider(this).get(GardenViewModel.class);

        // --- 修改：联合观察植物类型和夜间模式 ---
        sharedViewModel.getCurrentPlantType().observe(this, type -> updateGlobalTheme());
        sharedViewModel.getIsNightMode().observe(this, isNight -> updateGlobalTheme());
        // ------------------------------------

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        scheduleDailyReminder();
        scheduleDailySettlement();

        // ================== 全屏沉浸式模式 ==================
        setImmersiveMode();
        // ====================================================
    }

    /**
     * 设置全屏沉浸式模式
     */
    private void setImmersiveMode() {
        View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        );
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            // 当窗口获得焦点时重新应用沉浸式模式
            setImmersiveMode();
        }
    }

    /**
     * 统一更新背景和状态栏
     */
    private void updateGlobalTheme() {
        String type = sharedViewModel.getCurrentPlantTypeStr();
        Boolean isNightObj = sharedViewModel.getIsNightMode().getValue();
        boolean isNight = isNightObj != null && isNightObj;

        // 1. 决定背景图
        int targetResId;
        if (isNight) {
            targetResId = R.drawable.night_bg; // 夜间背景
        } else {
            targetResId = "daisy".equals(type) ? R.drawable.flower_background : R.drawable.tomato_background;
        }

        applyBackgroundTransition(targetResId);
        updateStatusBar(isNight);
    }

    private void applyBackgroundTransition(int targetResId) {
        Drawable nextDrawable = ContextCompat.getDrawable(this, targetResId);
        Drawable currentDrawable = ivGlobalBackground.getDrawable();

        if (currentDrawable == null) {
            ivGlobalBackground.setImageResource(targetResId);
            return;
        }

        if (currentDrawable instanceof TransitionDrawable) {
            currentDrawable = ((TransitionDrawable) currentDrawable).getDrawable(1);
        }

        // 比较 resource id 有点困难，这里简单判断：如果已经是同一张图视觉上不会有大问题
        // 或者直接执行动画
        TransitionDrawable transitionDrawable = new TransitionDrawable(new Drawable[]{
                currentDrawable,
                nextDrawable
        });
        transitionDrawable.setCrossFadeEnabled(true);
        ivGlobalBackground.setImageDrawable(transitionDrawable);
        transitionDrawable.startTransition(500);
    }

    /**
     * 更新状态栏颜色 (黑字/白字)
     */
    /**
     * 更新状态栏颜色 (黑字/白字)
     */
    private void updateStatusBar(boolean isNight) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                // 修正：这里必须是 APPEARANCE_LIGHT_STATUS_BARS (注意最后的 S)
                int appearance = isNight ? 0 : WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS;
                controller.setSystemBarsAppearance(appearance, WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS);
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            View decor = getWindow().getDecorView();
            int flags = decor.getSystemUiVisibility();
            if (isNight) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR; // 清除标志，文字变白
            } else {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;  // 设置标志，文字变黑
            }
            decor.setSystemUiVisibility(flags);
        }
    }

    // ... scheduleDailyReminder 等保持不变 ...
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