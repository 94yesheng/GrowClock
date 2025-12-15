package com.example.tomatoplant.ui;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

// 适配器继承自 FragmentStateAdapter
public class MainPagerAdapter extends FragmentStateAdapter {

    public MainPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    // 告诉它一共有几页
    @Override
    public int getItemCount() {
        return 3; // 待办(0) + 主页(1) + 统计(2)
    }

    // 告诉它每一页显示哪个 Fragment
    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0:
                return new TaskFragment();   // 左边：待办
            case 1:
                return new GardenFragment(); // 中间：主页（植物+专注）
            case 2:
                return new StatsFragment();  // 右边：统计
            default:
                return new GardenFragment();
        }
    }
}