package com.example.tomatoplant.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.tomatoplant.R;
import com.example.tomatoplant.data.entity.PointLog;
import com.example.tomatoplant.viewmodel.StatsViewModel;
import com.github.mikephil.charting.charts.BarChart;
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
    private BarChart barChart;
    private TextView tvTotalPoints;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_stats, container, false);

        barChart = view.findViewById(R.id.barChart);
        tvTotalPoints = view.findViewById(R.id.tv_total_points);

        // 初始化图表的基本外观 (去网格线、去描述等)
        setupChartAppearance();

        viewModel = new ViewModelProvider(this).get(StatsViewModel.class);

        // 1. 监听总分
        viewModel.getTotalPoints().observe(getViewLifecycleOwner(), points -> {
            if (points == null) points = 0;
            tvTotalPoints.setText(String.valueOf(points));
        });

        // 2. 监听周数据 -> 更新图表
        viewModel.getWeeklyLogs().observe(getViewLifecycleOwner(), logs -> {
            updateChartData(logs);
        });

        return view;
    }

    // 设置图表样式 (纯视觉设置)
    private void setupChartAppearance() {
        barChart.getDescription().setEnabled(false); // 不显示描述文字
        barChart.setDrawGridBackground(false); // 不画背景网格
        barChart.getLegend().setEnabled(false); // 不显示图例

        // 设置 X 轴
        XAxis xAxis = barChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM); // 标签在底部
        xAxis.setDrawGridLines(false); // 不画竖向网格线
        xAxis.setGranularity(1f); // 间隔为1
        xAxis.setTextColor(Color.DKGRAY);

        // 设置 Y 轴
        barChart.getAxisRight().setEnabled(false); // 隐藏右边的 Y 轴
        barChart.getAxisLeft().setGridColor(Color.LTGRAY); // 左边网格线颜色
        barChart.getAxisLeft().setAxisMinimum(0f); // Y轴从0开始
    }

    // 核心算法：把数据库记录 转换成 图表数据
    private void updateChartData(List<PointLog> logs) {
        // 准备 7 个桶，分别装最近 7 天的积分
        // entries 用来存放 (x=0, y=100) 这种坐标点
        List<BarEntry> entries = new ArrayList<>();
        // labels 用来存放 x轴显示的文字 ("周一", "周二")
        List<String> labels = new ArrayList<>();

        Calendar calendar = Calendar.getInstance();
        // 这里的逻辑稍微绕一点：
        // 我们需要倒推过去7天，一天一天地查 logs 里有没有那一天的记录

        // 1. 先把 calendar 拨回到 6 天前
        calendar.add(Calendar.DAY_OF_YEAR, -6);

        // 2. 循环 7 次 (生成7根柱子)
        SimpleDateFormat sdf = new SimpleDateFormat("MM-dd", Locale.getDefault());

        for (int i = 0; i < 7; i++) {
            // 获取当天的开始时间 (00:00:00) 和 结束时间 (23:59:59)
            calendar.set(Calendar.HOUR_OF_DAY, 0);
            calendar.set(Calendar.MINUTE, 0);
            long startOfDay = calendar.getTimeInMillis();

            calendar.set(Calendar.HOUR_OF_DAY, 23);
            calendar.set(Calendar.MINUTE, 59);
            long endOfDay = calendar.getTimeInMillis();

            // 3. 在 logs 里找，属于这一天的积分加起来
            int dayPoints = 0;
            if (logs != null) {
                for (PointLog log : logs) {
                    if (log.getTimestamp() >= startOfDay && log.getTimestamp() <= endOfDay) {
                        dayPoints += log.getPoints();
                    }
                }
            }

            // 4. 添加数据点 (x = i, y = 积分)
            entries.add(new BarEntry(i, dayPoints));
            // 5. 添加 x轴标签
            labels.add(sdf.format(calendar.getTime())); // 格式化为 "12-15"

            // 拨到下一天
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        // 6. 创建数据集
        BarDataSet dataSet = new BarDataSet(entries, "每日积分");
        dataSet.setColor(Color.parseColor("#00796B")); // 柱子颜色：青绿色
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(12f);

        // 7. 显示数据
        BarData barData = new BarData(dataSet);
        barChart.setData(barData);

        // 设置 X 轴的文字标签
        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));

        // 刷新图表
        barChart.invalidate();
        barChart.animateY(1000); // 加一个动画效果，看起来很高级
    }
}