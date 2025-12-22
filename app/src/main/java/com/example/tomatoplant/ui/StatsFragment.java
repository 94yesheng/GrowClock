package com.example.tomatoplant.ui;

import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.content.res.ColorStateList;
import android.view.animation.RotateAnimation;
import android.widget.ImageButton;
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
    private GardenViewModel gardenViewModel;

    private BarChart barChartPoints;
    private BarChart barChartUsage;
    private TextView tvTotalPoints;
    private TextView tvHeader;
    private TextView tvCumulativePointsLabel;
    private ImageButton btnMonitorSettings;
    private MaterialCardView cardTotalPoints;
    private MaterialCardView cardPointsChart;
    private MaterialCardView cardUsageChart;

    private int currentThemePrimaryColor;
    private int currentChartLabelColor; // 图表文字颜色

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_stats, container, false);

        initViews(view);
        statsViewModel = new ViewModelProvider(this).get(StatsViewModel.class);
        gardenViewModel = new ViewModelProvider(requireActivity()).get(GardenViewModel.class);

        // --- 联合观察 ---
        gardenViewModel.getCurrentPlantType().observe(getViewLifecycleOwner(), type -> updateTheme());
        gardenViewModel.getIsNightMode().observe(getViewLifecycleOwner(), isNight -> updateTheme());

        statsViewModel.getTotalPoints().observe(getViewLifecycleOwner(), points ->
                tvTotalPoints.setText(String.valueOf(points == null ? 0 : points)));

        statsViewModel.getWeeklyLogs().observe(getViewLifecycleOwner(), logs ->
                updatePointsChart(logs));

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
        tvCumulativePointsLabel = view.findViewById(R.id.tv_cumulative_points_label);
        btnMonitorSettings = view.findViewById(R.id.btn_monitor_settings);
        cardTotalPoints = view.findViewById(R.id.card_total_points);
        cardPointsChart = view.findViewById(R.id.card_points_chart);
        cardUsageChart = view.findViewById(R.id.card_usage_chart);
    }

    private void updateTheme() {
        String type = gardenViewModel.getCurrentPlantTypeStr();
        Boolean isNightObj = gardenViewModel.getIsNightMode().getValue();
        applyTheme(type, isNightObj != null && isNightObj);
    }

    private void applyTheme(String type, boolean isNightMode) {
        int secondaryColor;

        // === 监控设置按钮颜色配置 ===
        int buttonBgColor;
        int gearIconColor;

        if (isNightMode) {
            // === 夜间模式 ===
            currentThemePrimaryColor = ContextCompat.getColor(requireContext(), R.color.night_secondary_grey);
            secondaryColor = Color.LTGRAY;
            currentChartLabelColor = Color.parseColor("#BDBDBD"); // 浅灰文字

            tvHeader.setTextColor(currentChartLabelColor);
            // 夜间模式：累计获得积分标签改为白色
            if (tvCumulativePointsLabel != null) {
                tvCumulativePointsLabel.setTextColor(Color.WHITE);
            }
            // 夜间模式：总积分数字改为白色
            if (tvTotalPoints != null) {
                tvTotalPoints.setTextColor(Color.WHITE);
            }
            // 夜间模式：圆形按钮灰色，齿轮浅灰色
            buttonBgColor = ContextCompat.getColor(requireContext(), R.color.night_secondary_grey); // #424242
            gearIconColor = ContextCompat.getColor(requireContext(), R.color.night_text_grey); // #BDBDBD

            // 夜间模式下总分卡片用深灰
            cardTotalPoints.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.night_primary_dark));
            
            // 夜间模式下图表卡片背景改为暗色
            if (cardPointsChart != null) {
                cardPointsChart.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.night_primary_dark));
                cardPointsChart.setStrokeWidth(0);
            }
            if (cardUsageChart != null) {
                cardUsageChart.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.night_primary_dark));
                cardUsageChart.setStrokeWidth(0);
            }

        } else {
            // === 日间模式 ===
            currentChartLabelColor = Color.parseColor("#999999"); // 深灰文字

            int colorResId;
            int secondaryColorResId;
            if ("daisy".equals(type)) {
                colorResId = R.color.theme_daisy_primary;
                secondaryColorResId = R.color.theme_daisy_secondary;
                // 雏菊主题：标题和总积分使用深绿色
                int daisyTextColor = ContextCompat.getColor(requireContext(), R.color.theme_daisy_text);
                tvHeader.setTextColor(daisyTextColor);
                if (tvTotalPoints != null) {
                    tvTotalPoints.setTextColor(daisyTextColor);
                }
                // 雏菊主题：累计获得积分标签也用深绿色
                if (tvCumulativePointsLabel != null) {
                    tvCumulativePointsLabel.setTextColor(daisyTextColor);
                }
                // 雏菊主题：圆形黄色，齿轮深绿色
                buttonBgColor = ContextCompat.getColor(requireContext(), R.color.theme_daisy_primary); // 黄色
                gearIconColor = ContextCompat.getColor(requireContext(), R.color.theme_daisy_text); // 深绿色
            } else {
                colorResId = R.color.theme_tomato_primary;
                secondaryColorResId = R.color.theme_tomato_secondary;
                tvHeader.setTextColor(ContextCompat.getColor(requireContext(), R.color.theme_tomato_primary));
                // 番茄主题：总积分和标签使用白色
                if (tvTotalPoints != null) {
                    tvTotalPoints.setTextColor(Color.parseColor("#FAFAFA"));
                }
                if (tvCumulativePointsLabel != null) {
                    tvCumulativePointsLabel.setTextColor(Color.parseColor("#FAFAFA"));
                }
                // 番茄主题：圆形粉色，齿轮米白色
                buttonBgColor = ContextCompat.getColor(requireContext(), R.color.theme_tomato_primary); // 粉色
                gearIconColor = Color.parseColor("#FAFAFA"); // 米白色
            }
            currentThemePrimaryColor = ContextCompat.getColor(requireContext(), colorResId);
            secondaryColor = ContextCompat.getColor(requireContext(), secondaryColorResId);

            cardTotalPoints.setCardBackgroundColor(currentThemePrimaryColor);
            
            // 日间模式下图表卡片使用米白色背景
            if (cardPointsChart != null) {
                cardPointsChart.setCardBackgroundColor(Color.parseColor("#FAFAFA"));
                cardPointsChart.setStrokeWidth(1);
            }
            if (cardUsageChart != null) {
                cardUsageChart.setCardBackgroundColor(Color.parseColor("#FAFAFA"));
                cardUsageChart.setStrokeWidth(1);
            }
        }

        // 应用按钮颜色
        if (btnMonitorSettings != null) {
            btnMonitorSettings.setBackgroundTintList(ColorStateList.valueOf(buttonBgColor));
            btnMonitorSettings.setImageTintList(ColorStateList.valueOf(gearIconColor));
        }

        // 更新图表外观 (坐标轴颜色)
        setupChartAppearance(barChartPoints);
        setupChartAppearance(barChartUsage);

        // 重新绘制数据以应用新颜色
        updatePointsChart(statsViewModel.getWeeklyLogs().getValue());
        Integer limit = statsViewModel.getDailyLimit().getValue();
        if (limit == null) limit = 60;
        updateUsageChart(statsViewModel.getUsageDurationData().getValue(), limit);
    }

    private void setupChartAppearance(BarChart chart) {
        if (chart == null) return;
        chart.getDescription().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.getLegend().setEnabled(false);
        chart.setTouchEnabled(false);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        // ★★★ 动态设置坐标轴文字颜色 ★★★
        xAxis.setTextColor(currentChartLabelColor);
        xAxis.setDrawAxisLine(false);

        chart.getAxisRight().setEnabled(false);
        chart.getAxisLeft().setGridColor(Color.parseColor("#33EEEEEE")); // 稍微透明一点
        chart.getAxisLeft().setAxisMinimum(0f);
        chart.getAxisLeft().setTextColor(currentChartLabelColor);
        chart.getAxisLeft().setDrawAxisLine(false);

        // 刷新
        chart.invalidate();
    }

    private void updatePointsChart(List<PointLog> logs) {
        if (barChartPoints == null) return;
        // ... 数据处理逻辑保持不变 ...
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
        dataSet.setColor(currentThemePrimaryColor);
        dataSet.setValueTextColor(currentChartLabelColor); // 值颜色也要变
        dataSet.setValueTextSize(10f);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.5f);
        barChartPoints.setData(barData);
        barChartPoints.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        barChartPoints.invalidate();
    }

    private void updateUsageChart(List<Integer> durations, int limit) {
        if (barChartUsage == null || durations == null) return;
        // ... 数据处理逻辑保持不变 ...
        List<BarEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -6);
        SimpleDateFormat sdf = new SimpleDateFormat("MM-dd", Locale.getDefault());

        // 获取当前夜间模式状态来设置柱状图颜色
        Boolean isNightObj = gardenViewModel.getIsNightMode().getValue();
        boolean isNightMode = isNightObj != null && isNightObj;
        int normalColor = isNightMode ? Color.parseColor("#BDBDBD") : Color.LTGRAY; // 夜间用灰白色，日间用浅灰

        for (int i = 0; i < durations.size(); i++) {
            int minutes = durations.get(i);
            entries.add(new BarEntry(i, minutes));
            labels.add(sdf.format(calendar.getTime()));
            calendar.add(Calendar.DAY_OF_YEAR, 1);
            if (minutes > limit) colors.add(Color.parseColor("#E53935"));
            else colors.add(normalColor);
        }

        BarDataSet dataSet = new BarDataSet(entries, "使用时长");
        dataSet.setColors(colors);
        dataSet.setValueTextColor(currentChartLabelColor); // 值颜色
        dataSet.setValueTextSize(10f);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.5f);
        barChartUsage.setData(barData);
        barChartUsage.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));

        barChartUsage.getAxisLeft().removeAllLimitLines();
        LimitLine limitLine = new LimitLine(limit, "限额: " + limit + "m");
        limitLine.setLineWidth(1f);
        limitLine.enableDashedLine(10f, 10f, 0f);
        limitLine.setLineColor(currentThemePrimaryColor);
        limitLine.setTextColor(currentThemePrimaryColor);
        limitLine.setTextSize(10f);
        barChartUsage.getAxisLeft().addLimitLine(limitLine);

        barChartUsage.invalidate();
    }

    // ... setupListeners, getStartOfDay, getEndOfDay, onResume 保持不变 ...
    private void setupListeners() {
        btnMonitorSettings.setOnClickListener(v -> {
            // 添加旋转动画
            if (btnMonitorSettings != null) {
                RotateAnimation rotateAnimation = new RotateAnimation(
                        0f, 360f,
                        android.view.animation.Animation.RELATIVE_TO_SELF, 0.5f,
                        android.view.animation.Animation.RELATIVE_TO_SELF, 0.5f
                );
                rotateAnimation.setDuration(500);
                rotateAnimation.setFillAfter(false);
                btnMonitorSettings.startAnimation(rotateAnimation);
            }

            if (!PermissionUtils.hasUsageStatsPermission(getContext())) {
                new AlertDialog.Builder(getContext())
                        .setTitle("需要权限")
                        .setMessage("为了统计应用时长，请在设置中开启使用情况访问权限。")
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