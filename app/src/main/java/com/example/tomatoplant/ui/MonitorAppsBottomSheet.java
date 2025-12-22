package com.example.tomatoplant.ui;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tomatoplant.R;
import com.example.tomatoplant.data.entity.AppInfo; // 引入我们的实体类
import com.example.tomatoplant.viewmodel.GardenViewModel;
import com.example.tomatoplant.viewmodel.StatsViewModel;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class MonitorAppsBottomSheet extends BottomSheetDialogFragment {

    private StatsViewModel viewModel;
    private AppListAdapter adapter;
    private TimePicker timePicker;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_monitor_apps, container, false);

        viewModel = new ViewModelProvider(requireActivity()).get(StatsViewModel.class);
        GardenViewModel gardenViewModel = new ViewModelProvider(requireActivity()).get(GardenViewModel.class);
        
        // 获取夜间模式状态
        Boolean isNightObj = gardenViewModel.getIsNightMode().getValue();
        boolean isNightMode = isNightObj != null && isNightObj;
        
        // 设置对话框背景和文字颜色
        int dialogBgColor = isNightMode ? 
            androidx.core.content.ContextCompat.getColor(requireContext(), R.color.night_primary_dark) :
            android.graphics.Color.parseColor("#FAFAFA");
        int textColor = isNightMode ?
            androidx.core.content.ContextCompat.getColor(requireContext(), R.color.night_text_grey) :
            android.graphics.Color.parseColor("#333333");
        
        android.graphics.drawable.GradientDrawable dayBg = new android.graphics.drawable.GradientDrawable();
        dayBg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        dayBg.setColor(dialogBgColor);
        dayBg.setCornerRadius(24 * getResources().getDisplayMetrics().density);
        
        if (isNightMode) {
            // 夜间模式：使用深灰色背景
            android.graphics.drawable.GradientDrawable nightBg = new android.graphics.drawable.GradientDrawable();
            nightBg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
            nightBg.setColor(dialogBgColor);
            nightBg.setCornerRadius(24 * getResources().getDisplayMetrics().density);
            view.setBackground(nightBg);
        } else {
            view.setBackground(dayBg);
        }

        // 设置标题文字颜色
        android.widget.TextView tvTitle = view.findViewById(R.id.tv_monitor_title);
        if (tvTitle != null) {
            tvTitle.setTextColor(textColor);
        }
        
        // 查找并设置说明文字颜色（设置每日允许使用的总时长和选择要加入限制名单）
        for (int i = 0; i < ((android.view.ViewGroup) view).getChildCount(); i++) {
            android.view.View child = ((android.view.ViewGroup) view).getChildAt(i);
            if (child instanceof android.widget.TextView && !child.equals(tvTitle)) {
                android.widget.TextView tv = (android.widget.TextView) child;
                String text = tv.getText().toString();
                if (text.contains("设置每日") || text.contains("选择要加入")) {
                    tv.setTextColor(isNightMode ? Color.parseColor("#BDBDBD") : Color.parseColor("#666666"));
                }
            }
        }

        // 1. 初始化 TimePicker
        timePicker = view.findViewById(R.id.tp_limit_time);
        timePicker.setIs24HourView(true);

        Integer currentLimit = viewModel.getDailyLimit().getValue();
        if (currentLimit == null) currentLimit = 60;

        int hour = currentLimit / 60;
        int minute = currentLimit % 60;

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            timePicker.setHour(hour);
            timePicker.setMinute(minute);
        } else {
            timePicker.setCurrentHour(hour);
            timePicker.setCurrentMinute(minute);
        }

        // 2. 初始化列表
        RecyclerView recyclerView = view.findViewById(R.id.rv_app_list);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        // ★★★ 核心修复：调用 loadInstalledApps 获取 List<AppInfo> ★★★
        List<AppInfo> appList = loadInstalledApps();
        adapter = new AppListAdapter(appList);

        // 恢复选中状态
        Set<String> monitored = viewModel.getMonitoredPackages().getValue();
        if (monitored != null) {
            adapter.setSelectedPackages(monitored);
        }

        recyclerView.setAdapter(adapter);

        // 3. 保存按钮
        Button btnSave = view.findViewById(R.id.btn_save_monitor);
        btnSave.setOnClickListener(v -> {
            int h, m;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                h = timePicker.getHour();
                m = timePicker.getMinute();
            } else {
                h = timePicker.getCurrentHour();
                m = timePicker.getCurrentMinute();
            }

            int totalMinutes = h * 60 + m;
            if (totalMinutes == 0) {
                Toast.makeText(getContext(), "限额不能为 0 分钟", Toast.LENGTH_SHORT).show();
                return;
            }

            viewModel.setDailyLimit(totalMinutes);
            viewModel.setMonitoredPackages(adapter.getSelectedPackages());

            Toast.makeText(getContext(), "设置已保存", Toast.LENGTH_SHORT).show();
            dismiss();
        });

        return view;
    }

    /**
     * 加载应用并转换为 List<AppInfo>
     */
    private List<AppInfo> loadInstalledApps() {
        PackageManager pm = requireContext().getPackageManager();
        List<ApplicationInfo> allApps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        List<AppInfo> userApps = new ArrayList<>();

        for (ApplicationInfo app : allApps) {
            boolean isSystemApp = (app.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            boolean isUpdatedSystemApp = (app.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;

            if (!isSystemApp || isUpdatedSystemApp) {
                if (!app.packageName.equals(requireContext().getPackageName())) {
                    // ★★★ 转换逻辑：将 System 的 ApplicationInfo 转为 我们的 AppInfo ★★★
                    String name = app.loadLabel(pm).toString();
                    String pkg = app.packageName;
                    Drawable icon = app.loadIcon(pm);

                    userApps.add(new AppInfo(name, pkg, icon));
                }
            }
        }

        // 按名称排序
        Collections.sort(userApps, (o1, o2) ->
                o1.getAppName().compareToIgnoreCase(o2.getAppName()));

        return userApps;
    }
}