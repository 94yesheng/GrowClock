package com.example.tomatoplant.ui;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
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
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.tomatoplant.R;
import com.example.tomatoplant.service.WhiteNoiseService;
import com.example.tomatoplant.viewmodel.GardenViewModel;
import com.google.android.material.card.MaterialCardView;

public class GardenFragment extends Fragment {

    // --- 基础控件 ---
    private GardenViewModel viewModel;
    private ImageView btnWhiteNoise;
    private MaterialCardView cardFocusCapsule;
    private TextView tvFocusTimer;
    private TextView tvPlantStatus;
    private ImageView ivPlant;

    // --- 白噪音悬浮窗控件 ---
    private CardView cardNoisePanel;
    private ImageView btnClosePanel;
    private SeekBar seekRain, seekWind, seekBirds;

    // --- 专注时长悬浮窗控件 (新增) ---
    private CardView cardFocusPanel;
    private Button btnFocus25, btnFocus45, btnFocus60;
    private TextView tvCancelFocus;

    // --- 服务相关 ---
    private WhiteNoiseService musicService;
    private boolean isBound = false;

    private ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName className, IBinder service) {
            WhiteNoiseService.LocalBinder binder = (WhiteNoiseService.LocalBinder) service;
            musicService = binder.getService();
            isBound = true;
            if (musicService != null) {
                if (seekRain != null) seekRain.setProgress(musicService.getVolume("rain"));
                if (seekWind != null) seekWind.setProgress(musicService.getVolume("wind"));
                if (seekBirds != null) seekBirds.setProgress(musicService.getVolume("birds"));
            }
        }
        @Override
        public void onServiceDisconnected(ComponentName arg0) { isBound = false; }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_garden, container, false);

        // 1. 初始化所有控件
        initViews(view);

        // 2. 初始化 ViewModel
        viewModel = new ViewModelProvider(this).get(GardenViewModel.class);
        observeViewModel();

        // 3. 设置白噪音 SeekBars
        setupSeekBars();

        // 4. 设置点击事件
        setupClickListeners();

        return view;
    }

    private void initViews(View view) {
        // 主界面
        btnWhiteNoise = view.findViewById(R.id.btn_white_noise);
        cardFocusCapsule = view.findViewById(R.id.card_focus_capsule);
        tvFocusTimer = view.findViewById(R.id.tv_focus_timer);
        tvPlantStatus = view.findViewById(R.id.tv_plant_status);
        ivPlant = view.findViewById(R.id.iv_plant);

        // 白噪音面板
        cardNoisePanel = view.findViewById(R.id.card_noise_panel);
        btnClosePanel = view.findViewById(R.id.btn_close_panel);
        seekRain = view.findViewById(R.id.seek_rain_panel);
        seekWind = view.findViewById(R.id.seek_wind_panel);
        seekBirds = view.findViewById(R.id.seek_birds_panel);

        // 专注时长面板
        cardFocusPanel = view.findViewById(R.id.card_focus_panel);
        btnFocus25 = view.findViewById(R.id.btn_focus_25);
        btnFocus45 = view.findViewById(R.id.btn_focus_45);
        btnFocus60 = view.findViewById(R.id.btn_focus_60);
        tvCancelFocus = view.findViewById(R.id.tv_cancel_focus);
    }

    private void observeViewModel() {
        viewModel.getTotalPoints().observe(getViewLifecycleOwner(), points -> {
            if (tvPlantStatus != null) tvPlantStatus.setText("当前总分: " + (points == null ? 0 : points));
        });
        viewModel.getPlantResId().observe(getViewLifecycleOwner(), resId -> {
            if (ivPlant != null) ivPlant.setImageResource(resId);
        });
        viewModel.getTimerText().observe(getViewLifecycleOwner(), text -> tvFocusTimer.setText(text));
    }

    private void setupSeekBars() {
        setupSingleSeekBar(seekRain, "rain");
        setupSingleSeekBar(seekWind, "wind");
        setupSingleSeekBar(seekBirds, "birds");
    }

    private void setupSingleSeekBar(SeekBar seekBar, String type) {
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (isBound && musicService != null) {
                    musicService.setVolume(type, progress);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void setupClickListeners() {
        // --- 白噪音面板逻辑 ---
        btnWhiteNoise.setOnClickListener(v -> {
            cardNoisePanel.setVisibility(View.VISIBLE);
            cardNoisePanel.setAlpha(0f);
            cardNoisePanel.animate().alpha(1f).setDuration(200).start();
            // 互斥：打开白噪音时，关闭专注选择面板
            cardFocusPanel.setVisibility(View.GONE);
        });

        btnClosePanel.setOnClickListener(v -> cardNoisePanel.setVisibility(View.GONE));


        // --- 底部专注胶囊逻辑 ---
        cardFocusCapsule.setOnClickListener(v -> {
            // 1. 如果正在专注 -> 询问是否放弃
            if (Boolean.TRUE.equals(viewModel.getIsFocusing().getValue())) {
                new AlertDialog.Builder(requireContext())
                        .setTitle("放弃专注？")
                        .setMessage("现在放弃将无法获得积分哦。")
                        .setPositiveButton("放弃", (dialog, which) -> {
                            viewModel.stopFocus();
                            Toast.makeText(getActivity(), "专注已停止", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("继续", null)
                        .show();
            } else {
                // 2. 如果没在专注 -> 弹出时长选择面板
                cardFocusPanel.setVisibility(View.VISIBLE);
                cardFocusPanel.setAlpha(0f);
                cardFocusPanel.animate().alpha(1f).setDuration(200).start();
                // 互斥：打开专注选择时，关闭白噪音面板
                cardNoisePanel.setVisibility(View.GONE);
            }
        });


        // --- 专注面板内部按钮逻辑 ---
        View.OnClickListener startFocusListener = v -> {
            int minutes = 25; // 默认
            if (v.getId() == R.id.btn_focus_45) minutes = 45;
            if (v.getId() == R.id.btn_focus_60) minutes = 60;

            viewModel.startFocus(minutes);
            cardFocusPanel.setVisibility(View.GONE); // 选完关闭面板
            Toast.makeText(getActivity(), "开始专注 " + minutes + " 分钟", Toast.LENGTH_SHORT).show();
        };

        btnFocus25.setOnClickListener(startFocusListener);
        btnFocus45.setOnClickListener(startFocusListener);
        btnFocus60.setOnClickListener(startFocusListener);

        tvCancelFocus.setOnClickListener(v -> cardFocusPanel.setVisibility(View.GONE));
    }

    // --- 生命周期 ---
    @Override
    public void onStart() {
        super.onStart();
        Intent intent = new Intent(getActivity(), WhiteNoiseService.class);
        getActivity().bindService(intent, connection, Context.BIND_AUTO_CREATE);
        getActivity().startService(intent);
    }

    @Override
    public void onStop() {
        super.onStop();
        if (isBound) {
            getActivity().unbindService(connection);
            isBound = false;
        }
    }
}