package com.example.tomatoplant.ui;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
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

public class TaskFragment extends Fragment {

    private TaskViewModel taskViewModel;
    private GardenViewModel gardenViewModel;

    private RecyclerView recyclerView;
    private TaskAdapter adapter;
    private View rootLayout;
    private TextView tvHeader;
    private TextView tvSubHeader; // 记得在xml加id或者这里加上findViewById
    private ExtendedFloatingActionButton fab;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_task, container, false);

        rootLayout = view.findViewById(R.id.root_layout_task);
        tvHeader = view.findViewById(R.id.tv_header);
        tvSubHeader = view.findViewById(R.id.tv_sub_header);
        fab = view.findViewById(R.id.fab_add_task);

        recyclerView = view.findViewById(R.id.recycler_view_tasks);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new TaskAdapter();
        recyclerView.setAdapter(adapter);

        taskViewModel = new ViewModelProvider(this).get(TaskViewModel.class);
        gardenViewModel = new ViewModelProvider(requireActivity()).get(GardenViewModel.class);
        
        // 新增：设置GardenViewModel引用，以便TaskViewModel获取当前植物类型
        taskViewModel.setGardenViewModel(gardenViewModel);

        taskViewModel.getAllTasks().observe(getViewLifecycleOwner(), tasks -> adapter.setTasks(tasks));

        // --- 修改：联合观察 ---
        gardenViewModel.getCurrentPlantType().observe(getViewLifecycleOwner(), type -> updateTheme());
        gardenViewModel.getIsNightMode().observe(getViewLifecycleOwner(), isNight -> updateTheme());

        setupSwipeToDelete();
        setupListeners();
        com.example.tomatoplant.utils.AnimUtils.addBounceEffect(fab);
        return view;
    }

    private void updateTheme() {
        String type = gardenViewModel.getCurrentPlantTypeStr();
        Boolean isNightObj = gardenViewModel.getIsNightMode().getValue();
        applyTheme(type, isNightObj != null && isNightObj);
    }

    private void applyTheme(String type, boolean isNightMode) {
        boolean isDaisy = "daisy".equals(type);
        int contextColorPrimary;
        int contextColorText;
        int fabBgColor;
        int fabTextColor;
        int adapterThemeColor;
        int adapterTextColor;

        if (isNightMode) {
            // === 夜间模式配色 ===
            // 标题：浅灰色
            contextColorText = ContextCompat.getColor(requireContext(), R.color.night_text_grey);
            // FAB 背景：深灰色
            fabBgColor = ContextCompat.getColor(requireContext(), R.color.night_secondary_grey);
            // FAB 文字/图标：浅灰色
            fabTextColor = contextColorText;

            // Adapter 主题色：用稍微亮一点的灰
            adapterThemeColor = Color.parseColor("#616161");
            // Adapter 未完成任务文字：浅灰色
            adapterTextColor = Color.parseColor("#E0E0E0");

        } else {
            // === 日间模式配色 (原有逻辑) ===
            int primaryRes = isDaisy ? R.color.theme_daisy_primary : R.color.theme_tomato_primary;
            int headerTextRes = isDaisy ? R.color.theme_daisy_text : R.color.theme_tomato_primary;
            int commonTextRes = isDaisy ? R.color.theme_daisy_text : R.color.theme_tomato_text;

            contextColorText = ContextCompat.getColor(requireContext(), headerTextRes);
            fabBgColor = ContextCompat.getColor(requireContext(), primaryRes);
            fabTextColor = isDaisy ? ContextCompat.getColor(requireContext(), commonTextRes) : Color.parseColor("#FAFAFA");

            adapterThemeColor = fabBgColor;
            adapterTextColor = fabTextColor;
        }

        // 应用颜色
        tvHeader.setTextColor(contextColorText);
        if(tvSubHeader != null) tvSubHeader.setTextColor(isNightMode ? Color.parseColor("#757575") : Color.parseColor("#757575")); // 副标题保持灰色即可

        fab.setBackgroundTintList(ColorStateList.valueOf(fabBgColor));
        fab.setIconTint(ColorStateList.valueOf(fabTextColor));
        fab.setTextColor(fabTextColor);

        if (adapter != null) {
            adapter.setThemeColor(adapterThemeColor, adapterTextColor);
            adapter.setNightMode(isNightMode);
        }
    }

    private void showAddTaskDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = getLayoutInflater().inflate(R.layout.dialog_add_task, null);
        builder.setView(view);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }

        EditText input = view.findViewById(R.id.et_task_title);
        android.widget.RadioGroup radioGroup = view.findViewById(R.id.rg_frequency);
        com.google.android.material.button.MaterialButton btnConfirm = view.findViewById(R.id.btn_confirm_add);
        com.google.android.material.textfield.TextInputLayout inputLayout = view.findViewById(R.id.input_layout_task);
        TextView tvFrequencyLabel = view.findViewById(R.id.tv_frequency_label);

        // 获取当前状态
        String currentType = gardenViewModel.getCurrentPlantType().getValue();
        Boolean isNight = gardenViewModel.getIsNightMode().getValue();
        boolean isNightMode = isNight != null && isNight;
        boolean isDaisy = "daisy".equals(currentType);

        int bgColor;
        int textColor;
        int borderColor;
        int dialogBgColor;
        int titleTextColor;
        int labelTextColor;

        if (isNightMode) {
            bgColor = ContextCompat.getColor(requireContext(), R.color.night_secondary_grey);
            textColor = ContextCompat.getColor(requireContext(), R.color.night_text_grey);
            labelTextColor = ContextCompat.getColor(requireContext(), R.color.night_text_grey);
            borderColor = Color.parseColor("#616161");
            dialogBgColor = ContextCompat.getColor(requireContext(), R.color.night_primary_dark);
            titleTextColor = ContextCompat.getColor(requireContext(), R.color.night_text_grey);
            // 输入框文字颜色修正
            input.setTextColor(textColor);
            input.setHintTextColor(Color.parseColor("#808080"));
        } else {
            int bgRes = isDaisy ? R.color.theme_daisy_primary : R.color.theme_tomato_primary;
            int textRes = isDaisy ? R.color.theme_daisy_text : R.color.theme_tomato_text;
            int borderRes = isDaisy ? R.color.theme_daisy_text : R.color.theme_tomato_primary;

            bgColor = ContextCompat.getColor(requireContext(), bgRes);
            textColor = ContextCompat.getColor(requireContext(), textRes);
            labelTextColor = Color.parseColor("#666666");
            borderColor = ContextCompat.getColor(requireContext(), borderRes);
            dialogBgColor = Color.parseColor("#FAFAFA");
            titleTextColor = Color.parseColor("#333333");
        }

        // 设置对话框背景色和圆角
        android.graphics.drawable.GradientDrawable dayBg = new android.graphics.drawable.GradientDrawable();
        dayBg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        dayBg.setColor(dialogBgColor);
        dayBg.setCornerRadius(24 * getResources().getDisplayMetrics().density);
        
        if (isNightMode) {
            // 夜间模式：使用深灰色背景
            android.graphics.drawable.GradientDrawable nightBg = new android.graphics.drawable.GradientDrawable();
            nightBg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
            nightBg.setColor(dialogBgColor);
            nightBg.setCornerRadius(24 * getResources().getDisplayMetrics().density);
            view.setBackground(nightBg);
        } else {
            // 日间模式：使用圆角背景
            view.setBackground(dayBg);
        }
        
        // 设置标题文字颜色
        TextView tvTitle = view.findViewById(R.id.tv_title);
        if (tvTitle != null) {
            tvTitle.setTextColor(isNightMode ? Color.WHITE : titleTextColor);
        }
        
        // 设置"重复频率"标签颜色
        if (tvFrequencyLabel != null) {
            tvFrequencyLabel.setTextColor(labelTextColor);
        }
        
        // 设置RadioButton文字颜色和按钮样式
        for (int i = 0; i < radioGroup.getChildCount(); i++) {
            android.widget.RadioButton rb = (android.widget.RadioButton) radioGroup.getChildAt(i);
            rb.setTextColor(labelTextColor);
            if (isNightMode) {
                rb.setButtonTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.night_text_grey)));
            }
        }

        btnConfirm.setBackgroundTintList(ColorStateList.valueOf(bgColor));
        btnConfirm.setTextColor(textColor);
        inputLayout.setBoxStrokeColor(borderColor);
        inputLayout.setHintTextColor(ColorStateList.valueOf(borderColor));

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

    // ... setupSwipeToDelete 和 setupListeners 保持不变 ...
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
}