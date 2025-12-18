package com.example.tomatoplant.ui;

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
// ★★★ Media3 ExoPlayer 必须的导入 ★★★
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

import com.example.tomatoplant.R;
import com.example.tomatoplant.data.entity.Task;
import com.example.tomatoplant.service.WhiteNoiseService;
import com.example.tomatoplant.viewmodel.GardenViewModel;
import com.example.tomatoplant.viewmodel.TaskViewModel;
import com.google.android.material.card.MaterialCardView;

public class GardenFragment extends Fragment {

    private GardenViewModel viewModel;
    private TaskViewModel taskViewModel; // 用于添加任务弹窗

    private ConstraintLayout rootLayout;
    private Button btnSwitchPlant;
    private ImageView btnWhiteNoise;
    private View cardFocusCapsule;
    private TextView tvFocusTimer;
    private TextView tvPlantStatus;

    // ★★★ 视频播放相关 ★★★
    private PlayerView playerView;
    private ExoPlayer player;
    // (注意：这里不需要 ivPlantFrame 变量了，因为它不需要变)

    private WhiteNoiseService musicService;
    private boolean isBound = false;

    private ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName className, IBinder service) {
            WhiteNoiseService.LocalBinder binder = (WhiteNoiseService.LocalBinder) service;
            musicService = binder.getService();
            isBound = true;
        }
        @Override public void onServiceDisconnected(ComponentName arg0) { isBound = false; }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_garden, container, false);
        initViews(view);

        viewModel = new ViewModelProvider(requireActivity()).get(GardenViewModel.class);
        taskViewModel = new ViewModelProvider(requireActivity()).get(TaskViewModel.class);

        // ★★★ 初始化播放器 ★★★
        initializePlayer();

        observeViewModel();
        setupClickListeners();

        return view;
    }

    private void initViews(View view) {
        rootLayout = view.findViewById(R.id.root_layout);
        btnSwitchPlant = view.findViewById(R.id.btn_switch_plant);
        btnWhiteNoise = view.findViewById(R.id.btn_white_noise);

        // ★★★ 获取播放器视图 ★★★
        playerView = view.findViewById(R.id.player_view);

        tvPlantStatus = view.findViewById(R.id.tv_plant_stage);
        tvFocusTimer = view.findViewById(R.id.tv_timer);
        cardFocusCapsule = view.findViewById(R.id.card_focus_capsule);

        com.example.tomatoplant.utils.AnimUtils.addBounceEffect(btnSwitchPlant, btnWhiteNoise, cardFocusCapsule);
    }

    // ★★★ 初始化 ExoPlayer (循环播放) ★★★
    private void initializePlayer() {
        if (player == null) {
            player = new ExoPlayer.Builder(requireContext()).build();
            playerView.setPlayer(player);
            // 设置无限循环
            player.setRepeatMode(Player.REPEAT_MODE_ONE);
        }
    }

    // ★★★ 切换视频源 ★★★
    private void updateVideo(int rawResId) {
        if (player == null) return;

        // 构建 raw 资源路径
        String packageName = requireContext().getPackageName();
        String uriPath = "android.resource://" + packageName + "/" + rawResId;
        MediaItem mediaItem = MediaItem.fromUri(uriPath);

        // 加载并播放
        player.setMediaItem(mediaItem);
        player.prepare();
        player.play();
    }

    private void observeViewModel() {
        // ★★★ 监听视频 ID 变化 ★★★
        viewModel.getPlantVideoResId().observe(getViewLifecycleOwner(), resId -> {
            updateVideo(resId);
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

        int primaryRes = isDaisy ? R.color.theme_daisy_primary : R.color.theme_tomato_primary;
        int secondaryRes = isDaisy ? R.color.theme_daisy_secondary : R.color.theme_tomato_secondary;
        int textColorRes = isDaisy ? R.color.theme_daisy_text : R.color.theme_tomato_text;

        int primaryColor = ContextCompat.getColor(requireContext(), primaryRes);
        int secondaryColor = ContextCompat.getColor(requireContext(), secondaryRes);
        int textColor = ContextCompat.getColor(requireContext(), textColorRes);

        // 切换按钮颜色
        if (btnSwitchPlant != null) {
            animateViewColor(btnSwitchPlant, secondaryRes, false);
            btnSwitchPlant.setTextColor(textColor);
        }

        // 专注胶囊背景色
        if (cardFocusCapsule instanceof MaterialCardView) {
            MaterialCardView card = (MaterialCardView) cardFocusCapsule;
            card.setCardBackgroundColor(primaryColor);
        }

        // 胶囊文字色
        if (tvFocusTimer != null) tvFocusTimer.setTextColor(textColor);

        // 胶囊内图标色
        if (cardFocusCapsule instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) cardFocusCapsule;
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                if (child instanceof ViewGroup) {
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

        String currentType = viewModel.getCurrentPlantTypeStr();
        boolean isDaisy = "daisy".equals(currentType);

        int bgRes = isDaisy ? R.color.theme_daisy_primary : R.color.theme_tomato_primary;
        int textRes = isDaisy ? R.color.theme_daisy_text : R.color.theme_tomato_text;
        int bgColor = ContextCompat.getColor(requireContext(), bgRes);
        int textColor = ContextCompat.getColor(requireContext(), textRes);

        ColorStateList bgState = ColorStateList.valueOf(bgColor);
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
        // 简单动画，这里直接设置也行，为了效果保留动画
        if (isBackground) view.setBackgroundColor(colorTo);
        else view.setBackgroundTintList(ColorStateList.valueOf(colorTo));
    }

    // ★★★ 生命周期管理 (ExoPlayer) ★★★

    @Override
    public void onStart() {
        super.onStart();
        if (android.os.Build.VERSION.SDK_INT > 23) {
            initializePlayer();
            if (playerView != null) playerView.onResume();
        }
        try {
            Intent intent = new Intent(getActivity(), WhiteNoiseService.class);
            getActivity().bindService(intent, connection, Context.BIND_AUTO_CREATE);
            getActivity().startService(intent);
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (android.os.Build.VERSION.SDK_INT <= 23 || player == null) {
            initializePlayer();
            if (playerView != null) playerView.onResume();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (android.os.Build.VERSION.SDK_INT <= 23) {
            if (playerView != null) playerView.onPause();
            releasePlayer();
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        if (android.os.Build.VERSION.SDK_INT > 23) {
            if (playerView != null) playerView.onPause();
            releasePlayer();
        }
        if (isBound) { getActivity().unbindService(connection); isBound = false; }
    }

    private void releasePlayer() {
        if (player != null) {
            player.release();
            player = null;
        }
    }
}