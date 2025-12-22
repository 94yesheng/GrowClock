package com.example.tomatoplant.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.os.IBinder;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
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

    // --- 视图控件变量 ---
    private ConstraintLayout rootLayout;
    private FrameLayout videoContainer;

    // 菜单相关
    private ImageButton btnMenuTrigger;
    private View menuConnectorLine;
    private LinearLayout llThemeOptions;
    private ImageButton btnOptionTomato;
    private ImageButton btnOptionDaisy;
    private ImageButton btnOptionNight;

    private boolean isMenuExpanded = false;

    // 其他原有控件
    private ImageView btnWhiteNoise;
    private View cardFocusCapsule;
    private TextView tvFocusTimer;
    private TextView tvPlantStatus;

    // 播放器相关
    private PlayerView playerView;
    private ExoPlayer player;
    private ImageView ivVideoPlaceholder;
    private ImageView ivPlantFrame;

    private int currentPlayingResId = -1;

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
        rootLayout = view.findViewById(R.id.root_layout);
        videoContainer = view.findViewById(R.id.video_container);

        btnMenuTrigger = view.findViewById(R.id.btn_menu_trigger);
        menuConnectorLine = view.findViewById(R.id.menu_connector_line);
        llThemeOptions = view.findViewById(R.id.ll_theme_options);

        btnOptionTomato = view.findViewById(R.id.btn_option_tomato);
        btnOptionDaisy = view.findViewById(R.id.btn_option_daisy);
        btnOptionNight = view.findViewById(R.id.btn_option_night);

        btnWhiteNoise = view.findViewById(R.id.btn_white_noise);
        playerView = view.findViewById(R.id.player_view);
        ivVideoPlaceholder = view.findViewById(R.id.iv_video_placeholder);
        ivPlantFrame = view.findViewById(R.id.iv_plant_frame);

        tvPlantStatus = view.findViewById(R.id.tv_plant_stage);
        tvFocusTimer = view.findViewById(R.id.tv_timer);
        cardFocusCapsule = view.findViewById(R.id.card_focus_capsule);

        com.example.tomatoplant.utils.AnimUtils.addBounceEffect(btnWhiteNoise, cardFocusCapsule);
    }

    private void initializePlayer() {
        if (player == null) {
            player = new ExoPlayer.Builder(requireContext()).build();
            playerView.setPlayer(player);
            player.setRepeatMode(Player.REPEAT_MODE_OFF);

            player.addListener(new Player.Listener() {
                @Override
                public void onRenderedFirstFrame() {
                    if (playerView != null) {
                        playerView.setAlpha(0f);
                        playerView.animate()
                                .alpha(1f)
                                .setDuration(300)
                                .start();
                    }
                }
            });
        }
    }

    @OptIn(markerClass = UnstableApi.class)
    private void updateVideo(int rawResId) {
        if (player == null) return;
        if (currentPlayingResId == rawResId && player.isPlaying()) return;

        currentPlayingResId = rawResId;
        playerView.setAlpha(0f);

        String packageName = requireContext().getPackageName();
        String uriPath = "android.resource://" + packageName + "/" + rawResId;
        MediaItem mediaItem = MediaItem.fromUri(uriPath);

        DefaultDataSource.Factory dataSourceFactory = new DefaultDataSource.Factory(requireContext());
        MediaSource mediaSource = new DefaultMediaSourceFactory(dataSourceFactory).createMediaSource(mediaItem);
        LoopingMediaSource loopingSource = new LoopingMediaSource(mediaSource);

        player.setMediaSource(loopingSource);
        player.prepare();
        player.play();
    }

    private void observeViewModel() {
        viewModel.getPlantVideoResId().observe(getViewLifecycleOwner(), this::updateVideo);

        viewModel.getPlantImageResId().observe(getViewLifecycleOwner(), resId -> {
            if (ivVideoPlaceholder != null) ivVideoPlaceholder.setImageResource(resId);
        });

        viewModel.getPlantStageDescription().observe(getViewLifecycleOwner(), desc -> {
            if (tvPlantStatus != null) tvPlantStatus.setText(desc);
        });

        viewModel.getTimerText().observe(getViewLifecycleOwner(), text -> {
            if (tvFocusTimer != null) tvFocusTimer.setText(text);
        });

        viewModel.getCurrentPlantType().observe(getViewLifecycleOwner(), type -> updateUITheme());
        viewModel.getIsNightMode().observe(getViewLifecycleOwner(), isNight -> updateUITheme());
    }

    private void updateUITheme() {
        String plantType = viewModel.getCurrentPlantTypeStr();
        Boolean isNight = viewModel.getIsNightMode().getValue();
        applyTheme(plantType, isNight != null && isNight);
    }

    private void applyTheme(String plantType, boolean isNightMode) {
        Context context = requireContext();
        int primaryColor, secondaryColor, textColor;

        if (isNightMode) {
            if (videoContainer != null) videoContainer.setVisibility(View.GONE);
            if (tvPlantStatus != null) tvPlantStatus.setVisibility(View.GONE);

            primaryColor = ContextCompat.getColor(context, R.color.night_primary_dark);
            secondaryColor = ContextCompat.getColor(context, R.color.night_secondary_grey);
            textColor = ContextCompat.getColor(context, R.color.night_text_grey);
        } else {
            if (videoContainer != null) videoContainer.setVisibility(View.VISIBLE);
            if (tvPlantStatus != null) tvPlantStatus.setVisibility(View.VISIBLE);

            boolean isDaisy = "daisy".equals(plantType);
            int primaryRes = isDaisy ? R.color.theme_daisy_primary : R.color.theme_tomato_primary;
            int secondaryRes = isDaisy ? R.color.theme_daisy_primary : R.color.theme_tomato_primary;
            int textColorRes = isDaisy ? R.color.theme_daisy_text : R.color.theme_tomato_text;

            primaryColor = ContextCompat.getColor(context, primaryRes);
            secondaryColor = ContextCompat.getColor(context, secondaryRes);
            textColor = ContextCompat.getColor(context, textColorRes);
        }

        if (btnMenuTrigger != null) {
            btnMenuTrigger.setBackgroundTintList(ColorStateList.valueOf(secondaryColor));
            int iconColor = isNightMode ? textColor : ContextCompat.getColor(context, R.color.white);
            btnMenuTrigger.setImageTintList(ColorStateList.valueOf(iconColor));
        }

        if (!isNightMode) {
            boolean isDaisy = "daisy".equals(plantType);
            if (btnOptionTomato != null) {
                int tomatoColor = isDaisy ?
                        ContextCompat.getColor(context, R.color.theme_tomato_primary) :
                        ContextCompat.getColor(context, R.color.theme_tomato_primary);
                btnOptionTomato.setBackgroundTintList(ColorStateList.valueOf(tomatoColor));
            }
            if (btnOptionDaisy != null) {
                int daisyColor = isDaisy ?
                        ContextCompat.getColor(context, R.color.theme_daisy_primary) :
                        ContextCompat.getColor(context, R.color.theme_daisy_primary);
                btnOptionDaisy.setBackgroundTintList(ColorStateList.valueOf(daisyColor));
            }
        }

        if (cardFocusCapsule instanceof MaterialCardView) {
            MaterialCardView card = (MaterialCardView) cardFocusCapsule;
            card.setCardBackgroundColor(isNightMode ? secondaryColor : primaryColor);
        }

        if (tvFocusTimer != null) tvFocusTimer.setTextColor(textColor);

        if (cardFocusCapsule instanceof ViewGroup) {
            updateChildIconColors((ViewGroup) cardFocusCapsule, textColor);
        }
    }

    private void updateChildIconColors(ViewGroup group, int color) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof ViewGroup) {
                updateChildIconColors((ViewGroup) child, color);
            } else if (child instanceof ImageView) {
                ((ImageView) child).setColorFilter(color);
            }
        }
    }

    private void setupClickListeners() {
        if (btnMenuTrigger != null) {
            btnMenuTrigger.setOnClickListener(v -> toggleThemeMenu());
        }

        if (btnOptionTomato != null) {
            btnOptionTomato.setOnClickListener(v -> {
                viewModel.setPlantType("tomato");
                if (Boolean.TRUE.equals(viewModel.getIsNightMode().getValue())) {
                    viewModel.toggleNightMode();
                }
                toggleThemeMenu();
            });
        }

        if (btnOptionDaisy != null) {
            btnOptionDaisy.setOnClickListener(v -> {
                viewModel.setPlantType("daisy");
                if (Boolean.TRUE.equals(viewModel.getIsNightMode().getValue())) {
                    viewModel.toggleNightMode();
                }
                toggleThemeMenu();
            });
        }

        if (btnOptionNight != null) {
            btnOptionNight.setOnClickListener(v -> {
                viewModel.toggleNightMode();
                toggleThemeMenu();
                boolean isNight = Boolean.TRUE.equals(viewModel.getIsNightMode().getValue());
                Toast.makeText(getContext(), isNight ? "已进入夜间模式" : "回到日间模式", Toast.LENGTH_SHORT).show();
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
                            })
                            .setNegativeButton("继续", null).show();
                } else {
                    showFocusDurationDialog();
                }
            });
        }
    }

    private void toggleThemeMenu() {
        isMenuExpanded = !isMenuExpanded;

        if (isMenuExpanded) {
            if (btnMenuTrigger != null) {
                btnMenuTrigger.animate().rotation(270f).setDuration(300).start();
            }

            if (menuConnectorLine != null) menuConnectorLine.setVisibility(View.VISIBLE);
            if (llThemeOptions != null) {
                llThemeOptions.setVisibility(View.VISIBLE);
                llThemeOptions.setAlpha(0f);
                llThemeOptions.setTranslationY(-20f);
                llThemeOptions.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(300)
                        .setInterpolator(new OvershootInterpolator())
                        .setListener(null)
                        .start();
            }

        } else {
            if (btnMenuTrigger != null) {
                btnMenuTrigger.animate().rotation(90f).setDuration(300).start();
            }

            if (llThemeOptions != null) {
                llThemeOptions.animate()
                        .alpha(0f)
                        .translationY(-20f)
                        .setDuration(200)
                        .setInterpolator(new AccelerateDecelerateInterpolator())
                        .setListener(new AnimatorListenerAdapter() {
                            @Override
                            public void onAnimationEnd(Animator animation) {
                                if (menuConnectorLine != null) menuConnectorLine.setVisibility(View.GONE);
                                llThemeOptions.setVisibility(View.GONE);
                            }
                        })
                        .start();
            }
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        if (android.os.Build.VERSION.SDK_INT > 23) {
            initializePlayer();
            if (playerView != null) playerView.onResume();
            restoreCurrentVideo();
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
            restoreCurrentVideo();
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

    private void restoreCurrentVideo() {
        if (viewModel != null && viewModel.getPlantVideoResId().getValue() != null) {
            int id = viewModel.getPlantVideoResId().getValue();
            currentPlayingResId = -1;
            updateVideo(id);
        }
    }

    // --- 核心修改：修复了白噪音弹窗的夜间模式文字颜色 ---
    private void showWhiteNoiseDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = getLayoutInflater().inflate(R.layout.dialog_white_noise, null);
        builder.setView(view);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));

        // 获取控件引用
        SeekBar sRain = view.findViewById(R.id.seek_rain);
        SeekBar sWave = view.findViewById(R.id.seek_wave);
        SeekBar sWind = view.findViewById(R.id.seek_wind);
        SeekBar sWriting = view.findViewById(R.id.seek_writing);

        // 获取 TextView 引用 (使用我们在 XML 中新增的 ID)
        TextView tvTitle = view.findViewById(R.id.tv_noise_title);
        TextView tvLabelRain = view.findViewById(R.id.tv_label_rain);
        TextView tvLabelWave = view.findViewById(R.id.tv_label_wave);
        TextView tvLabelWind = view.findViewById(R.id.tv_label_wind);
        TextView tvLabelWriting = view.findViewById(R.id.tv_label_writing);

        // 图标引用
        ImageView iconRain = view.findViewById(R.id.icon_rain);
        ImageView iconWave = view.findViewById(R.id.icon_wave);
        ImageView iconWind = view.findViewById(R.id.icon_wind);
        ImageView iconWriting = view.findViewById(R.id.icon_writing);

        // 确定主题颜色
        boolean isNight = Boolean.TRUE.equals(viewModel.getIsNightMode().getValue());
        String currentType = viewModel.getCurrentPlantTypeStr();

        int iconColorResId;
        int seekBarColorResId;
        int dialogBgColor;

        // 关键修复：确定文字颜色
        int textColor;

        if (isNight) {
            // 夜间模式
            iconColorResId = R.color.night_text_grey;
            seekBarColorResId = R.color.night_text_grey;
            dialogBgColor = ContextCompat.getColor(requireContext(), R.color.night_primary_dark);
            textColor = Color.WHITE; // 强制白色
        } else {
            // 日间模式
            if ("daisy".equals(currentType)) {
                iconColorResId = R.color.theme_daisy_text;
                seekBarColorResId = R.color.theme_daisy_text;
                dialogBgColor = Color.parseColor("#FAFAFA");
                textColor = Color.parseColor("#333333"); // 深灰
            } else {
                iconColorResId = R.color.theme_tomato_secondary;
                seekBarColorResId = R.color.theme_tomato_secondary;
                dialogBgColor = Color.parseColor("#FAFAFA");
                textColor = Color.parseColor("#333333"); // 深灰
            }
        }

        // 应用背景
        android.graphics.drawable.GradientDrawable bgDrawable = new android.graphics.drawable.GradientDrawable();
        bgDrawable.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        bgDrawable.setColor(dialogBgColor);
        bgDrawable.setCornerRadius(24 * getResources().getDisplayMetrics().density);
        view.setBackground(bgDrawable);

        // 应用文字颜色 (修复点)
        if (tvTitle != null) tvTitle.setTextColor(textColor);
        if (tvLabelRain != null) tvLabelRain.setTextColor(textColor);
        if (tvLabelWave != null) tvLabelWave.setTextColor(textColor);
        if (tvLabelWind != null) tvLabelWind.setTextColor(textColor);
        if (tvLabelWriting != null) tvLabelWriting.setTextColor(textColor);

        // 应用图标颜色
        int iconColor = ContextCompat.getColor(requireContext(), iconColorResId);
        if (iconRain != null) iconRain.setColorFilter(iconColor);
        if (iconWave != null) iconWave.setColorFilter(iconColor);
        if (iconWind != null) iconWind.setColorFilter(iconColor);
        if (iconWriting != null) iconWriting.setColorFilter(iconColor);

        // 应用 SeekBar 颜色
        ColorStateList colorStateList = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), seekBarColorResId));
        setupDialogSeekBar(sRain, "rain", colorStateList);
        setupDialogSeekBar(sWave, "wave", colorStateList);
        setupDialogSeekBar(sWind, "wind", colorStateList);
        setupDialogSeekBar(sWriting, "writing", colorStateList);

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

        boolean isNight = Boolean.TRUE.equals(viewModel.getIsNightMode().getValue());
        String currentType = viewModel.getCurrentPlantTypeStr();
        boolean isDaisy = "daisy".equals(currentType);

        int bgRes, textRes;
        int dialogBgColor;
        if (isNight) {
            bgRes = R.color.night_secondary_grey;
            textRes = R.color.night_text_grey;
            dialogBgColor = ContextCompat.getColor(requireContext(), R.color.night_primary_dark);
        } else {
            bgRes = isDaisy ? R.color.theme_daisy_primary : R.color.theme_tomato_primary;
            textRes = isDaisy ? R.color.theme_daisy_text : R.color.theme_tomato_text;
            dialogBgColor = Color.parseColor("#FAFAFA");
        }

        android.graphics.drawable.GradientDrawable bgDrawable = new android.graphics.drawable.GradientDrawable();
        bgDrawable.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        bgDrawable.setColor(dialogBgColor);
        bgDrawable.setCornerRadius(24 * getResources().getDisplayMetrics().density);
        view.setBackground(bgDrawable);

        int bgColor = ContextCompat.getColor(requireContext(), bgRes);
        int textColor = ContextCompat.getColor(requireContext(), textRes);
        ColorStateList bgState = ColorStateList.valueOf(bgColor);

        TextView tvFocusTitle = view.findViewById(R.id.tv_focus_title);
        if (tvFocusTitle != null) {
            tvFocusTitle.setTextColor(isNight ? Color.WHITE : Color.parseColor("#333333"));
        }

        int cancelTextColor = isNight ? Color.WHITE : Color.parseColor("#999999");
        if (tvCancel != null) {
            tvCancel.setTextColor(cancelTextColor);
        }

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