package com.example.tomatoplant.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tomatoplant.R;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class FocusDurationBottomSheet extends BottomSheetDialogFragment {

    // 1. 定义一个接口，用来通知 GardenFragment 用户选了多久
    public interface OnDurationSelectedListener {
        void onDurationSelected(int minutes);
    }

    private OnDurationSelectedListener listener;

    public void setOnDurationSelectedListener(OnDurationSelectedListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_focus_duration, container, false);

        Button btn25 = view.findViewById(R.id.btn_25_min);
        Button btn45 = view.findViewById(R.id.btn_45_min);
        Button btn60 = view.findViewById(R.id.btn_60_min);
        TextView tvCancel = view.findViewById(R.id.tv_cancel);

        // 2. 设置点击事件
        btn25.setOnClickListener(v -> selectDuration(25));
        btn45.setOnClickListener(v -> selectDuration(45));
        btn60.setOnClickListener(v -> selectDuration(60));

        tvCancel.setOnClickListener(v -> dismiss()); // 关闭弹窗

        return view;
    }

    private void selectDuration(int minutes) {
        if (listener != null) {
            listener.onDurationSelected(minutes);
        }
        dismiss(); // 选完自动关闭
    }
}