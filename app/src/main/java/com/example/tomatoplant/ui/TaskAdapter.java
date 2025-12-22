package com.example.tomatoplant.ui;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.widget.CompoundButtonCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tomatoplant.R;
import com.example.tomatoplant.data.entity.Task;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    private List<Task> tasks = new ArrayList<>();
    private OnTaskClickListener listener;

    // 保存当前主题色 (默认为番茄红)
    private int currentThemeColor = Color.parseColor("#E57373");
    // 保存当前文字色 (默认为米白色)
    private int currentTextColor = Color.parseColor("#FAFAFA");
    // 记录是否为夜间模式
    private boolean isNightMode = false;
    // 夜间模式下的卡片背景色
    private int nightModeCardBgColor = Color.parseColor("#424242");
    // 夜间模式下的任务标题文字色
    private int nightModeTitleColor = Color.parseColor("#FFFFFF");

    // ★★★★★ 补全缺失的接口定义 ★★★★★
    public interface OnTaskClickListener {
        void onTaskCheckChanged(Task task, boolean isChecked);
    }

    public void setTasks(List<Task> newTasks) {
        this.tasks = newTasks;
        notifyDataSetChanged();
    }

    // 设置主题色的方法
    public void setThemeColor(int themeColor, int textColor) {
        this.currentThemeColor = themeColor;
        this.currentTextColor = textColor;
        notifyDataSetChanged();
    }

    // 设置夜间模式状态
    public void setNightMode(boolean isNightMode) {
        this.isNightMode = isNightMode;
        this.nightModeCardBgColor = isNightMode ? Color.parseColor("#424242") : Color.parseColor("#FAFAFA");
        this.nightModeTitleColor = Color.parseColor("#FFFFFF");
        notifyDataSetChanged();
    }

    public void setOnTaskClickListener(OnTaskClickListener listener) {
        this.listener = listener;
    }

    public Task getTaskAt(int position) {
        return tasks.get(position);
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task currentTask = tasks.get(position);
        holder.tvTitle.setText(currentTask.getTitle());
        holder.chipPoints.setText("+" + currentTask.getRewardPoints() + " pts");

        // 设置卡片背景颜色：夜间模式为灰色，日间模式为米白色
        if (holder.cardView != null) {
            holder.cardView.setCardBackgroundColor(nightModeCardBgColor);
        }

        // 防止复用导致的状态错乱
        holder.cbDone.setOnCheckedChangeListener(null);
        holder.cbDone.setChecked(currentTask.isCompleted());

        if (currentTask.isCompleted()) {
            // === 已完成状态 ===
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.tvTitle.setTextColor(Color.parseColor("#9E9E9E"));

            int grayColor = Color.parseColor("#E0E0E0");
            int darkGray = Color.parseColor("#9E9E9E");

            // 控件变灰
            CompoundButtonCompat.setButtonTintList(holder.cbDone, ColorStateList.valueOf(darkGray));
            holder.chipPoints.setChipBackgroundColor(ColorStateList.valueOf(grayColor));
            holder.chipPoints.setTextColor(darkGray);

        } else {
            // === 未完成状态 ===
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            // 夜间模式下显示灰白色，日间模式下显示黑色
            int titleColor = isNightMode ? nightModeTitleColor : Color.parseColor("#333333");
            holder.tvTitle.setTextColor(titleColor);

            // 控件应用主题色
            CompoundButtonCompat.setButtonTintList(holder.cbDone, ColorStateList.valueOf(currentThemeColor));

            // Chip 背景用主题色，文字用适配色 (Daisy时为绿色，Tomato时为白色)
            holder.chipPoints.setChipBackgroundColor(ColorStateList.valueOf(currentThemeColor));
            holder.chipPoints.setTextColor(currentTextColor);
        }

        holder.cbDone.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (listener != null) listener.onTaskCheckChanged(currentTask, isChecked);
        });
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        private TextView tvTitle;
        private Chip chipPoints;
        private CheckBox cbDone;
        private com.google.android.material.card.MaterialCardView cardView;

        public TaskViewHolder(View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_title);
            chipPoints = itemView.findViewById(R.id.tv_points);
            cbDone = itemView.findViewById(R.id.cb_done);
            cardView = (com.google.android.material.card.MaterialCardView) itemView;
        }
    }
}