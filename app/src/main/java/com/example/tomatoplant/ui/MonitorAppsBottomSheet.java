package com.example.tomatoplant.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tomatoplant.R;
import com.example.tomatoplant.data.entity.AppInfo;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MonitorAppsBottomSheet extends BottomSheetDialogFragment {

    private RecyclerView rvAppList;
    private AppListAdapter adapter;
    private List<AppInfo> appList = new ArrayList<>();

    private SeekBar seekTimeLimit;
    private TextView tvLimitPreview;
    private Button btnSave;

    // 用于保存数据的 SharedPreferences 文件名
    private static final String PREF_NAME = "MonitorPrefs";
    private static final String KEY_SELECTED_PACKAGES = "selected_packages";
    private static final String KEY_TIME_LIMIT = "daily_limit_minutes";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_monitor_apps, container, false);

        initViews(view);
        loadSavedSettings(); // 先加载之前的设定（比如之前的限额）
        loadInstalledApps(); // 扫描手机里的应用

        return view;
    }

    private void initViews(View view) {
        tvLimitPreview = view.findViewById(R.id.tv_limit_preview);
        seekTimeLimit = view.findViewById(R.id.seek_time_limit);
        rvAppList = view.findViewById(R.id.rv_app_list);
        btnSave = view.findViewById(R.id.btn_save_settings);

        // 初始化 RecyclerView
        rvAppList.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new AppListAdapter(appList);
        rvAppList.setAdapter(adapter);

        // SeekBar 拖动监听
        seekTimeLimit.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvLimitPreview.setText("每日总限额：" + progress + " 分钟");
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // 保存按钮点击事件
        btnSave.setOnClickListener(v -> saveSettings());
    }

    // 1. 读取保存的设置 (回显)
    private void loadSavedSettings() {
        SharedPreferences prefs = requireContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        int savedLimit = prefs.getInt(KEY_TIME_LIMIT, 60); // 默认 60 分钟

        seekTimeLimit.setProgress(savedLimit);
        tvLimitPreview.setText("每日总限额：" + savedLimit + " 分钟");
    }

    // 2. 扫描已安装的应用 (耗时操作，要在子线程做)
    private void loadInstalledApps() {
        new Thread(() -> {
            PackageManager pm = requireContext().getPackageManager();
            List<ApplicationInfo> installedApplications = pm.getInstalledApplications(PackageManager.GET_META_DATA);

            // 获取之前保存的“已勾选名单”
            SharedPreferences prefs = requireContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            Set<String> selectedPackages = prefs.getStringSet(KEY_SELECTED_PACKAGES, new HashSet<>());

            List<AppInfo> temp = new ArrayList<>();

            for (ApplicationInfo appInfo : installedApplications) {
                // 过滤规则：只显示有启动图标的应用 (剔除系统后台服务)
                // 或者是用户安装的第三方应用
                if (pm.getLaunchIntentForPackage(appInfo.packageName) != null) {

                    AppInfo app = new AppInfo(
                            appInfo.loadLabel(pm).toString(),
                            appInfo.packageName,
                            appInfo.loadIcon(pm)
                    );

                    // 如果这个包名在之前的名单里，就设为勾选状态
                    if (selectedPackages.contains(app.getPackageName())) {
                        app.setSelected(true);
                    }

                    // 把自己的APP排除掉 (防止把自己禁了)
                    if (!app.getPackageName().equals(requireContext().getPackageName())) {
                        temp.add(app);
                    }
                }
            }

            // 按名字排序，方便找
            Collections.sort(temp, (o1, o2) -> o1.getAppName().compareTo(o2.getAppName()));

            // 切回主线程更新 UI
            new Handler(Looper.getMainLooper()).post(() -> {
                appList.clear();
                appList.addAll(temp);
                adapter.notifyDataSetChanged();
            });

        }).start();
    }

    // 3. 保存逻辑
    private void saveSettings() {
        SharedPreferences prefs = requireContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        // 保存时长
        editor.putInt(KEY_TIME_LIMIT, seekTimeLimit.getProgress());

        // 保存勾选的应用包名
        Set<String> selectedPackages = new HashSet<>();
        for (AppInfo app : appList) {
            if (app.isSelected()) {
                selectedPackages.add(app.getPackageName());
            }
        }
        editor.putStringSet(KEY_SELECTED_PACKAGES, selectedPackages);

        editor.apply(); // 提交保存

        Toast.makeText(getContext(), "设置已保存！开始监测...", Toast.LENGTH_SHORT).show();
        dismiss(); // 关闭弹窗
    }
}