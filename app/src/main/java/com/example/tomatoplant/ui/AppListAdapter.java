package com.example.tomatoplant.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tomatoplant.R;
import com.example.tomatoplant.data.entity.AppInfo;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AppListAdapter extends RecyclerView.Adapter<AppListAdapter.ViewHolder> {

    private List<AppInfo> appList;
    private int textColor = android.graphics.Color.BLACK; // 默认黑色

    public AppListAdapter(List<AppInfo> appList) {
        this.appList = appList;
    }
    
    // 设置文字颜色
    public void setTextColor(int color) {
        this.textColor = color;
    }

    // ★★★ 新增：获取当前所有被勾选的应用包名 ★★★
    public Set<String> getSelectedPackages() {
        Set<String> selected = new HashSet<>();
        for (AppInfo app : appList) {
            if (app.isSelected()) {
                selected.add(app.getPackageName());
            }
        }
        return selected;
    }

    // ★★★ 新增：设置哪些应用应该是勾选状态 (用于回显) ★★★
    public void setSelectedPackages(Set<String> selectedPackageNames) {
        if (selectedPackageNames == null || selectedPackageNames.isEmpty()) return;

        for (AppInfo app : appList) {
            if (selectedPackageNames.contains(app.getPackageName())) {
                app.setSelected(true);
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_app_select, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AppInfo app = appList.get(position);

        holder.tvName.setText(app.getAppName());
        holder.tvName.setTextColor(textColor); // 设置动态颜色
        holder.ivIcon.setImageDrawable(app.getIcon());

        // 防止列表滚动时状态错乱，先移除监听
        holder.cbSelected.setOnCheckedChangeListener(null);
        holder.cbSelected.setChecked(app.isSelected());

        // 点击 Item 任意位置都可以切换勾选状态
        holder.itemView.setOnClickListener(v -> {
            boolean newState = !app.isSelected();
            app.setSelected(newState);
            holder.cbSelected.setChecked(newState);
        });

        // 点击 CheckBox 也可以
        holder.cbSelected.setOnCheckedChangeListener((buttonView, isChecked) -> {
            app.setSelected(isChecked);
        });
    }

    @Override
    public int getItemCount() {
        return appList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvName;
        CheckBox cbSelected;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_app_icon);
            tvName = itemView.findViewById(R.id.tv_app_name);
            cbSelected = itemView.findViewById(R.id.cb_app_selected);
        }
    }
}