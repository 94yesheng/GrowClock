package com.example.tomatoplant.ui;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.ItemTouchHelper;

import com.example.tomatoplant.R;
import com.example.tomatoplant.data.entity.Task;
import com.example.tomatoplant.viewmodel.GardenViewModel;
import com.example.tomatoplant.viewmodel.TaskViewModel;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.bottomsheet.BottomSheetDialog;

public class TaskFragment extends Fragment {

    private TaskViewModel taskViewModel;
    private GardenViewModel gardenViewModel; // 引用共享 VM

    private RecyclerView recyclerView;
    private TaskAdapter adapter;
    private View rootLayout;
    private TextView tvHeader;
    private ExtendedFloatingActionButton fab;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_task, container, false);

        rootLayout = view.findViewById(R.id.root_layout_task);
        tvHeader = view.findViewById(R.id.tv_header);
        fab = view.findViewById(R.id.fab_add_task);

        // 1. RecyclerView 设置
        recyclerView = view.findViewById(R.id.recycler_view_tasks);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new TaskAdapter();
        recyclerView.setAdapter(adapter);

        // 2. ViewModel 设置
        taskViewModel = new ViewModelProvider(this).get(TaskViewModel.class);
        // ★★★ 关键：使用 requireActivity() 获取共享的 GardenViewModel
        gardenViewModel = new ViewModelProvider(requireActivity()).get(GardenViewModel.class);

        // 3. 观察任务数据
        taskViewModel.getAllTasks().observe(getViewLifecycleOwner(), tasks -> {
            adapter.setTasks(tasks);
        });

        // 4. ★★★ 观察主题变化 ★★★
        gardenViewModel.getCurrentPlantType().observe(getViewLifecycleOwner(), this::applyTheme);

        setupSwipeToDelete();
        setupListeners();
        com.example.tomatoplant.utils.AnimUtils.addBounceEffect(fab);
        return view;
    }

    private void applyTheme(String type) {
        boolean isDaisy = "daisy".equals(type);

        // 1. 获取颜色资源ID
        int primaryRes = isDaisy ? R.color.theme_daisy_primary : R.color.theme_tomato_primary;
        // 雏菊标题用文字色(绿)，番茄标题用主色(粉)
        int headerTextRes = isDaisy ? R.color.theme_daisy_text : R.color.theme_tomato_primary;
        int commonTextRes = isDaisy ? R.color.theme_daisy_text : R.color.theme_tomato_text;

        // 2. 解析颜色
        int primaryColor = ContextCompat.getColor(requireContext(), primaryRes);
        int headerColor = ContextCompat.getColor(requireContext(), headerTextRes);
        int commonTextColor = ContextCompat.getColor(requireContext(), commonTextRes);

        // 3. ★★★ 修复：标题使用专门的 headerColor ★★★
        tvHeader.setTextColor(headerColor);

        // 4. FAB 按钮设置
        fab.setBackgroundTintList(ColorStateList.valueOf(primaryColor));

        // FAB 内容颜色：雏菊用绿，番茄用白
        int fabContentColor = isDaisy ? commonTextColor : Color.WHITE;
        fab.setIconTint(ColorStateList.valueOf(fabContentColor));
        fab.setTextColor(fabContentColor);

        // 5. Adapter 设置
        if (adapter != null) {
            // Chip 文字色：雏菊用绿，番茄用白
            int chipTextColor = isDaisy ? commonTextColor : Color.WHITE;
            adapter.setThemeColor(primaryColor, chipTextColor);
        }
    }

    private void setupSwipeToDelete() {
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder target) { return false; }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                Task task = adapter.getTaskAt(position);
                taskViewModel.delete(task);
                Snackbar.make(recyclerView, "任务已删除", Snackbar.LENGTH_LONG)
                        .setAction("撤销", v -> taskViewModel.insert(task))
                        .show();
            }
        }).attachToRecyclerView(recyclerView);
    }

    private void setupListeners() {
        adapter.setOnTaskClickListener((task, isChecked) -> {
            task.setCompleted(isChecked);
            taskViewModel.onTaskChecked(task, isChecked);
        });

        fab.setOnClickListener(v -> showAddTaskDialog());
    }

    private void showAddTaskDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = getLayoutInflater().inflate(R.layout.dialog_add_task, null);
        builder.setView(view);

        AlertDialog dialog = builder.create();

        // ★★★ 设置透明背景 ★★★
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }

        // 绑定控件
        EditText input = view.findViewById(R.id.et_task_title);
        android.widget.RadioGroup radioGroup = view.findViewById(R.id.rg_frequency);
        com.google.android.material.button.MaterialButton btnConfirm = view.findViewById(R.id.btn_confirm_add);
        com.google.android.material.textfield.TextInputLayout inputLayout = view.findViewById(R.id.input_layout_task);

        // 动态主题适配
        String currentType = gardenViewModel.getCurrentPlantType().getValue();
        boolean isDaisy = "daisy".equals(currentType);

        int bgRes = isDaisy ? R.color.theme_daisy_primary : R.color.theme_tomato_primary;
        int textRes = isDaisy ? R.color.theme_daisy_text : R.color.theme_tomato_text;

        // 辅色用于输入框边框
        int borderRes = isDaisy ? R.color.theme_daisy_text : R.color.theme_tomato_primary;

        int bgColor = ContextCompat.getColor(requireContext(), bgRes);
        int textColor = ContextCompat.getColor(requireContext(), textRes);
        int borderColor = ContextCompat.getColor(requireContext(), borderRes);

        // 应用
        btnConfirm.setBackgroundTintList(android.content.res.ColorStateList.valueOf(bgColor));
        btnConfirm.setTextColor(textColor); // ★★★ 记得设置文字颜色

        inputLayout.setBoxStrokeColor(borderColor);
        inputLayout.setHintTextColor(android.content.res.ColorStateList.valueOf(borderColor));

        // 点击逻辑
        btnConfirm.setOnClickListener(v -> {
            String taskTitle = input.getText().toString();
            int selectedId = radioGroup.getCheckedRadioButtonId();
            int frequencyType = 0;

            if (selectedId == R.id.rb_daily) frequencyType = 1;
            else if (selectedId == R.id.rb_workday) frequencyType = 2;

            if (!taskTitle.isEmpty()) {
                Task newTask = new Task(taskTitle, frequencyType, 10);
                taskViewModel.insert(newTask);
                dialog.dismiss();
            } else {
                input.setError("请输入任务内容");
            }
        });

        dialog.show();
    }
}