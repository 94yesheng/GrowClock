package com.example.tomatoplant.ui;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.IBinder;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.tomatoplant.R;
import com.example.tomatoplant.service.WhiteNoiseService;
import com.example.tomatoplant.viewmodel.GardenViewModel;
import com.google.android.material.card.MaterialCardView;

public class GardenFragment extends Fragment {

    private GardenViewModel viewModel;

    private ConstraintLayout rootLayout;
    private Button btnSwitchPlant;
    private ImageView btnWhiteNoise;
    private View cardFocusCapsule;
    private TextView tvFocusTimer;
    private TextView tvPlantStatus;
    private ImageView ivPlant;

    private WhiteNoiseService musicService;
    private boolean isBound = false;

    private ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName className, IBinder service) {
            WhiteNoiseService.LocalBinder binder = (WhiteNoiseService.LocalBinder) service;
            musicService = binder.getService();
            isBound = true;
        }

        @Override
        public void onServiceDisconnected(ComponentName arg0) { isBound = false; }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_garden, container, false);
        initViews(view);
        viewModel = new ViewModelProvider(requireActivity()).get(GardenViewModel.class);
        observeViewModel();
        setupClickListeners();
        return view;
    }

    private void initViews(View view) {
        rootLayout = view.findViewById(R.id.root_layout);
        btnSwitchPlant = view.findViewById(R.id.btn_switch_plant);
        btnWhiteNoise = view.findViewById(R.id.btn_white_noise);
        ivPlant = view.findViewById(R.id.iv_plant);
        tvPlantStatus = view.findViewById(R.id.tv_plant_stage);
        tvFocusTimer = view.findViewById(R.id.tv_timer);
        cardFocusCapsule = view.findViewById(R.id.card_focus_capsule);

        // 添加 Q 弹动画
        com.example.tomatoplant.utils.AnimUtils.addBounceEffect(btnSwitchPlant, btnWhiteNoise, cardFocusCapsule);
    }

    private void observeViewModel() {
        viewModel.getPlantColorResId().observe(getViewLifecycleOwner(), colorResId -> {
            int color = ContextCompat.getColor(requireContext(), colorResId);
            if (ivPlant != null) ivPlant.setColorFilter(color);
        });
        viewModel.getPlantStageDescription().observe(getViewLifecycleOwner(), desc -> {
            if (tvPlantStatus != null) tvPlantStatus.setText(desc);
        });
        viewModel.getTimerText().observe(getViewLifecycleOwner(), text -> {
            if (tvFocusTimer != null) tvFocusTimer.setText(text);
        });
        viewModel.getCurrentPlantType().observe(getViewLifecycleOwner(), this::applyTheme);
    }

    private void applyTheme(String type) {
        boolean isDaisy = "daisy".equals(type);

        // 1. 定义颜色资源 ID
        int bgColorRes = isDaisy ? R.color.theme_daisy_bg : R.color.theme_tomato_bg;
        int primaryColorRes = isDaisy ? R.color.theme_daisy_primary : R.color.theme_tomato_primary;
        int secondaryColorRes = isDaisy ? R.color.theme_daisy_secondary : R.color.theme_tomato_secondary;
        int textColorRes = isDaisy ? R.color.theme_daisy_text : R.color.theme_tomato_text;

        // 2. 获取颜色整数值
        int primaryColor = ContextCompat.getColor(requireContext(), primaryColorRes);
        int secondaryColor = ContextCompat.getColor(requireContext(), secondaryColorRes);
        int textColor = ContextCompat.getColor(requireContext(), textColorRes);

        // 4. 应用到切换按钮 (背景 + 文字)
        if (btnSwitchPlant != null) {
            animateViewColor(btnSwitchPlant, secondaryColorRes, false);
            btnSwitchPlant.setTextColor(textColor); // ★★★ 关键：修改文字颜色
        }

        // 6. 应用到专注胶囊 (MaterialCardView)
        if (cardFocusCapsule instanceof MaterialCardView) {
            MaterialCardView card = (MaterialCardView) cardFocusCapsule;
            card.setCardBackgroundColor(primaryColor);
        }

        // 7. 胶囊内部文字和图标颜色适配
        if (tvFocusTimer != null) tvFocusTimer.setTextColor(textColor);
        // 如果胶囊里有播放图标(ImageView)，也建议改色，这里假设它在布局里是第一个 ImageView
        if (cardFocusCapsule instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) cardFocusCapsule;
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                if (child instanceof ViewGroup) { // 如果里面还有一层 Layout
                    ViewGroup inner = (ViewGroup) child;
                    for (int j = 0; j < inner.getChildCount(); j++) {
                        View innerChild = inner.getChildAt(j);
                        if (innerChild instanceof ImageView) {
                            ((ImageView) innerChild).setColorFilter(textColor);
                        }
                    }
                }
            }
        }
    }

    private void setupClickListeners() {
        if (btnSwitchPlant != null) {
            btnSwitchPlant.setOnClickListener(v -> {
                String currentType = viewModel.getCurrentPlantTypeStr();
                if ("tomato".equals(currentType)) {
                    viewModel.switchPlant("daisy");
                    Toast.makeText(getContext(), "已切换至：小雏菊", Toast.LENGTH_SHORT).show();
                } else {
                    viewModel.switchPlant("tomato");
                    Toast.makeText(getContext(), "已切换至：红番茄", Toast.LENGTH_SHORT).show();
                }
            });
        }
        if (btnWhiteNoise != null) btnWhiteNoise.setOnClickListener(v -> showWhiteNoiseDialog());
        if (cardFocusCapsule != null) {
            cardFocusCapsule.setOnClickListener(v -> {
                if (Boolean.TRUE.equals(viewModel.getIsFocusing().getValue())) {
                    new AlertDialog.Builder(requireContext())
                            .setTitle("放弃专注？")
                            .setMessage("现在放弃将无法获得积分哦。")
                            .setPositiveButton("放弃", (dialog, which) -> {
                                viewModel.stopFocus();
                                Toast.makeText(getActivity(), "专注已停止", Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton("继续", null).show();
                } else {
                    showFocusDurationDialog();
                }
            });
        }
    }

    // --- 弹窗逻辑 ---

    private void showWhiteNoiseDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = getLayoutInflater().inflate(R.layout.dialog_white_noise, null);
        builder.setView(view);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));

        SeekBar sRain = view.findViewById(R.id.seek_rain);
        SeekBar sWind = view.findViewById(R.id.seek_wind);
        SeekBar sBirds = view.findViewById(R.id.seek_birds);

        String currentType = viewModel.getCurrentPlantTypeStr();
        int colorResId = "daisy".equals(currentType) ? R.color.theme_daisy_text : R.color.theme_tomato_secondary;
        // 注意：这里白噪音滑块我用了 text 颜色(深绿)或者 secondary 颜色，确保看得清
        int themeColor = ContextCompat.getColor(requireContext(), colorResId);
        ColorStateList colorStateList = ColorStateList.valueOf(themeColor);

        setupDialogSeekBar(sRain, "rain", colorStateList);
        setupDialogSeekBar(sWind, "wind", colorStateList);
        setupDialogSeekBar(sBirds, "birds", colorStateList);

        dialog.show();
    }

    private void setupDialogSeekBar(SeekBar seekBar, String type, ColorStateList color) {
        if (seekBar == null) return;
        seekBar.setThumbTintList(color);
        seekBar.setProgressTintList(color);
        if (isBound && musicService != null) seekBar.setProgress(musicService.getVolume(type));
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (isBound && musicService != null) musicService.setVolume(type, progress);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void showFocusDurationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = getLayoutInflater().inflate(R.layout.dialog_focus_duration, null);
        builder.setView(view);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));

        Button btn25 = view.findViewById(R.id.btn_focus_25);
        Button btn45 = view.findViewById(R.id.btn_focus_45);
        Button btn60 = view.findViewById(R.id.btn_focus_60);
        TextView tvCancel = view.findViewById(R.id.tv_cancel);

        com.example.tomatoplant.utils.AnimUtils.addBounceEffect(btn25, btn45, btn60, tvCancel);

        // ★★★ 适配逻辑：根据主题改变背景和文字 ★★★
        String currentType = viewModel.getCurrentPlantTypeStr();
        boolean isDaisy = "daisy".equals(currentType);

        int bgRes = isDaisy ? R.color.theme_daisy_primary : R.color.theme_tomato_primary;
        int textRes = isDaisy ? R.color.theme_daisy_text : R.color.theme_tomato_text;

        int bgColor = ContextCompat.getColor(requireContext(), bgRes);
        int textColor = ContextCompat.getColor(requireContext(), textRes);

        ColorStateList bgState = ColorStateList.valueOf(bgColor);

        // 应用颜色
        configureFocusButton(btn25, bgState, textColor);
        configureFocusButton(btn45, bgState, textColor);
        configureFocusButton(btn60, bgState, textColor);

        View.OnClickListener listener = v -> {
            int mins = 25;
            if (v.getId() == R.id.btn_focus_45) mins = 45;
            if (v.getId() == R.id.btn_focus_60) mins = 60;
            viewModel.startFocus(mins);
            dialog.dismiss();
            Toast.makeText(getActivity(), "开始专注 " + mins + " 分钟", Toast.LENGTH_SHORT).show();
        };

        btn25.setOnClickListener(listener);
        btn45.setOnClickListener(listener);
        btn60.setOnClickListener(listener);
        tvCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void configureFocusButton(Button btn, ColorStateList bg, int textColor) {
        btn.setBackgroundTintList(bg);
        btn.setTextColor(textColor);
        // 如果按钮有图标，也要变色 (CompoundDrawables)
        // 假设图标在左边 (index 0)
        if (btn.getCompoundDrawables()[0] != null) {
            btn.getCompoundDrawables()[0].setTint(textColor);
        }
    }

    private void animateViewColor(View view, int colorResId, boolean isBackground) {
        if (view == null) return;
        int colorTo = ContextCompat.getColor(requireContext(), colorResId);
        int colorFrom;
        if (isBackground && view.getBackground() instanceof android.graphics.drawable.ColorDrawable) {
            colorFrom = ((android.graphics.drawable.ColorDrawable) view.getBackground()).getColor();
        } else if (!isBackground && view.getBackgroundTintList() != null) {
            colorFrom = view.getBackgroundTintList().getDefaultColor();
        } else {
            if (isBackground) view.setBackgroundColor(colorTo);
            else view.setBackgroundTintList(ColorStateList.valueOf(colorTo));
            return;
        }
        ValueAnimator colorAnimation = ValueAnimator.ofObject(new ArgbEvaluator(), colorFrom, colorTo);
        colorAnimation.setDuration(500);
        colorAnimation.addUpdateListener(animator -> {
            int color = (int) animator.getAnimatedValue();
            if (isBackground) view.setBackgroundColor(color);
            else view.setBackgroundTintList(ColorStateList.valueOf(color));
        });
        colorAnimation.start();
    }

    @Override
    public void onStart() {
        super.onStart();
        try {
            Intent intent = new Intent(getActivity(), WhiteNoiseService.class);
            getActivity().bindService(intent, connection, Context.BIND_AUTO_CREATE);
            getActivity().startService(intent);
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    public void onStop() {
        super.onStop();
        if (isBound) { getActivity().unbindService(connection); isBound = false; }
    }
}