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
import androidx.annotation.OptIn;
import androidx.appcompat.app.AlertDialog;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.exoplayer.source.LoopingMediaSource;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.ui.PlayerView;

import com.example.tomatoplant.R;
import com.example.tomatoplant.service.WhiteNoiseService;
import com.example.tomatoplant.viewmodel.GardenViewModel;
import com.google.android.material.card.MaterialCardView;

public class GardenFragment extends Fragment {

    private GardenViewModel viewModel;

    private Button btnSwitchPlant;
    private ImageView btnWhiteNoise;
    private View cardFocusCapsule;
    private TextView tvFocusTimer;
    private TextView tvPlantStatus;

    // 播放器相关
    private PlayerView playerView;
    private ExoPlayer player;
    private ImageView ivVideoPlaceholder; // 垫底图
    private ImageView ivPlantFrame;       // 边框图

    private int currentPlayingResId = -1; // 防止重复加载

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

        initializePlayer();
        observeViewModel();
        setupClickListeners();
        return view;
    }

    private void initViews(View view) {
        btnSwitchPlant = view.findViewById(R.id.btn_switch_plant);
        btnWhiteNoise = view.findViewById(R.id.btn_white_noise);

        // 绑定 XML 中新的视图 ID
        playerView = view.findViewById(R.id.player_view);
        ivVideoPlaceholder = view.findViewById(R.id.iv_video_placeholder);
        ivPlantFrame = view.findViewById(R.id.iv_plant_frame);

        tvPlantStatus = view.findViewById(R.id.tv_plant_stage);
        tvFocusTimer = view.findViewById(R.id.tv_timer);
        cardFocusCapsule = view.findViewById(R.id.card_focus_capsule);

        com.example.tomatoplant.utils.AnimUtils.addBounceEffect(btnSwitchPlant, btnWhiteNoise, cardFocusCapsule);
    }

    private void initializePlayer() {
        if (player == null) {
            player = new ExoPlayer.Builder(requireContext()).build();
            playerView.setPlayer(player);

            // 关闭默认循环 (由 LoopingMediaSource 接管)
            player.setRepeatMode(Player.REPEAT_MODE_OFF);

            // ★★★ 核心：淡入动画 ★★★
            // 视频准备好之前是透明的，底下的 ivVideoPlaceholder 显示静态图
            // 准备好后，执行淡入，实现无缝启动
            player.addListener(new Player.Listener() {
                @Override
                public void onRenderedFirstFrame() {
                    if (playerView != null) {
                        // 画面来了，从透明渐变到显示
                        playerView.setAlpha(0f);
                        playerView.animate()
                                .alpha(1f)
                                .setDuration(300) // 300ms 淡入
                                .start();
                    }
                }
            });
        }
    }

    @OptIn(markerClass = UnstableApi.class)
    private void updateVideo(int rawResId) {
        if (player == null) return;

        // 防止重复加载导致的闪烁
        if (currentPlayingResId == rawResId && player.isPlaying()) return;

        currentPlayingResId = rawResId;

        // ★★★ 切换前先隐藏视频层，露出底下的静态图片 ★★★
        playerView.setAlpha(0f);

        String packageName = requireContext().getPackageName();
        String uriPath = "android.resource://" + packageName + "/" + rawResId;
        MediaItem mediaItem = MediaItem.fromUri(uriPath);

        // 使用 LoopingMediaSource 实现更平滑的循环
        DefaultDataSource.Factory dataSourceFactory = new DefaultDataSource.Factory(requireContext());
        MediaSource mediaSource = new DefaultMediaSourceFactory(dataSourceFactory).createMediaSource(mediaItem);
        LoopingMediaSource loopingSource = new LoopingMediaSource(mediaSource);

        player.setMediaSource(loopingSource);
        player.prepare();
        player.play();
    }

    private void observeViewModel() {
        // 1. 监听视频 ID
        viewModel.getPlantVideoResId().observe(getViewLifecycleOwner(), resId -> {
            updateVideo(resId);
        });

        // 2. 监听图片 ID (更新垫底图)
        viewModel.getPlantImageResId().observe(getViewLifecycleOwner(), resId -> {
            if (ivVideoPlaceholder != null) {
                ivVideoPlaceholder.setImageResource(resId);
            }
        });

        // 其他监听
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
        // 注意：因为 XML 里只有一张 frame 图片，这里不再需要切换 ivPlantFrame 的图

        int primaryRes = isDaisy ? R.color.theme_daisy_primary : R.color.theme_tomato_primary;
        int secondaryRes = isDaisy ? R.color.theme_daisy_secondary : R.color.theme_tomato_secondary;
        int textColorRes = isDaisy ? R.color.theme_daisy_text : R.color.theme_tomato_text;

        int primaryColor = ContextCompat.getColor(requireContext(), primaryRes);
        int secondaryColor = ContextCompat.getColor(requireContext(), secondaryRes);
        int textColor = ContextCompat.getColor(requireContext(), textColorRes);

        if (btnSwitchPlant != null) {
            animateViewColor(btnSwitchPlant, secondaryRes, false);
            btnSwitchPlant.setTextColor(textColor);
        }

        if (cardFocusCapsule instanceof MaterialCardView) {
            MaterialCardView card = (MaterialCardView) cardFocusCapsule;
            card.setCardBackgroundColor(primaryColor);
        }

        if (tvFocusTimer != null) tvFocusTimer.setTextColor(textColor);

        // 处理胶囊内部图标颜色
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

    private void animateViewColor(View view, int colorResId, boolean isBackground) {
        if (view == null) return;
        int colorTo = ContextCompat.getColor(requireContext(), colorResId);
        if (isBackground) view.setBackgroundColor(colorTo);
        else view.setBackgroundTintList(ColorStateList.valueOf(colorTo));
    }

    // --- 生命周期与状态恢复 ---

    @Override
    public void onStart() {
        super.onStart();
        if (android.os.Build.VERSION.SDK_INT > 23) {
            initializePlayer();
            if (playerView != null) playerView.onResume();
            restoreCurrentVideo(); // 恢复播放
        }
        // 绑定服务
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
            restoreCurrentVideo(); // 恢复播放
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

    // 切回来时，强制重新加载当前视频
    private void restoreCurrentVideo() {
        if (viewModel != null && viewModel.getPlantVideoResId().getValue() != null) {
            // 重置 ID 以便通过 updateVideo 的检查
            int id = viewModel.getPlantVideoResId().getValue();
            currentPlayingResId = -1;
            updateVideo(id);
        }
    }

    // --- 监听点击事件与弹窗 (保持原有逻辑) ---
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

        View.OnClickListener listener = v -> {
            int mins = 25;
            if (v.getId() == R.id.btn_focus_45) mins = 45;
            if (v.getId() == R.id.btn_focus_60) mins = 60;
            viewModel.startFocus(mins);
            dialog.dismiss();
            Toast.makeText(getActivity(), "开始专注 " + mins + " 分钟", Toast.LENGTH_SHORT).show();
        };

        btn25.setBackgroundTintList(bgState); btn25.setTextColor(textColor); btn25.setOnClickListener(listener);
        btn45.setBackgroundTintList(bgState); btn45.setTextColor(textColor); btn45.setOnClickListener(listener);
        btn60.setBackgroundTintList(bgState); btn60.setTextColor(textColor); btn60.setOnClickListener(listener);
        tvCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }
}