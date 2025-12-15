package com.example.tomatoplant.ui;

import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.tomatoplant.R;
import com.example.tomatoplant.data.entity.PointLog;
import com.example.tomatoplant.utils.PermissionUtils;
import com.example.tomatoplant.viewmodel.StatsViewModel;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.LimitLine;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class StatsFragment extends Fragment {

    private StatsViewModel viewModel;

    // 两个图表控件
    private BarChart barChartPoints; // 积分图
    private BarChart barChartUsage;  // 时长图

    private TextView tvTotalPoints;
    private ImageView btnMonitorSettings;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_stats, container, false);

        // 1. 绑定控件
        barChartPoints = view.findViewById(R.id.barChartPoints); // 确保 XML 里 ID 改了
        barChartUsage = view.findViewById(R.id.barChartUsage);   // 确保 XML 里加了这个
        tvTotalPoints = view.findViewById(R.id.tv_total_points);
        btnMonitorSettings = view.findViewById(R.id.btn_monitor_settings);

        // 2. 初始化图表外观
        setupChartAppearance(barChartPoints);
        setupChartAppearance(barChartUsage);

        // 3. 点击事件：打开监控设置
        btnMonitorSettings.setOnClickListener(v -> {
            if (!PermissionUtils.hasUsageStatsPermission(getContext())) {
                new AlertDialog.Builder(getContext())
                        .setTitle("需要权限")
                        .setMessage("为了统计应用时长，请在设置中开启“使用情况访问”权限。")
                        .setPositiveButton("去开启", (dialog, which) -> PermissionUtils.requestUsageStatsPermission(getContext()))
                        .setNegativeButton("取消", null)
                        .show();
            } else {
                // 打开设置弹窗
                MonitorAppsBottomSheet sheet = new MonitorAppsBottomSheet();
                // 监听弹窗关闭，关闭时刷新数据
                sheet.show(getParentFragmentManager(), "MonitorAppsSheet");
            }
        });

        // 4. 绑定 ViewModel
        viewModel = new ViewModelProvider(this).get(StatsViewModel.class);

        // --- 观察积分数据 ---
        viewModel.getTotalPoints().observe(getViewLifecycleOwner(), points ->
                tvTotalPoints.setText(String.valueOf(points == null ? 0 : points)));

        viewModel.getWeeklyLogs().observe(getViewLifecycleOwner(), this::updatePointsChart);

        // --- 观察时长数据 ---
        viewModel.getUsageDurationData().observe(getViewLifecycleOwner(), durations -> {
            Integer limit = viewModel.getDailyLimit().getValue();
            if (limit == null) limit = 60; // 默认防空
            updateUsageChart(durations, limit);
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // 每次回到页面刷新时长数据 (因为用户可能刚用完APP回来)
        if (viewModel != null) viewModel.refreshUsageStats();
    }

    // --- 图表通用样式设置 ---
    private void setupChartAppearance(BarChart chart) {
        if (chart == null) return;
        chart.getDescription().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.getLegend().setEnabled(false);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(Color.DKGRAY);

        chart.getAxisRight().setEnabled(false);
        chart.getAxisLeft().setGridColor(Color.LTGRAY);
        chart.getAxisLeft().setAxisMinimum(0f);
    }

    // --- 逻辑1：绘制积分图表 (绿色) ---
    private void updatePointsChart(List<PointLog> logs) {
        if (barChartPoints == null) return;
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();

        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -6);
        SimpleDateFormat sdf = new SimpleDateFormat("MM-dd", Locale.getDefault());

        for (int i = 0; i < 7; i++) {
            // 计算当天的积分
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
        dataSet.setColor(Color.parseColor("#00796B")); // 绿色
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(10f);

        BarData barData = new BarData(dataSet);
        barChartPoints.setData(barData);
        barChartPoints.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        barChartPoints.invalidate();
    }

    // --- 逻辑2：绘制时长图表 (红/灰 + 限额线) ---
    private void updateUsageChart(List<Integer> durations, int limit) {
        if (barChartUsage == null || durations == null) return;

        List<BarEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        List<String> labels = new ArrayList<>();

        // 生成日期标签
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -6);
        SimpleDateFormat sdf = new SimpleDateFormat("MM-dd", Locale.getDefault());

        for (int i = 0; i < durations.size(); i++) {
            int minutes = durations.get(i);
            entries.add(new BarEntry(i, minutes));
            labels.add(sdf.format(calendar.getTime())); // 添加日期标签
            calendar.add(Calendar.DAY_OF_YEAR, 1);

            // 核心逻辑：超时变红，合规变灰
            if (minutes > limit) {
                colors.add(Color.parseColor("#E53935")); // 红色
            } else {
                colors.add(Color.LTGRAY); // 灰色
            }
        }

        BarDataSet dataSet = new BarDataSet(entries, "使用时长");
        dataSet.setColors(colors); // 应用颜色列表
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(10f);

        BarData barData = new BarData(dataSet);
        barChartUsage.setData(barData);
        barChartUsage.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));

        // 画一条橙色的“限额线”
        barChartUsage.getAxisLeft().removeAllLimitLines();
        LimitLine limitLine = new LimitLine(limit, "限额: " + limit + "m");
        limitLine.setLineWidth(2f);
        limitLine.setLineColor(Color.parseColor("#FF9800"));
        limitLine.setTextColor(Color.parseColor("#FF9800"));
        limitLine.setTextSize(12f);
        barChartUsage.getAxisLeft().addLimitLine(limitLine);

        barChartUsage.invalidate(); // 刷新
        barChartUsage.animateY(1000);
    }

    // 辅助：获取某天开始/结束时间戳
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
}