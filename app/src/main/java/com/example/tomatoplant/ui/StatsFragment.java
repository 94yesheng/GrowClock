package com.example.tomatoplant.ui;

import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.tomatoplant.R;
import com.example.tomatoplant.data.entity.PointLog;
import com.example.tomatoplant.utils.PermissionUtils;
import com.example.tomatoplant.viewmodel.GardenViewModel;
import com.example.tomatoplant.viewmodel.StatsViewModel;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.LimitLine;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class StatsFragment extends Fragment {

    private StatsViewModel statsViewModel;
    private GardenViewModel gardenViewModel; // 共享 VM

    private BarChart barChartPoints;
    private BarChart barChartUsage;
    private TextView tvTotalPoints;
    private TextView tvHeader;
    private ImageView btnMonitorSettings;
    private MaterialCardView cardTotalPoints;

    private int currentThemePrimaryColor = Color.parseColor("#00796B"); // 默认

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_stats, container, false);

        initViews(view);
        setupChartAppearance(barChartPoints);
        setupChartAppearance(barChartUsage);

        statsViewModel = new ViewModelProvider(this).get(StatsViewModel.class);
        gardenViewModel = new ViewModelProvider(requireActivity()).get(GardenViewModel.class);

        // 1. 观察主题 -> 更新颜色变量 & 刷新图表
        gardenViewModel.getCurrentPlantType().observe(getViewLifecycleOwner(), this::applyTheme);

        // 2. 观察数据 -> 刷新图表
        statsViewModel.getTotalPoints().observe(getViewLifecycleOwner(), points ->
                tvTotalPoints.setText(String.valueOf(points == null ? 0 : points)));

        statsViewModel.getWeeklyLogs().observe(getViewLifecycleOwner(), logs ->
                updatePointsChart(logs)); // 每次数据变动都重新画

        statsViewModel.getUsageDurationData().observe(getViewLifecycleOwner(), durations -> {
            Integer limit = statsViewModel.getDailyLimit().getValue();
            if (limit == null) limit = 60;
            updateUsageChart(durations, limit);
        });

        setupListeners();
        return view;
    }

    private void initViews(View view) {
        barChartPoints = view.findViewById(R.id.barChartPoints);
        barChartUsage = view.findViewById(R.id.barChartUsage);
        tvTotalPoints = view.findViewById(R.id.tv_total_points);
        tvHeader = view.findViewById(R.id.tv_stats_header);
        btnMonitorSettings = view.findViewById(R.id.btn_monitor_settings);
        cardTotalPoints = view.findViewById(R.id.card_total_points);
    }

    private void applyTheme(String type) {
        int colorResId;
        int secondaryColorResId; // 新增

        if ("daisy".equals(type)) {
            colorResId = R.color.theme_daisy_primary;
            secondaryColorResId = R.color.theme_daisy_secondary;
            // 雏菊主题：标题文字用绿色，显得更精神
            tvHeader.setTextColor(ContextCompat.getColor(requireContext(), R.color.tomato_seed));
        } else {
            colorResId = R.color.theme_tomato_primary;
            secondaryColorResId = R.color.theme_tomato_secondary;
            tvHeader.setTextColor(ContextCompat.getColor(requireContext(), R.color.theme_tomato_primary));
        }

        currentThemePrimaryColor = ContextCompat.getColor(requireContext(), colorResId);
        // 获取辅色，用于点缀 (比如限额线)
        int secondaryColor = ContextCompat.getColor(requireContext(), secondaryColorResId);

        // 卡片颜色
        cardTotalPoints.setCardBackgroundColor(currentThemePrimaryColor);
        btnMonitorSettings.setColorFilter(secondaryColor); // 设置按钮用辅色 (绿)

        // 刷新图表... (原有逻辑)
        updatePointsChart(statsViewModel.getWeeklyLogs().getValue());

        Integer limit = statsViewModel.getDailyLimit().getValue();
        if (limit == null) limit = 60;
        updateUsageChart(statsViewModel.getUsageDurationData().getValue(), limit);

        // 注意：你需要修改 updateUsageChart 方法，把 LimitLine 的颜色改成 secondaryColor
        // 这一步比较简单，你可以在类里加一个 currentThemeSecondaryColor 变量来存这个颜色
    }

    // --- 图表绘制 (引入 currentThemePrimaryColor) ---
    private void updatePointsChart(List<PointLog> logs) {
        if (barChartPoints == null) return;
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -6);
        SimpleDateFormat sdf = new SimpleDateFormat("MM-dd", Locale.getDefault());

        for (int i = 0; i < 7; i++) {
            long start = getStartOfDay(calendar);
            long end = getEndOfDay(calendar);
            int dayPoints = 0;
            if (logs != null) {
                for (PointLog log : logs) {
                    if (log.getTimestamp() >= start && log.getTimestamp() <= end) {
                        dayPoints += log.getPoints();
                    }
                }
            }
            entries.add(new BarEntry(i, dayPoints));
            labels.add(sdf.format(calendar.getTime()));
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        BarDataSet dataSet = new BarDataSet(entries, "每日积分");
        // ★★★ 使用动态主题色 ★★★
        dataSet.setColor(currentThemePrimaryColor);
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(10f);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.5f); // 柱子细一点更现代
        barChartPoints.setData(barData);
        barChartPoints.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        barChartPoints.invalidate(); // 刷新
    }

    private void updateUsageChart(List<Integer> durations, int limit) {
        if (barChartUsage == null || durations == null) return;
        List<BarEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -6);
        SimpleDateFormat sdf = new SimpleDateFormat("MM-dd", Locale.getDefault());

        for (int i = 0; i < durations.size(); i++) {
            int minutes = durations.get(i);
            entries.add(new BarEntry(i, minutes));
            labels.add(sdf.format(calendar.getTime()));
            calendar.add(Calendar.DAY_OF_YEAR, 1);

            if (minutes > limit) {
                colors.add(Color.parseColor("#E53935")); // 超时红
            } else {
                colors.add(Color.LTGRAY); // 正常灰
            }
        }

        BarDataSet dataSet = new BarDataSet(entries, "使用时长");
        dataSet.setColors(colors);
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(10f);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.5f);
        barChartUsage.setData(barData);
        barChartUsage.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));

        barChartUsage.getAxisLeft().removeAllLimitLines();
        LimitLine limitLine = new LimitLine(limit, "限额: " + limit + "m");
        limitLine.setLineWidth(1f);
        limitLine.enableDashedLine(10f, 10f, 0f); // 虚线更优雅
        limitLine.setLineColor(currentThemePrimaryColor); // 限额线也跟随主题色
        limitLine.setTextColor(currentThemePrimaryColor);
        limitLine.setTextSize(10f);
        barChartUsage.getAxisLeft().addLimitLine(limitLine);

        barChartUsage.invalidate();
    }

    private void setupChartAppearance(BarChart chart) {
        if (chart == null) return;
        chart.getDescription().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.getLegend().setEnabled(false);
        chart.setTouchEnabled(false); // 静态展示，禁止缩放

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(Color.parseColor("#999999"));
        xAxis.setDrawAxisLine(false);

        chart.getAxisRight().setEnabled(false);
        chart.getAxisLeft().setGridColor(Color.parseColor("#EEEEEE"));
        chart.getAxisLeft().setAxisMinimum(0f);
        chart.getAxisLeft().setTextColor(Color.parseColor("#999999"));
        chart.getAxisLeft().setDrawAxisLine(false);
    }

    private void setupListeners() {
        btnMonitorSettings.setOnClickListener(v -> {
            if (!PermissionUtils.hasUsageStatsPermission(getContext())) {
                new AlertDialog.Builder(getContext())
                        .setTitle("需要权限")
                        .setMessage("为了统计应用时长，请在设置中开启“使用情况访问”权限。")
                        .setPositiveButton("去开启", (dialog, which) -> PermissionUtils.requestUsageStatsPermission(getContext()))
                        .setNegativeButton("取消", null).show();
            } else {
                new MonitorAppsBottomSheet().show(getParentFragmentManager(), "MonitorAppsSheet");
            }
        });
    }

    private long getStartOfDay(Calendar cal) {
        Calendar c = (Calendar) cal.clone();
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0);
        return c.getTimeInMillis();
    }
    private long getEndOfDay(Calendar cal) {
        Calendar c = (Calendar) cal.clone();
        c.set(Calendar.HOUR_OF_DAY, 23); c.set(Calendar.MINUTE, 59); c.set(Calendar.SECOND, 59);
        return c.getTimeInMillis();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (statsViewModel != null) statsViewModel.refreshUsageStats();
    }
}