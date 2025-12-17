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
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.tomatoplant.R;
import com.example.tomatoplant.service.WhiteNoiseService;
import com.example.tomatoplant.viewmodel.GardenViewModel;
import com.google.android.material.card.MaterialCardView; // 确保导入这个

public class GardenFragment extends Fragment {

    private GardenViewModel viewModel;

    // --- 控件定义 ---
    private Button btnSwitchPlant;
    private ImageView btnWhiteNoise;

    // 注意：这里用 View 或者 MaterialCardView 都可以，因为我们只需要点击事件
    private View cardFocusCapsule;
    private TextView tvFocusTimer;
    private TextView tvPlantStatus;
    private ImageView ivPlant;

    // --- 白噪音面板 ---
    private CardView cardNoisePanel;
    private ImageView btnClosePanel;
    private SeekBar seekRain, seekWind, seekBirds;

    // --- 专注面板 ---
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

        initViews(view);

        viewModel = new ViewModelProvider(this).get(GardenViewModel.class);
        observeViewModel();

        setupSeekBars();
        setupClickListeners();

        return view;
    }

    private void initViews(View view) {
        // 1. 基础控件绑定 (ID 必须与 XML 一致)
        btnSwitchPlant = view.findViewById(R.id.btn_switch_plant);
        btnWhiteNoise = view.findViewById(R.id.btn_white_noise);
        ivPlant = view.findViewById(R.id.iv_plant);

        // 2. 状态与计时器
        // XML 里我们叫 tv_plant_stage，Java 变量叫 tvPlantStatus，这里对应上
        tvPlantStatus = view.findViewById(R.id.tv_plant_stage);

        // XML 里我们叫 tv_timer，Java 变量叫 tvFocusTimer，这里对应上
        tvFocusTimer = view.findViewById(R.id.tv_timer);

        // 3. 底部胶囊
        cardFocusCapsule = view.findViewById(R.id.card_focus_capsule);

        // 4. 白噪音面板
        cardNoisePanel = view.findViewById(R.id.card_noise_panel);
        btnClosePanel = view.findViewById(R.id.btn_close_panel);
        seekRain = view.findViewById(R.id.seek_rain_panel);
        seekWind = view.findViewById(R.id.seek_wind_panel);
        seekBirds = view.findViewById(R.id.seek_birds_panel);

        // 5. 专注时长面板
        cardFocusPanel = view.findViewById(R.id.card_focus_panel);
        btnFocus25 = view.findViewById(R.id.btn_focus_25);
        btnFocus45 = view.findViewById(R.id.btn_focus_45);
        btnFocus60 = view.findViewById(R.id.btn_focus_60);
        tvCancelFocus = view.findViewById(R.id.tv_cancel_focus);
    }

    private void observeViewModel() {
        // 植物变色
        viewModel.getPlantColorResId().observe(getViewLifecycleOwner(), colorResId -> {
            int color = ContextCompat.getColor(requireContext(), colorResId);
            if (ivPlant != null) ivPlant.setColorFilter(color);
        });

        // 植物文字
        viewModel.getPlantStageDescription().observe(getViewLifecycleOwner(), desc -> {
            if (tvPlantStatus != null) tvPlantStatus.setText(desc);
        });

        // 计时器文字
        viewModel.getTimerText().observe(getViewLifecycleOwner(), text -> {
            if (tvFocusTimer != null) tvFocusTimer.setText(text);
        });
    }

    private void setupSeekBars() {
        setupSingleSeekBar(seekRain, "rain");
        setupSingleSeekBar(seekWind, "wind");
        setupSingleSeekBar(seekBirds, "birds");
    }

    private void setupSingleSeekBar(SeekBar seekBar, String type) {
        if (seekBar == null) return;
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
        // 切换植物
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

        // 打开白噪音面板
        if (btnWhiteNoise != null) {
            btnWhiteNoise.setOnClickListener(v -> {
                if (cardNoisePanel != null) {
                    cardNoisePanel.setVisibility(View.VISIBLE);
                    cardNoisePanel.setAlpha(0f);
                    cardNoisePanel.animate().alpha(1f).setDuration(200).start();
                }
                if (cardFocusPanel != null) cardFocusPanel.setVisibility(View.GONE);
            });
        }

        // 关闭白噪音面板
        if (btnClosePanel != null) {
            btnClosePanel.setOnClickListener(v -> cardNoisePanel.setVisibility(View.GONE));
        }

        // 点击底部胶囊 -> 专注逻辑
        if (cardFocusCapsule != null) {
            cardFocusCapsule.setOnClickListener(v -> {
                if (Boolean.TRUE.equals(viewModel.getIsFocusing().getValue())) {
                    // 正在专注，询问放弃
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
                    // 没专注，打开选择面板
                    if (cardFocusPanel != null) {
                        cardFocusPanel.setVisibility(View.VISIBLE);
                        cardFocusPanel.setAlpha(0f);
                        cardFocusPanel.animate().alpha(1f).setDuration(200).start();
                    }
                    if (cardNoisePanel != null) cardNoisePanel.setVisibility(View.GONE);
                }
            });
        }

        // 专注时长选择
        View.OnClickListener startFocusListener = v -> {
            int minutes = 25;
            if (v.getId() == R.id.btn_focus_45) minutes = 45;
            if (v.getId() == R.id.btn_focus_60) minutes = 60;

            viewModel.startFocus(minutes);
            if (cardFocusPanel != null) cardFocusPanel.setVisibility(View.GONE);
            Toast.makeText(getActivity(), "开始专注 " + minutes + " 分钟", Toast.LENGTH_SHORT).show();
        };

        if (btnFocus25 != null) btnFocus25.setOnClickListener(startFocusListener);
        if (btnFocus45 != null) btnFocus45.setOnClickListener(startFocusListener);
        if (btnFocus60 != null) btnFocus60.setOnClickListener(startFocusListener);

        if (tvCancelFocus != null) {
            tvCancelFocus.setOnClickListener(v -> cardFocusPanel.setVisibility(View.GONE));
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        try {
            Intent intent = new Intent(getActivity(), WhiteNoiseService.class);
            getActivity().bindService(intent, connection, Context.BIND_AUTO_CREATE);
            getActivity().startService(intent);
        } catch (Exception e) {
            e.printStackTrace();
        }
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