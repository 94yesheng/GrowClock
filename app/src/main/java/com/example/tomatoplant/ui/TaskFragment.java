package com.example.tomatoplant.ui;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tomatoplant.R;
import com.example.tomatoplant.data.entity.Task;
import com.example.tomatoplant.viewmodel.TaskViewModel;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class TaskFragment extends Fragment {

    private TaskViewModel taskViewModel;
    private RecyclerView recyclerView;
    private TaskAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_task, container, false);

        // 1. 初始化 RecyclerView
        recyclerView = view.findViewById(R.id.recycler_view_tasks);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new TaskAdapter();
        recyclerView.setAdapter(adapter);

        // --- 新增：侧滑删除功能 ---
        new androidx.recyclerview.widget.ItemTouchHelper(new androidx.recyclerview.widget.ItemTouchHelper.SimpleCallback(0, androidx.recyclerview.widget.ItemTouchHelper.LEFT | androidx.recyclerview.widget.ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false; // 我们不做拖拽排序，只做侧滑
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                // 1. 获取被滑动的那个任务
                int position = viewHolder.getAdapterPosition();
                // 我们需要在 Adapter 里加一个 getTaskAt 方法，或者直接从 viewModel 的 list 里拿
                // 这里最简单的办法是修改 Adapter，让它暴露当前的数据列表
                Task taskToDelete = adapter.getTaskAt(position);

                // 2. 调用 ViewModel 删除
                taskViewModel.delete(taskToDelete);

                // 3. 弹出提示，顺便给个“撤销”的机会
                com.google.android.material.snackbar.Snackbar.make(recyclerView, "任务已删除", com.google.android.material.snackbar.Snackbar.LENGTH_LONG)
                        .setAction("撤销", v -> taskViewModel.insert(taskToDelete))
                        .show();
            }
        }).attachToRecyclerView(recyclerView);

        // 2. 获取 ViewModel
        taskViewModel = new ViewModelProvider(this).get(TaskViewModel.class);

        // 3. 观察数据：只要数据库变了，界面自动刷新
        taskViewModel.getAllTasks().observe(getViewLifecycleOwner(), tasks -> {
            adapter.setTasks(tasks);
        });

        // 4. 处理点击勾选框
        adapter.setOnTaskClickListener((task, isChecked) -> {
            task.setCompleted(isChecked);
            // 更新数据库
            taskViewModel.onTaskChecked(task, isChecked);
            // TODO: 这里以后要联动加分逻辑
        });

        // 5. 点击 FAB 添加按钮 -> 弹出输入框
        FloatingActionButton fab = view.findViewById(R.id.fab_add_task);
        fab.setOnClickListener(v -> showAddTaskDialog());

        return view;
    }

    // 显示一个简单的输入弹窗
    private void showAddTaskDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("添加新任务");

        // 使用 LinearLayout 垂直排列 输入框 和 单选按钮
        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 20, 50, 20); // 给点内边距

        // 1. 任务标题输入框
        final EditText input = new EditText(getContext());
        input.setHint("例如：阅读30分钟");
        layout.addView(input);

        // 2. 频率说明
        TextView tvLabel = new TextView(getContext());
        tvLabel.setText("重复频率：");
        tvLabel.setPadding(0, 30, 0, 10);
        layout.addView(tvLabel);

        // 3. 频率选择 (Spinner 或者 RadioGroup，这里用 RadioGroup 更直观)
        android.widget.RadioGroup radioGroup = new android.widget.RadioGroup(getContext());
        radioGroup.setOrientation(LinearLayout.HORIZONTAL);

        android.widget.RadioButton rbOnce = new android.widget.RadioButton(getContext());
        rbOnce.setText("仅一次");
        rbOnce.setChecked(true); // 默认选中
        rbOnce.setId(0); // ID 0 代表仅一次

        android.widget.RadioButton rbDaily = new android.widget.RadioButton(getContext());
        rbDaily.setText("每日");
        rbDaily.setId(1); // ID 1 代表每日

        android.widget.RadioButton rbWorkday = new android.widget.RadioButton(getContext());
        rbWorkday.setText("工作日");
        rbWorkday.setId(2); // ID 2 代表工作日

        radioGroup.addView(rbOnce);
        radioGroup.addView(rbDaily);
        radioGroup.addView(rbWorkday);
        layout.addView(radioGroup);

        builder.setView(layout);

        builder.setPositiveButton("添加", (dialog, which) -> {
            String taskTitle = input.getText().toString();
            // 获取选中的频率 ID
            int selectedId = radioGroup.getCheckedRadioButtonId();
            // 注意：RadioGroup 的 ID 默认可能是随机的，但我们上面手动 setId 了 0, 1, 2
            // 所以这里 selectedId 就是我们想要的 frequencyType

            if (!taskTitle.isEmpty()) {
                // 创建新任务：默认10分，传入用户选择的频率类型
                Task newTask = new Task(taskTitle, selectedId, 10);
                taskViewModel.insert(newTask);
            }
        });

        builder.setNegativeButton("取消", (dialog, which) -> dialog.cancel());
        builder.show();
    }
}